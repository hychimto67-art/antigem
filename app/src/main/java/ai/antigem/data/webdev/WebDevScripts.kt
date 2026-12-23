package ai.antigem.data.webdev

import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView

/**
 * JS injected into the WebDevStudio preview: error/network collector (deduplicated and batched on the JS side)
 * and the offline Eruda toggle. Everything is idempotent so re-injecting after a reload cannot double-hook.
 */
object WebDevScripts {

    /**
     * Captures:
     * - `window.onerror` / resource load errors (including failed CSS links),
     * - `unhandledrejection`,
     * - `console.error`,
     * - failed `fetch` (reject or HTTP >= 400) and failed `XMLHttpRequest` (status >= 400 / error / timeout).
     *
     * Identical errors are counted locally and flushed in one batch every 150 ms (`amount`), so an error inside a
     * render loop spams the bridge once per batch with a count (`x12`) instead of thousands of separate calls.
     */
    const val ERROR_COLLECTOR_JS: String = """
(function() {
  if (window.__animeWebDevCollectorInstalled) return;
  window.__animeWebDevCollectorInstalled = true;
  var pending = {};
  var timer = null;

  function push(kind, message, source, line, column, stack) {
    try {
      if (!window.AnimeWebDevBridge) return;
      var msg = String(message == null ? '' : message);
      var src = String(source == null ? '' : source);
      var ln = Number(line) || 0;
      var col = Number(column) || 0;
      var st = String(stack == null ? '' : stack);
      var key = kind + '|' + src + '|' + ln + '|' + col + '|' + msg;
      var slot = pending[key];
      if (slot) {
        slot.count += 1;
        if (!slot.stack && st) slot.stack = st;
      } else {
        pending[key] = {
          kind: kind,
          message: msg.slice(0, 800),
          source: src.slice(0, 400),
          line: ln,
          column: col,
          stack: st.slice(0, 2400),
          count: 1
        };
      }
      if (!timer) {
        timer = setTimeout(function() {
          timer = null;
          var batch = pending;
          pending = {};
          try {
            for (var key2 in batch) {
              if (!Object.prototype.hasOwnProperty.call(batch, key2)) continue;
              var item = batch[key2];
              if (window.AnimeWebDevBridge && typeof window.AnimeWebDevBridge.reportError === 'function') {
                window.AnimeWebDevBridge.reportError(
                  String(item.kind || 'js'),
                  String(item.message || ''),
                  String(item.source || ''),
                  Number(item.line) || 0,
                  Number(item.column) || 0,
                  String(item.stack || ''),
                  Number(item.count) || 1
                );
              }
            }
          } catch (flushError) {}
        }, 150);
      }
    } catch (e) {}
  }

  window.addEventListener('error', function(ev) {
    try {
      if (!ev) return;
      if (ev.target && ev.target !== window && ev.target.tagName) {
        var tag = String(ev.target.tagName).toLowerCase();
        var src = String(ev.target.src || ev.target.href || '');
        var clean = src.split('?')[0].toLowerCase();
        if (tag === 'link' && clean.slice(-4) === '.css') {
          push('css', 'Không tải được CSS: ' + src, src, 0, 0, '');
        } else {
          push('network', 'Không tải được tài nguyên <' + tag + '>: ' + src, src, 0, 0, '');
        }
        return;
      }
      var err = ev.error;
      push(
        'js',
        ev.message || (err && err.message) || 'Script error',
        ev.filename || location.href,
        ev.lineno || 0,
        ev.colno || 0,
        (err && err.stack) ? err.stack : ''
      );
    } catch (e1) {}
  }, true);

  window.addEventListener('unhandledrejection', function(ev) {
    try {
      var reason = ev && ev.reason;
      var msg = (reason && (reason.message || reason)) || 'Unhandled promise rejection';
      push('js', String(msg), location.href, 0, 0, (reason && reason.stack) ? reason.stack : '');
    } catch (e2) {}
  });

  try {
    var originalConsoleError = console.error;
    console.error = function() {
      try {
        var parts = [];
        for (var i = 0; i < arguments.length; i++) {
          var arg = arguments[i];
          if (arg instanceof Error) parts.push(arg.message || String(arg));
          else if (typeof arg === 'object') {
            try { parts.push(JSON.stringify(arg)); } catch (jsonError) { parts.push(String(arg)); }
          } else parts.push(String(arg));
        }
        var joined = parts.join(' ');
        var first = (arguments[0] instanceof Error) ? arguments[0] : null;
        var kind = /css/i.test(joined) ? 'css' : 'js';
        push(
          kind,
          joined,
          (first && first.fileName) ? first.fileName : location.href,
          (first && first.lineNumber) ? first.lineNumber : 0,
          0,
          (first && first.stack) ? first.stack : ''
        );
      } catch (e3) {}
      return originalConsoleError.apply(console, arguments);
    };
  } catch (e4) {}

  try {
    if (window.fetch) {
      var originalFetch = window.fetch;
      window.fetch = function(input, init) {
        var url = (typeof input === 'string') ? input : ((input && input.url) ? input.url : String(input));
        return originalFetch.apply(this, arguments).then(function(response) {
          try {
            if (response && response.status >= 400) {
              push(
                'network',
                'Mạng: HTTP ' + response.status + ' ' + (response.statusText || '') + ' — ' + url,
                url,
                0,
                0,
                ''
              );
            }
          } catch (e5) {}
          return response;
        }, function(fetchError) {
          push(
            'network',
            'Mạng: yêu cầu thất bại — ' + (fetchError && fetchError.message ? fetchError.message : String(fetchError)),
            url,
            0,
            0,
            (fetchError && fetchError.stack) ? fetchError.stack : ''
          );
          throw fetchError;
        });
      };
    }
  } catch (e6) {}

  try {
    if (window.XMLHttpRequest) {
      var originalOpen = XMLHttpRequest.prototype.open;
      var originalSend = XMLHttpRequest.prototype.send;
      XMLHttpRequest.prototype.open = function(method, url) {
        try {
          this.__animeWebDevMethod = method;
          this.__animeWebDevUrl = String(url);
        } catch (e7) {}
        return originalOpen.apply(this, arguments);
      };
      XMLHttpRequest.prototype.send = function() {
        try {
          var xhr = this;
          var method = String(xhr.__animeWebDevMethod || 'GET');
          var url = String(xhr.__animeWebDevUrl || location.href);
          xhr.addEventListener('loadend', function() {
            try {
              if (xhr.status >= 400) {
                push('network', 'Mạng: HTTP ' + xhr.status + ' ' + method + ' ' + url, url, 0, 0, '');
              }
            } catch (e8) {}
          });
          xhr.addEventListener('error', function() {
            push('network', 'Mạng: yêu cầu thất bại — ' + method + ' ' + url, url, 0, 0, '');
          });
          xhr.addEventListener('timeout', function() {
            push('network', 'Mạng: hết thời gian chờ — ' + method + ' ' + url, url, 0, 0, '');
          });
        } catch (e9) {}
        return originalSend.apply(this, arguments);
      };
    }
  } catch (e10) {}
})();
"""

