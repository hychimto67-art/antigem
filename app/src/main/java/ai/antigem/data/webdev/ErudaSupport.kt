package ai.antigem.data.webdev

import android.content.Context
import java.io.File

/**
 * Offline Eruda DevTools loader.
 *
 * The bundle lives at `assets/webdev/eruda.min.js` (MIT, 3.4.1) and is injected only when the user turns the
 * Eruda switch on, so ordinary pages never pay the parse cost. No CDN/network fetch is ever performed.
 * If the asset is missing, a clearly labelled offline fallback panel is shown instead of silently failing.
 */
object ErudaSupport {

    const val ASSET_PATH = "webdev/eruda.min.js"

    fun isBundled(context: Context): Boolean = runCatching {
        context.assets.open(ASSET_PATH).use { it.read() > 0 }
    }.getOrDefault(false)

    fun readBundle(context: Context): String? = runCatching {
        context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /**
     * Script to evaluate after page load (or on toggle). [enabled] false destroys the panel; true injects the
     * offline bundle and calls `eruda.init()`, or installs the explicit missing-bundle notice.
     */
    fun scriptFor(context: Context, enabled: Boolean): String {
        if (!enabled) {
            return """
(function() {
  try {
    if (window.eruda && typeof window.eruda.destroy === 'function') window.eruda.destroy();
    var fb = document.getElementById('__anime_eruda_fallback');
    if (fb && fb.parentNode) fb.parentNode.removeChild(fb);
    window.__animeErudaEnabled = false;
  } catch (e) {}
})();
""".trimIndent()
        }
        val bundle = readBundle(context)
        if (bundle != null) {
            return buildString {
                append("(function() {\n")
                append("  try {\n")
                append("    if (window.__animeErudaEnabled) return;\n")
                append("    if (!window.eruda) {\n")
                // The minified bundle is an IIFE that exposes window.eruda.
                append(bundle)
                append("\n    }\n")
                append("    if (window.eruda && typeof window.eruda.init === 'function') {\n")
                append("      window.eruda.init({ useShadowDom: true, defaults: { displaySize: 46, theme: 'Dark' } });\n")
                append("      window.__animeErudaEnabled = true;\n")
                append("    }\n")
                append("  } catch (e) {\n")
                append("    console.warn('[WebDevStudio] Eruda init failed:', e);\n")
                append("  }\n")
                append("})();\n")
            }
        }
        return """
(function() {
  try {
    if (window.__animeErudaEnabled) return;
    window.__animeErudaEnabled = true;
    if (window.eruda && typeof window.eruda.init === 'function') { window.eruda.init(); return; }
    var id = '__anime_eruda_fallback';
    if (document.getElementById(id)) return;
    var box = document.createElement('div');
    box.id = id;
    box.setAttribute('role', 'status');
    box.style.cssText = 'position:fixed;left:12px;right:12px;bottom:12px;z-index:2147483647;padding:12px 14px;' +
      'border-radius:10px;background:#1c1830;color:#eceaf6;border:1px solid #e6b86a;' +
      'font:13px/1.45 ui-monospace,monospace;box-shadow:0 8px 24px rgba(0,0,0,.35)';
    box.textContent = 'Eruda DevTools chưa có trong assets/webdev/eruda.min.js. Kiểm tra bundle offline rồi thử lại.';
    (document.body || document.documentElement).appendChild(box);
    console.warn('[WebDevStudio] Eruda offline bundle is missing: assets/webdev/eruda.min.js');
  } catch (e) {}
})();
""".trimIndent()
    }

    /** True when the APK actually carries the bundle (for diagnostics in Settings). */
    fun bundleFileAvailable(context: Context): Boolean = isBundled(context)

    /** Only for tooling: a stable local file reference (unused by the runtime, kept Android-free in tests). */
    internal fun assetFile(context: Context, name: String = ASSET_PATH): File =
        File(context.filesDir, name)
}
