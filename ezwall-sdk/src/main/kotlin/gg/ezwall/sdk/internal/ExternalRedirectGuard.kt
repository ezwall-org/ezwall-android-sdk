package gg.ezwall.sdk.internal

/**
 * Restricts which URLs the Ezwall WebView JS bridge is allowed to open in Chrome Custom Tabs.
 */
internal object ExternalRedirectGuard {
    private val PARTNER_REDIRECT_PATH_RE =
        Regex("^/api/v1/partner/(?:out|survey-profile-out)/[A-Za-z0-9_-]{16,128}$")

    /**
     * Strict allowlist for window.EzwallAndroid.openExternalUrl(url):
     * must be HTTPS on the pinned Ezwall origin matching a single-use offer/survey redirect ticket.
     */
    fun isAllowedExternalRedirect(baseUrl: String, candidateUrl: String?): Boolean {
        if (candidateUrl.isNullOrBlank()) return false
        if (candidateUrl.any { it.code < 32 || it.code == 127 }) return false
        val origin = WallUrlBuilder.normalizeBaseUrl(baseUrl) ?: return false
        val uri = WallUrlBuilder.parseUri(candidateUrl) ?: return false
        if (!WallUrlBuilder.matchesOrigin(origin, uri)) return false
        if (uri.rawQuery != null || uri.rawFragment != null) return false
        val path = uri.rawPath ?: return false
        return PARTNER_REDIRECT_PATH_RE.matches(path)
    }

    /**
     * Safe fallback for unexpected top-level external links navigated inside the WebView:
     * only plain HTTPS URLs without credentials or control characters may leave to Custom Tabs.
     */
    fun isSafeHttpsFallback(candidateUrl: String?): Boolean {
        if (candidateUrl.isNullOrBlank()) return false
        if (candidateUrl.any { it.code < 32 || it.code == 127 }) return false
        val uri = WallUrlBuilder.parseUri(candidateUrl) ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (uri.userInfo != null) return false
        return !uri.host.isNullOrBlank()
    }
}
