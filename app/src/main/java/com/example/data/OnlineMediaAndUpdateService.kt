package com.example.data

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class SoundResourceItem(
    val trackId: Long = 0L,
    val title: String = "",
    val artist: String = "",
    val category: String = "",
    val previewUrl: String = "",
    val artworkUrl: String = "",
    val durationMs: Long = 30_000L,
    val localFilePath: String? = null,
)

@Serializable
private data class ItunesSearchResponse(
    val results: List<ItunesTrackDto> = emptyList(),
)

@Serializable
private data class ItunesTrackDto(
    val trackId: Long = 0L,
    val trackName: String = "Untitled Beat",
    val artistName: String = "Unknown Artist",
    val primaryGenreName: String = "Montage",
    val previewUrl: String? = null,
    val artworkUrl100: String? = null,
    val trackTimeMillis: Long = 30_000L,
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
)

data class GitHubReleaseInfo(
    val latestTag: String,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val updateAvailable: Boolean,
)

class OnlineMediaAndUpdateService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun searchOnlineSounds(query: String, categoryLabel: String): Result<List<SoundResourceItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeQuery = URLEncoder.encode(query.ifBlank { "phonk drift montage" }, "UTF-8")
                val url = "https://itunes.apple.com/search?term=$safeQuery&media=music&limit=20"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "StrikeCut/${BuildConfig.VERSION_NAME}")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Sound server returned HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = json.decodeFromString<ItunesSearchResponse>(body)
                    val cacheDir = File(context.filesDir, "online_sounds").apply { mkdirs() }
                    parsed.results.mapNotNull { dto ->
                        val preview = dto.previewUrl ?: return@mapNotNull null
                        val localFile = File(cacheDir, "track_${dto.trackId}.m4a")
                        SoundResourceItem(
                            trackId = dto.trackId,
                            title = dto.trackName,
                            artist = dto.artistName,
                            category = categoryLabel.ifBlank { dto.primaryGenreName },
                            previewUrl = preview,
                            artworkUrl = dto.artworkUrl100.orEmpty(),
                            durationMs = dto.trackTimeMillis.coerceAtLeast(15_000L),
                            localFilePath = if (localFile.exists() && localFile.length() > 0L) localFile.absolutePath else null,
                        )
                    }
                }
            }
        }

    suspend fun downloadSoundToLocal(item: SoundResourceItem): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "online_sounds").apply { mkdirs() }
                val dest = File(dir, "track_${item.trackId}.m4a")
                if (!dest.exists() || dest.length() == 0L) {
                    val request = Request.Builder().url(item.previewUrl).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) error("Download failed (HTTP ${response.code})")
                        val bytes = response.body?.bytes() ?: error("Empty audio payload")
                        dest.writeBytes(bytes)
                    }
                }
                Uri.fromFile(dest)
            }
        }

    suspend fun checkGitHubReleaseUpdate(repoSlug: String): Result<GitHubReleaseInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanRepo = repoSlug.trim().trim('/')
                require(cleanRepo.contains("/")) { "Invalid GitHub repo format (expected owner/repo)" }
                val url = "https://api.github.com/repos/$cleanRepo/releases/latest"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "StrikeCut-Android/${BuildConfig.VERSION_NAME}")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.code == 404) {
                        return@runCatching GitHubReleaseInfo(
                            latestTag = "v${BuildConfig.VERSION_NAME}",
                            releaseName = "Up to date",
                            releaseNotes = "No releases published on $cleanRepo yet.",
                            downloadUrl = "https://github.com/$cleanRepo/releases",
                            updateAvailable = false,
                        )
                    }
                    if (!response.isSuccessful) {
                        error("GitHub check failed (HTTP ${response.code})")
                    }
                    val body = response.body?.string().orEmpty()
                    val dto = json.decodeFromString<GitHubReleaseDto>(body)
                    val isNewer = isRemoteTagNewer(dto.tagName, BuildConfig.VERSION_NAME)
                    GitHubReleaseInfo(
                        latestTag = dto.tagName.ifBlank { "v${BuildConfig.VERSION_NAME}" },
                        releaseName = dto.name.ifBlank { dto.tagName },
                        releaseNotes = dto.body.take(360),
                        downloadUrl = dto.htmlUrl.ifBlank { "https://github.com/$cleanRepo/releases" },
                        updateAvailable = isNewer,
                    )
                }
            }
        }

    companion object {
        fun isRemoteTagNewer(remoteTag: String, currentVersion: String): Boolean {
            val remoteParts = remoteTag.removePrefix("v").removePrefix("V")
                .split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
            val localParts = currentVersion.removePrefix("v").removePrefix("V")
                .split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
            val maxLen = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }
}
