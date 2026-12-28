package io.github.make_the_snow_fall.snowvault.updates

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

enum class UpdateChannel { STABLE, PREVIEW }

data class GitHubRelease(
    val tag: String,
    val title: String,
    val pageUrl: String,
    val prerelease: Boolean
) {
    val isNewer: Boolean get() = ReleaseVersion.compare(tag, BuildVersion.current) > 0
}

/** The only network request made by the update checker. APK downloads open in GitHub. */
object GitHubReleases {
    const val PROJECT_URL = "https://github.com/make-the-snow-fall/SnowVault"
    private const val API_URL = "https://api.github.com/repos/make-the-snow-fall/SnowVault/releases?per_page=100"

    fun latest(channel: UpdateChannel): GitHubRelease? {
        val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SnowVault-Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw java.io.IOException("GitHub HTTP ${connection.responseCode}")
            }
            val releases = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
            var newest: GitHubRelease? = null
            for (index in 0 until releases.length()) {
                val item = releases.getJSONObject(index)
                if (item.optBoolean("draft")) continue
                val prerelease = item.optBoolean("prerelease")
                if (channel == UpdateChannel.STABLE && prerelease) continue
                val tag = item.optString("tag_name")
                val url = item.optString("html_url")
                if (ReleaseVersion.parse(tag) == null || !url.startsWith("$PROJECT_URL/releases/tag/")) continue
                val title = item.optString("name").ifBlank { tag }
                val candidate = GitHubRelease(tag, title, url, prerelease)
                if (newest == null || ReleaseVersion.compare(candidate.tag, newest.tag) > 0) {
                    newest = candidate
                }
            }
            return newest
        } finally {
            connection.disconnect()
        }
    }
}

object BuildVersion {
    // BuildConfig is generated from app/build.gradle.kts.
    val current: String get() = io.github.make_the_snow_fall.snowvault.BuildConfig.VERSION_NAME
}

/** Semantic version comparison, including a lower precedence for preview suffixes. */
internal object ReleaseVersion {
    private val pattern = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-([0-9A-Za-z.-]+))?$")

    internal fun parse(tag: String): Pair<List<Int>, List<String>>? {
        val match = pattern.matchEntire(tag) ?: return null
        val numbers = (1..3).map { match.groupValues[it].toIntOrNull() ?: return null }
        val suffix = match.groupValues[4]
        return numbers to if (suffix.isEmpty()) emptyList() else suffix.split('.')
    }

    fun compare(left: String, right: String): Int {
        val a = parse(left) ?: return -1
        val b = parse(right) ?: return 1
        for (i in 0..2) {
            val difference = a.first[i].compareTo(b.first[i])
            if (difference != 0) return difference
        }
        if (a.second.isEmpty() && b.second.isNotEmpty()) return 1
        if (b.second.isEmpty() && a.second.isNotEmpty()) return -1
        for (i in 0 until minOf(a.second.size, b.second.size)) {
            val av = a.second[i]
            val bv = b.second[i]
            val ai = av.toIntOrNull()
            val bi = bv.toIntOrNull()
            val difference = when {
                ai != null && bi != null -> ai.compareTo(bi)
                ai != null -> -1
                bi != null -> 1
                else -> av.compareTo(bv)
            }
            if (difference != 0) return difference
        }
        return a.second.size.compareTo(b.second.size)
    }
}
