package ai.antigem.data.webdev

import ai.antigem.anime.contract.WebDevErrorItem
import ai.antigem.anime.contract.WebDevErrorSeverity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One deduplicated runtime error captured from the preview page. */
data class CollectedWebError(
    val id: String,
    val severity: WebDevErrorSeverity,
    val message: String,
    val source: String,
    val line: Int?,
    val column: Int?,
    val stack: String,
    val count: Int,
    val firstSeenLabel: String,
    val lastSeenLabel: String
) {
    val displayMessage: String get() = if (count > 1) "$message (x$count)" else message
    val location: String get() = buildString {
        if (source.isNotBlank()) {
            append(source)
            line?.let { append(':').append(it) }
            column?.let { append(':').append(it) }
        }
    }
}

/**
 * Deduplicating, bounded error store behind the "Copy báo lỗi cho AI" button.
 *
 * The injected JS batches repeats within 150 ms and reports a count; this collector must still handle plain
 * single reports, so both paths increment the same occurrence counter (`x12`) instead of flooding the log.
 */
class WebDevErrorCollector {

    private val lock = Any()
    private val entries = LinkedHashMap<String, CollectedWebError>()
    private val _errors = MutableStateFlow<List<CollectedWebError>>(emptyList())
    val errors: StateFlow<List<CollectedWebError>> = _errors.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun record(
        message: String?,
        source: String? = null,
        line: Int = 0,
        column: Int = 0,
        stack: String? = null,
        kind: String? = null,
        repeatCount: Int = 1
    ): CollectedWebError? {
        val cleanMessage = message?.trim()?.take(800).orEmpty()
        if (cleanMessage.isEmpty()) return null
        val cleanSource = source?.trim()?.take(400).orEmpty()
        val cleanStack = stack?.trim()?.take(2400).orEmpty()
        val cleanKind = kind?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val severity = when {
            cleanKind == "network" -> WebDevErrorSeverity.NETWORK
            cleanKind == "css" -> WebDevErrorSeverity.CSS
            cleanKind == "js" -> WebDevErrorSeverity.JS
            cleanSource.substringBefore('?').endsWith(".css", ignoreCase = true) -> WebDevErrorSeverity.CSS
            else -> WebDevErrorSeverity.JS
        }
        val lineValue = line.takeIf { it > 0 }
        val columnValue = column.takeIf { it > 0 }
        val key = "${severity.name}|$cleanSource|${lineValue ?: 0}|${columnValue ?: 0}|$cleanMessage"
        val delta = repeatCount.coerceIn(1, 100_000)
        val now = timeFormat.format(Date())
        var result: CollectedWebError?
        synchronized(lock) {
            val existing = entries.remove(key)
            result = if (existing != null) {
                existing.copy(
                    count = (existing.count + delta).coerceAtMost(1_000_000),
                    lastSeenLabel = now,
                    // keep the freshest stack if the earlier one was empty
                    stack = existing.stack.ifEmpty { cleanStack }
                )
            } else {
                CollectedWebError(
                    id = "${entries.size + 1}_${System.nanoTime()}",
                    severity = severity,
                    message = cleanMessage,
                    source = cleanSource,
                    line = lineValue,
                    column = columnValue,
                    stack = cleanStack,
                    count = delta.coerceAtMost(1_000_000),
                    firstSeenLabel = now,
                    lastSeenLabel = now
                )
            }
            // Re-insert at the end so insertion order reflects most-recently-updated first after reversal below.
            entries[key] = result!!
            while (entries.size > MAX_UNIQUE_ERRORS) {
                val oldest = entries.keys.firstOrNull() ?: break
                entries.remove(oldest)
            }
            _errors.value = entries.values.toList().asReversed()
        }
        return result
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            _errors.value = emptyList()
        }
    }

    fun snapshot(): List<CollectedWebError> = _errors.value

    /** Maps the collector to the immutable UI contract list. */
    fun toUiErrors(): List<WebDevErrorItem> = _errors.value.map { error ->
        WebDevErrorItem(
            id = error.id,
            severity = error.severity,
            message = error.displayMessage,
            source = error.location,
            line = error.line,
            timestampLabel = error.lastSeenLabel
        )
    }

    /**
     * Compact Markdown report for one-tap pasting into the AI chat: page, viewport, file:line:column and stack.
     */
    fun formatMarkdown(
        pageUrl: String?,
        viewportWidth: Int?,
        viewportHeight: Int?,
        targetName: String? = null,
        maxStackLines: Int = 8
    ): String {
        val list = _errors.value
        val totalRepeats = list.sumOf { it.count }
        return buildString {
            appendLine("## Báo cáo lỗi WebDevStudio")
            if (!targetName.isNullOrBlank()) appendLine("- Dự án: $targetName")
            appendLine("- Trang: ${pageUrl?.takeIf { it.isNotBlank() } ?: "(chưa rõ)"}")
            val viewport = when {
                viewportWidth != null && viewportHeight != null -> "${viewportWidth} × ${viewportHeight} px"
                viewportWidth != null -> "${viewportWidth} px"
                else -> "không rõ"
            }
            appendLine("- Viewport: $viewport")
            appendLine("- Số lỗi duy nhất: ${list.size} · Tổng lần lặp: $totalRepeats")
            appendLine()
            if (list.isEmpty()) {
                appendLine("Không có lỗi nào được ghi nhận.")
                return@buildString
            }
            list.forEachIndexed { index, error ->
                append(index + 1).append(". [").append(error.severity.name).append("] ")
                append(error.message)
                if (error.count > 1) append(" (x${error.count})")
                appendLine()
                if (error.location.isNotBlank()) {
                    appendLine("   - Vị trí: ${error.location}")
                }
                appendLine("   - Lúc: ${error.lastSeenLabel}")
                if (error.stack.isNotBlank()) {
                    val stackLines = error.stack.lines().take(maxStackLines)
                    appendLine("   - Stack:")
                    appendLine("     ```")
                    stackLines.forEach { line -> appendLine("     $line") }
                    if (error.stack.lines().size > maxStackLines) appendLine("     ...")
                    appendLine("     ```")
                }
            }
        }.trimEnd() + "\n"
    }

    companion object {
        const val MAX_UNIQUE_ERRORS = 80
    }
}
