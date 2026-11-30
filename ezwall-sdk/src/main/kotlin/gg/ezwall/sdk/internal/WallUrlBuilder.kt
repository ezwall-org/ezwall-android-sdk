package gg.ezwall.sdk.internal

import gg.ezwall.sdk.EzwallOptions
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

internal object WallUrlBuilder {
    private val UUID_RE = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    private val WALL_PATH_RE = Regex("^/wall/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    /** Validate and normalize an HTTPS origin (no path, query, fragment or credentials). */
    fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val uri = parseUri(trimmed) ?: return null
        if (!"https".equals(uri.scheme, ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() } ?: return null
        if (uri.userInfo != null) return null
        if (!uri.rawPath.isNullOrEmpty() || uri.rawQuery != null || uri.rawFragment != null) return null
        val port = uri.port
        if (port != -1 && (port < 1 || port > 65535)) return null
        return if (port == -1 || port == 443) "https://$host" else "https://$host:$port"
    }

    /** Build a Method-B Quick Launch URL on the configured Ezwall HTTPS origin. */
    fun buildQuickLaunchUrl(
        baseUrl: String,
        placementId: String,
        externalUserId: String,
        options: EzwallOptions = EzwallOptions(),
    ): String? {
        val origin = normalizeBaseUrl(baseUrl) ?: return null
        val pid = placementId.trim()
        if (!UUID_RE.matches(pid)) return null
        if (externalUserId.isBlank() || externalUserId.length > 255) return null

        val params = mutableListOf<Pair<String, String>>()
        params += "user_id" to externalUserId
        options.view.wireValue?.let { params += "view" to it }

        val subids = listOf("subid1" to options.subId1, "subid2" to options.subId2, "subid3" to options.subId3)
        for ((name, value) in subids) {
            if (value == null) continue
            if (!isValidSubId(value)) return null
            params += name to value
        }

        val query = params.joinToString("&") { (k, v) -> "$k=${encodeQueryValue(v)}" }
        return "$origin/wall/${pid.lowercase(Locale.US)}?$query"
    }

    /** Validate a single-use Method-A session URL returned by POST /api/v1/partner/sessions. */
    fun validateSessionUrl(baseUrl: String, rawSessionUrl: String): String? {
        val origin = normalizeBaseUrl(baseUrl) ?: return null
        val trimmed = rawSessionUrl.trim()
        if (trimmed.isEmpty() || trimmed.any { it.code < 32 || it.code == 127 }) return null
        val uri = parseUri(trimmed) ?: return null
        if (!matchesOrigin(origin, uri)) return null
        val path = uri.rawPath ?: return null
        if (!WALL_PATH_RE.matches(path)) return null
        if (!uri.rawQuery.isNullOrEmpty()) return null
        val fragment = uri.rawFragment ?: return null
        val parts = fragment.split("&").map { it.split("=", limit = 2) }
        val codes = parts.filter { it.size == 2 && it[0] == "s" && it[1].length >= 32 }
        if (codes.size != 1) return null
        return trimmed
    }

    /** Returns true only for top-level wall navigation staying strictly on the pinned Ezwall origin. */
    fun isSameOriginWallNavigation(baseUrl: String, candidateUrl: String?): Boolean {
        if (candidateUrl.isNullOrBlank()) return false
        val origin = normalizeBaseUrl(baseUrl) ?: return false
        val uri = parseUri(candidateUrl) ?: return false
        if (!matchesOrigin(origin, uri)) return false
        val path = uri.rawPath ?: return false
        return WALL_PATH_RE.matches(path)
    }

    internal fun matchesOrigin(normalizedOrigin: String, uri: URI): Boolean {
        val expected = parseUri(normalizedOrigin) ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (uri.userInfo != null) return false
        val expectedHost = expected.host?.lowercase(Locale.US) ?: return false
        val actualHost = uri.host?.lowercase(Locale.US) ?: return false
        if (expectedHost != actualHost) return false
        val expectedPort = if (expected.port == -1) 443 else expected.port
        val actualPort = if (uri.port == -1) 443 else uri.port
        return expectedPort == actualPort
    }

    private fun isValidSubId(value: String): Boolean {
        if (value.isEmpty()) return true
        val codePoints = value.codePointCount(0, value.length)
        if (codePoints > 255) return false
        return value.none { it.code < 32 || it.code == 127 }
    }

    private fun encodeQueryValue(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    internal fun parseUri(raw: String): URI? = try {
        URI(raw)
    } catch (_: Exception) {
        null
    }
}
