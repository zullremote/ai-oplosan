package ai.bayurizki.oplosan.update

import ai.bayurizki.oplosan.data.UpdateDefaults
import org.json.JSONArray
import org.json.JSONObject

class UpdateException(message: String) : Exception(message)

/** Semantic version `major.minor.patch`; optional pre-release/build suffixes are ignored. */
data class SemVer(val major: Int, val minor: Int, val patch: Int) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        fun parse(raw: String?): SemVer? {
            if (raw == null) return null
            var cleaned = raw.trim()
            if (cleaned.startsWith("v") || cleaned.startsWith("V")) cleaned = cleaned.substring(1)
            val core = cleaned.substringBefore("-").substringBefore("+")
            val parts = core.split(".")
            if (parts.size != 3) return null
            val numbers = ArrayList<Int>(3)
            for (part in parts) {
                if (part.isEmpty() || part.any { !it.isDigit() }) return null
                val value = part.toIntOrNull() ?: return null
                numbers += value
            }
            return SemVer(numbers[0], numbers[1], numbers[2])
        }
    }
}

data class UpdateAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class UpdateInfo(
    val tagName: String,
    val version: SemVer,
    val versionLabel: String,
    val releaseName: String,
    val changelog: String,
    val htmlUrl: String,
    val asset: UpdateAsset?
)

/** Pure parser for the GitHub Releases API `releases/latest` response. */
object UpdateParser {

    fun parseRelease(json: String): UpdateInfo {
        val root = try {
            JSONObject(json.trim())
        } catch (e: Exception) {
            throw UpdateException("Respons endpoint update bukan JSON yang valid.")
        }

        val tag = root.optString("tag_name").trim()
        if (tag.isEmpty()) {
            val apiMessage = root.optString("message").trim()
            throw UpdateException(
                if (apiMessage.isNotEmpty()) "GitHub API: $apiMessage"
                else "Rilis tidak memiliki tag_name."
            )
        }

        val version = SemVer.parse(tag)
            ?: throw UpdateException("Format tag rilis tidak valid: $tag")
        val body = if (root.isNull("body")) "" else root.optString("body", "")
        val releaseName = root.optString("name", "").trim().ifBlank { tag }
        val htmlUrl = root.optString("html_url", "").trim()
        val asset = selectApkAsset(root.optJSONArray("assets"), version.toString())

        return UpdateInfo(
            tagName = tag,
            version = version,
            versionLabel = version.toString(),
            releaseName = releaseName,
            changelog = body,
            htmlUrl = htmlUrl,
            asset = asset
        )
    }

    /**
     * Filters the GitHub `assets` array for an asset whose name ends with `-release.apk` and
     * returns its `browser_download_url`. Returns null when no installable APK asset exists.
     */
    fun selectApkAsset(assets: JSONArray?, preferredVersion: String? = null): UpdateAsset? {
        if (assets == null) return null
        val candidates = ArrayList<UpdateAsset>()
        for (i in 0 until assets.length()) {
            val obj = assets.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            val url = obj.optString("browser_download_url", "").trim()
            if (!name.endsWith(UpdateDefaults.APK_ASSET_SUFFIX)) continue
            if (!url.startsWith("http://") && !url.startsWith("https://")) continue
            candidates += UpdateAsset(
                name = name,
                downloadUrl = url,
                sizeBytes = obj.optLong("size", 0L).coerceAtLeast(0L)
            )
        }
        if (candidates.isEmpty()) return null
        if (preferredVersion != null) {
            candidates.firstOrNull { it.name.contains(preferredVersion) }?.let { return it }
        }
        return candidates.first()
    }

    /** Compares SemVer `major.minor.patch`; returns true when [latest] is greater than [current]. */
    fun isNewer(latest: SemVer, current: SemVer): Boolean = latest > current

    fun isNewer(latestVersion: String, currentVersion: String): Boolean {
        val latest = SemVer.parse(latestVersion) ?: return false
        val current = SemVer.parse(currentVersion) ?: return false
        return isNewer(latest, current)
    }
}