    /** Script to inject after each page load; Eruda is only appended when the user switch is on. */
    fun buildInjection(context: Context, erudaEnabled: Boolean): String {
        val collector = ERROR_COLLECTOR_JS
        return if (erudaEnabled) {
            collector + "\n" + ErudaSupport.scriptFor(context, true)
        } else {
            collector
        }
    }
}

/**
 * JS bridge for the preview WebView. Register it under the name `AnimeWebDevBridge`.
 * [onError] receives `(kind, message, source, line, column, stack, repeatCount)`; the collector batches repeats.
 */
class WebDevJsBridge(
    private val onError: (kind: String, message: String, source: String, line: Int, column: Int, stack: String, count: Int) -> Unit
) {
    @JavascriptInterface
    fun reportError(
        kind: String?,
        message: String?,
        source: String?,
        line: Int,
        column: Int,
        stack: String?,
        count: Int
    ) {
        runCatching {
            onError(
                kind.orEmpty(),
                message.orEmpty(),
                source.orEmpty(),
                line,
                column,
                stack.orEmpty(),
                count.coerceIn(1, 100_000)
            )
        }
    }
}

/** WebView operations for the studio: prelude injection, Eruda toggle and a cache-busting hard reload. */
object WebDevWebViews {

    const val BRIDGE_NAME = "AnimeWebDevBridge"

    fun injectErrorCollector(webView: WebView) {
        runCatching { webView.evaluateJavascript(WebDevScripts.ERROR_COLLECTOR_JS, null) }
    }

    fun injectAfterPageLoad(webView: WebView, context: Context, erudaEnabled: Boolean) {
        runCatching { webView.evaluateJavascript(WebDevScripts.buildInjection(context, erudaEnabled), null) }
    }

    fun setErudaEnabled(webView: WebView, context: Context, enabled: Boolean) {
        runCatching { webView.evaluateJavascript(ErudaSupport.scriptFor(context, enabled), null) }
    }

    /** Hard reload: drop the HTTP cache and reload the current (or given) loopback URL; server sends no-store. */
    fun hardReload(webView: WebView, url: String? = null) {
        runCatching { webView.stopLoading() }
        runCatching { webView.clearCache(true) }
        val target = url?.takeIf { it.isNotBlank() } ?: runCatching { webView.url }.getOrNull()
        if (!target.isNullOrBlank()) {
            runCatching { webView.loadUrl(target) }
        }
    }
}
