package ai.antigem.data.characters

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** Một ảnh nhân vật tìm thấy trong assets/characters, bộ nhớ tải từ URL hoặc tệp người dùng chọn. */
data class CharacterImageSource(
    val uri: String,
    val isGif: Boolean,
    val assetPath: String? = null,
    val file: File? = null
)

/**
 * Kho ảnh nhân vật tách nền (PNG/WebP/GIF) cục bộ:
 * - Đọc `assets/characters/manifest.json` làm nguồn danh sách nhân vật đóng gói.
 * - Tải ảnh bằng BitmapFactory (có inSampleSize) + cache bộ nhớ LruCache, tránh thêm thư viện mới.
 * - Hỗ trợ tải nhân vật từ URL người dùng dán vào `context.filesDir/characters/`.
 */
class CharacterAssetRepository private constructor(private val appContext: Context) {

    private val manifestLock = Any()
    @Volatile private var manifestCache: Map<String, List<String>>? = null
    @Volatile private var assetNamesCache: Set<String>? = null

    private val memoryCache = object : LruCache<String, Bitmap>(cacheSizeBytes()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }

    /** Toàn bộ nhân vật trong manifest: key -> danh sách tệp trong assets/characters. */
    fun manifestCharacters(): Map<String, List<String>> {
        manifestCache?.let { return it }
        synchronized(manifestLock) {
            manifestCache?.let { return it }
            val parsed = runCatching {
                appContext.assets.open(MANIFEST_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.mapCatching { parseManifest(it) }.getOrDefault(emptyMap())
            manifestCache = parsed
            return parsed
        }
    }

    /** Tên các ảnh nhân vật đang có trong assets/characters. */
    fun bundledAssetNames(): Set<String> {
        assetNamesCache?.let { return it }
        synchronized(manifestLock) {
            assetNamesCache?.let { return it }
            val names = runCatching { appContext.assets.list(CHARACTER_ASSET_DIR)?.toSet() }.getOrNull().orEmpty()
            assetNamesCache = names
            return names
        }
    }

    /** Thư mục cache ảnh nhân vật tải từ URL: filesDir/characters/. */
    fun charactersDir(): File = File(appContext.filesDir, CHARACTERS_DIR).apply { mkdirs() }

    /**
     * Phân giải ảnh cho [characterKey] theo thứ tự:
     * 1. Ảnh người dùng chọn / tự nạp (`customUri` dạng đường dẫn hoặc `file://`).
     * 2. Ảnh đã tải từ URL trong `filesDir/characters/` (ưu tiên `_main`, mới nhất).
     * 3. Ảnh trong `assets/characters/manifest.json`.
     * 4. Fallback tên cũ `assets/characters/<key>.(gif|webp|png)` và `filesDir/theme/characters/`.
     */
    fun resolveImage(characterKey: String, customUri: String? = null): CharacterImageSource? {
        val key = characterKey.trim().lowercase()
        val cleanCustom = customUri?.trim()?.takeIf { it.isNotEmpty() }

        if (cleanCustom != null) {
            val customFile = customUriToFile(cleanCustom)
            if (customFile != null && customFile.isFile && customFile.length() > 0L) {
                return CharacterImageSource(
                    uri = customFile.absolutePath,
                    isGif = customFile.extension.equals("gif", ignoreCase = true),
                    file = customFile
                )
            }
            if (cleanCustom.startsWith("file:///android_asset/")) {
                val assetPath = cleanCustom.removePrefix("file:///android_asset/")
                if (assetPath in bundledAssetNames()) {
                    return CharacterImageSource(
                        uri = cleanCustom,
                        isGif = assetPath.endsWith(".gif", ignoreCase = true),
                        assetPath = assetPath
                    )
                }
            }
        }

        // 2. Ảnh tải từ URL lưu trong filesDir/characters/
        val downloadsDir = File(appContext.filesDir, CHARACTERS_DIR)
        if (key.isNotEmpty() && downloadsDir.isDirectory) {
            val candidates = runCatching {
                downloadsDir.listFiles { file ->
                    file.isFile && file.length() > 0L && file.name.lowercase().let { name ->
                        name == "$key.png" || name == "$key.webp" || name == "$key.gif" || name == "$key.jpg" ||
                            name.startsWith("${key}_") || name.startsWith("${key}-") ||
                            (key == "custom_character" && name.startsWith("custom_"))
                    }
                }?.toList().orEmpty()
            }.getOrDefault(emptyList())
            val best = candidates.sortedWith(
                compareByDescending<File> { it.name.lowercase().contains("_main") }
                    .thenByDescending { it.lastModified() }
            ).firstOrNull()
            if (best != null) {
                return CharacterImageSource(
                    uri = best.absolutePath,
                    isGif = best.extension.equals("gif", ignoreCase = true),
                    file = best
                )
            }
        }

        if (key.isEmpty()) return null
        val assets = bundledAssetNames()

        // 3. Manifest là nguồn chính cho bộ ảnh đóng gói
        val manifestFiles = manifestCharacters()[key].orEmpty()
        for (name in manifestFiles) {
            if (name in assets) {
                return CharacterImageSource(
                    uri = "file:///android_asset/$CHARACTER_ASSET_DIR/$name",
                    isGif = name.endsWith(".gif", ignoreCase = true),
                    assetPath = "$CHARACTER_ASSET_DIR/$name"
                )
            }
        }

        // 4. Tương thích tên ảnh cũ và kho theme/characters
        for (ext in SUPPORTED_EXTENSIONS) {
            val filename = "$key.$ext"
            if (filename in assets) {
                return CharacterImageSource(
                    uri = "file:///android_asset/$CHARACTER_ASSET_DIR/$filename",
                    isGif = ext == "gif",
                    assetPath = "$CHARACTER_ASSET_DIR/$filename"
                )
            }
        }
        val legacyDir = File(appContext.filesDir, "theme/characters")
        if (legacyDir.isDirectory) {
            for (ext in SUPPORTED_EXTENSIONS) {
                val file = File(legacyDir, "$key.$ext")
                if (file.isFile && file.length() > 0L) {
                    return CharacterImageSource(
                        uri = file.absolutePath,
                        isGif = ext == "gif",
                        file = file
                    )
                }
            }
        }
        return null
    }

    /** Ảnh đã decode nằm trong cache bộ nhớ (dùng để vẽ ngay frame đầu). */
    fun peekBitmap(uri: String?): Bitmap? = uri?.let { memoryCache.get(it) }

    /** Decode ảnh trên Dispatchers.IO và giữ trong cache bộ nhớ. */
    suspend fun loadBitmapAsync(uri: String): Bitmap? = withContext(Dispatchers.IO) {
        loadBitmap(uri)
    }

    /** Decode ảnh đồng bộ (gọi trên luồng IO); cache theo uri. */
    fun loadBitmap(uri: String): Bitmap? {
        memoryCache.get(uri)?.let { return it }
        val decoded = runCatching { decodeUri(uri) }.getOrNull() ?: return null
        memoryCache.put(uri, decoded)
        return decoded
    }

    fun clearMemoryCache() = memoryCache.evictAll()

    /**
     * Tải ảnh nhân vật tách nền PNG/WebP/GIF từ URL người dùng dán vào và lưu cache ở
     * `context.filesDir/characters/`. Nếu truyền [characterKey], tệp được đặt tiền tố key để
     * [resolveImage] tự ưu tiên ảnh mới nhất cho nhân vật đó.
     */
    suspend fun downloadCharacterFromUrl(
        url: String,
        characterKey: String? = null,
        displayName: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = url.trim()
            val parsed = URL(cleanUrl)
            require(parsed.protocol.equals("http", ignoreCase = true) || parsed.protocol.equals("https", ignoreCase = true)) {
                "URL phải bắt đầu bằng http:// hoặc https://"
            }
            val connection = (parsed.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 25_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AntiGem-Anime/1.0")
            }
            var responseType = ""
            val bytes = try {
                val code = connection.responseCode
                if (code !in 200..299) error("Máy chủ trả về HTTP $code")
                responseType = runCatching { connection.contentType }.getOrNull().orEmpty()
                connection.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_DOWNLOAD_BYTES) error("Ảnh vượt quá 8 MB")
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
            } finally {
                runCatching { connection.disconnect() }
            }
            require(bytes.isNotEmpty()) { "Tệp ảnh rỗng" }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "URL không trả về ảnh hợp lệ" }

            val ext = detectExtension(responseType, parsed.path.orEmpty(), bytes)
            val dir = charactersDir()
            val safeKey = characterKey?.trim()?.lowercase()
                ?.replace(Regex("[^a-z0-9_-]"), "_")?.take(32)?.takeIf { it.isNotEmpty() }
            val baseName = if (safeKey != null) {
                "${safeKey}_${System.currentTimeMillis()}"
            } else {
                val rawName = displayName?.trim()?.lowercase()
                    ?.replace(Regex("[^a-z0-9_-]+"), "_")?.take(24)?.takeIf { it.isNotEmpty() }
                    ?: "custom_${UUID.randomUUID().toString().take(8)}"
                if (rawName.contains("custom")) rawName else "custom_$rawName"
            }
            val target = File(dir, "$baseName.$ext")
            val temp = File(dir, "$baseName.$ext.tmp")
            try {
                temp.outputStream().use { it.write(bytes) }
                if (!temp.renameTo(target)) {
                    target.delete()
                    if (!temp.renameTo(target)) error("Không lưu được ảnh nhân vật")
                }
            } finally {
                if (temp.exists()) runCatching { temp.delete() }
            }
            target
        }
    }

    // ------------------------------------------------------------------ decoding

    private fun decodeUri(uri: String): Bitmap? {
        return when {
            uri.startsWith("file:///android_asset/") -> {
                val path = uri.removePrefix("file:///android_asset/")
                decodeStream { appContext.assets.open(path) }
            }
            uri.startsWith("content://") -> {
                val parsed = Uri.parse(uri)
                decodeStream { appContext.contentResolver.openInputStream(parsed) }
            }
            uri.startsWith("file://") -> {
                val file = runCatching { File(Uri.parse(uri).path ?: "") }.getOrNull()
                file?.let { decodeFile(it) }
            }
            else -> {
                val file = File(uri)
                if (file.isFile) decodeFile(file) else null
            }
        }
    }

    private fun decodeFile(file: File): Bitmap? {
        if (!file.isFile || file.length() <= 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, MAX_DECODE_DIMENSION)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun decodeStream(open: () -> InputStream?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, MAX_DECODE_DIMENSION)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return open()?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun sampleSizeFor(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= maxDimension || height / (sample * 2) >= maxDimension) {
            sample *= 2
        }
        return sample
    }

    private fun customUriToFile(raw: String): File? {
        if (raw.startsWith("content://") || raw.startsWith("http://") || raw.startsWith("https://")) return null
        val path = if (raw.startsWith("file://")) {
            runCatching { Uri.parse(raw).path }.getOrNull() ?: return null
        } else {
            raw
        }
        return runCatching { File(path) }.getOrNull()
    }

    private fun parseManifest(raw: String): Map<String, List<String>> {
        val root = JSONObject(raw)
        val characters = root.optJSONObject("characters") ?: root
        val out = LinkedHashMap<String, List<String>>()
        val keys = characters.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val key = rawKey.trim().lowercase()
            if (key.isEmpty()) continue
            val array = characters.optJSONArray(rawKey) ?: continue
            val files = ArrayList<String>()
            for (i in 0 until array.length()) {
                val name = array.optString(i).trim()
                if (name.isNotEmpty() && name.none { it == '/' || it == '\\' || it == '\u0000' }) {
                    files += name
                }
            }
            if (files.isNotEmpty()) out[key] = files
        }
        return out
    }

    /** Phát hiện đuôi ảnh từ content-type / đường dẫn / magic bytes. */
    private fun detectExtension(contentType: String, path: String, bytes: ByteArray): String {
        val ct = contentType.lowercase()
        val fromPath = path.substringAfterLast('.', "").lowercase()
        return when {
            ct.contains("png") || fromPath == "png" -> "png"
            ct.contains("webp") || fromPath == "webp" -> "webp"
            ct.contains("gif") || fromPath == "gif" -> "gif"
            ct.contains("jpeg") || ct.contains("jpg") || fromPath == "jpg" || fromPath == "jpeg" -> "jpg"
            bytes.size >= 12 && bytes[0].toInt() == 0x52 && bytes[1].toInt() == 0x49 &&
                bytes[2].toInt() == 0x46 && bytes[3].toInt() == 0x46 &&
                bytes[8].toInt() == 0x57 && bytes[9].toInt() == 0x45 &&
                bytes[10].toInt() == 0x42 && bytes[11].toInt() == 0x50 -> "webp"
            bytes.size >= 8 && (bytes[0].toInt() and 0xFF) == 0x89 && bytes[1].toInt() == 0x50 -> "png"
            bytes.size >= 6 && bytes[0].toInt() == 0x47 && bytes[1].toInt() == 0x49 -> "gif"
            bytes.size >= 3 && (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xFF) == 0xD8 -> "jpg"
            else -> "png"
        }
    }

    companion object {
        private const val CHARACTER_ASSET_DIR = "characters"
        private const val MANIFEST_PATH = "characters/manifest.json"
        private const val CHARACTERS_DIR = "characters"
        private const val MAX_DOWNLOAD_BYTES = 8L * 1024 * 1024
        private const val MAX_DECODE_DIMENSION = 1024
        private val SUPPORTED_EXTENSIONS = listOf("gif", "webp", "png")

        @Volatile private var instance: CharacterAssetRepository? = null

        fun get(context: Context): CharacterAssetRepository {
            instance?.let { return it }
            synchronized(this) {
                instance?.let { return it }
                val created = CharacterAssetRepository(context.applicationContext)
                instance = created
                return created
            }
        }

        private fun cacheSizeBytes(): Int {
            val max = Runtime.getRuntime().maxMemory()
            return (max / 10L).coerceIn(2L * 1024 * 1024, 32L * 1024 * 1024).toInt()
        }
    }
}
