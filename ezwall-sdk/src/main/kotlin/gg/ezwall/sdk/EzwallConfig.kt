package gg.ezwall.sdk

/**
 * Global configuration for the Ezwall Android SDK.
 *
 * @property baseUrl HTTPS origin of the Ezwall host (default: https://ezwall.org).
 * @property collectGaid Whether to read optional Google Advertising ID (GAID) off the main thread.
 *                       Set to false for child-directed or Families Policy apps.
 */
data class EzwallConfig @JvmOverloads constructor(
    val baseUrl: String = DEFAULT_BASE_URL,
    val collectGaid: Boolean = true,
) {
    companion object {
        const val DEFAULT_BASE_URL: String = "https://ezwall.org"
    }
}
