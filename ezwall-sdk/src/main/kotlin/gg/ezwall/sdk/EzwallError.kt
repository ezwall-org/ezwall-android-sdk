package gg.ezwall.sdk

enum class EzwallErrorCode {
    INVALID_CONFIG,
    INVALID_PARAMETERS,
    INVALID_SESSION_URL,
    NETWORK_ERROR,
    EXTERNAL_BROWSER_UNAVAILABLE,
}

data class EzwallError(
    val code: EzwallErrorCode,
    val message: String,
)
