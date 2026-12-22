package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.util.UUID

data class LocalScanResult(
    val mediaItems: List<MediaEntity>,
    val subtitles: List<SubtitleTrackEntity>,
    val filesScanned: Int
)

/**
 * Zero-permission Storage Access Framework media scanner.
 * Scans a user-chosen folder for MP4/MKV/WebM videos and pairs sibling .srt/.vtt subtitles by stem.
 * Includes strict canonical path containment helper mirroring the backend path-traversal guard.
 */
object MediaScanner {

    private val videoExtensions = setOf("mp4", "mkv", "webm")
    private val subtitleExtensions = setOf("srt", "vtt")

    /** Ensures a resolved path stays strictly inside baseRoot with separator boundary check. */
    fun isPathWithinRoot(baseRoot: File, candidate: File): Boolean {
        val rootCanonical = baseRoot.canonicalPath
        val targetCanonical = candidate.canonicalPath
        return targetCanonical == rootCanonical || targetCanonical.startsWith(rootCanonical + File.separator)
    }

    fun scanTreeUri(context: Context, treeUri: Uri): LocalScanResult {
        val resolver = context.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return LocalScanResult(emptyList(), emptyList(), 0)

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        val videos = mutableListOf<Triple<String, Uri, String>>() // stem, uri, filename
        val subtitleFiles = mutableListOf<Triple<String, Uri, String>>() // stem, uri, ext
        var totalFiles = 0

        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0) ?: continue
                val displayName = cursor.getString(1) ?: continue
                val ext = displayName.substringAfterLast('.', "").lowercase()
                val stem = displayName.substringBeforeLast('.', displayName)
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                totalFiles++

                when (ext) {
                    in videoExtensions -> videos.add(Triple(stem, docUri, displayName))
                    in subtitleExtensions -> subtitleFiles.add(Triple(stem, docUri, ext))
                }
            }
        }

        val mediaEntities = mutableListOf<MediaEntity>()
        val subtitleEntities = mutableListOf<SubtitleTrackEntity>()
        val artworkCycle = listOf("solaris", "monsoon", "vermilion", "circuit")

        videos.forEachIndexed { idx, (stem, uri, filename) ->
            val safeId = "local-${stem.lowercase().replace(Regex("[^a-z0-9]+"), "-")}-${UUID.randomUUID().toString().take(6)}"
            val cleanTitle = stem.replace(Regex("[._-]+"), " ").trim().uppercase()
            val ext = filename.substringAfterLast('.', "mp4").uppercase()

            mediaEntities.add(
                MediaEntity(
                    id = safeId,
                    title = cleanTitle.ifEmpty { filename },
                    type = if (Regex("""S\d{1,2}E\d{1,2}""", RegexOption.IGNORE_CASE).containsMatchIn(filename)) "SERIES" else "MOVIE",
                    releaseYear = 2026,
                    runtimeMinutes = 90,
                    rating = 8.0,
                    maturityRating = "NR",
                    genresCsv = "Local Library",
                    synopsis = "Imported from local storage via Storage Access Framework: $filename",
                    castCsv = "Local Media",
                    director = "Personal Archive",
                    videoUrl = uri.toString(),
                    trailerUrl = uri.toString(),
                    codecLabel = "$ext · SAF",
                    resolutionLabel = "LOCAL",
                    isFeatured = false,
                    isVisible = true,
                    sourceKind = "LOCAL_SAF",
                    localFileUri = uri.toString(),
                    artworkKey = artworkCycle[idx % artworkCycle.size],
                    accentHex = 0xFFE50914,
                    audioTracksCsv = "Default Track",
                    qualityOptionsCsv = "Original",
                    filePathHint = filename
                )
            )

            // Pair matching external .srt/.vtt subtitle tracks sharing the video filename stem
            subtitleFiles.filter { it.first.startsWith(stem, ignoreCase = true) }.forEach { (_, subUri, subExt) ->
                val rawText = runCatching {
                    resolver.openInputStream(subUri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                if (rawText.isNotBlank()) {
                    val lang = inferLangCode(subUri.lastPathSegment.orEmpty())
                    subtitleEntities.add(
                        SubtitleTrackEntity(
                            id = "sub-$safeId-$lang-${subtitleEntities.size}",
                            mediaId = safeId,
                            langCode = lang,
                            label = "${lang.uppercase()} (${subExt.uppercase()})",
                            format = subExt.uppercase(),
                            rawContent = rawText
                        )
                    )
                }
            }
        }

        return LocalScanResult(mediaEntities, subtitleEntities, totalFiles)
    }

    private fun inferLangCode(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains(".hi.") -> "hi"
            lower.contains(".es.") -> "es"
            lower.contains(".fr.") -> "fr"
            lower.contains(".ja.") -> "ja"
            else -> "en"
        }
    }
}
