package gg.ezwall.sdk

import android.app.Activity
import gg.ezwall.sdk.internal.EzwallSessionStore
import gg.ezwall.sdk.internal.EzwallWallActivity
import gg.ezwall.sdk.internal.WallUrlBuilder

/**
 * Public entry point for the Ezwall Android SDK.
 *
 * All methods are annotated with @JvmStatic / @JvmOverloads for clean Kotlin, Java and Unity interop.
 */
object Ezwall {
    @Volatile
    private var currentConfig: EzwallConfig = EzwallConfig()

    @JvmStatic
    fun configure(config: EzwallConfig) {
        val normalized = WallUrlBuilder.normalizeBaseUrl(config.baseUrl)
            ?: throw IllegalArgumentException("Ezwall baseUrl must be a valid HTTPS origin without path or query")
        currentConfig = config.copy(baseUrl = normalized)
    }

    @JvmStatic
    fun getConfig(): EzwallConfig = currentConfig

    /**
     * Quick launch: opens the hosted Ezwall offerwall directly without a server session call.
     * Never embed a placement API key inside your Android app.
     */
    @JvmStatic
    @JvmOverloads
    fun showOfferwall(
        activity: Activity,
        placementId: String,
        externalUserId: String,
        options: EzwallOptions = EzwallOptions(),
        listener: EzwallListener? = null,
    ) {
        val config = currentConfig
        val launchUrl = WallUrlBuilder.buildQuickLaunchUrl(
            baseUrl = config.baseUrl,
            placementId = placementId,
            externalUserId = externalUserId,
            options = options,
        )
        if (launchUrl == null) {
            listener?.onError(
                EzwallError(
                    EzwallErrorCode.INVALID_PARAMETERS,
                    "Invalid placementId, externalUserId, or subId metadata.",
                )
            )
            return
        }
        launchActivity(activity, config, launchUrl, listener)
    }

    /**
     * Secure server session launch: opens a single-use session URL obtained from your backend
     * via POST /api/v1/partner/sessions.
     */
    @JvmStatic
    @JvmOverloads
    fun showOfferwallWithSessionUrl(
        activity: Activity,
        sessionUrl: String,
        listener: EzwallListener? = null,
    ) {
        val config = currentConfig
        val validated = WallUrlBuilder.validateSessionUrl(config.baseUrl, sessionUrl)
        if (validated == null) {
            listener?.onError(
                EzwallError(
                    EzwallErrorCode.INVALID_SESSION_URL,
                    "Session URL must match the configured Ezwall HTTPS origin and contain a valid one-time #s= code.",
                )
            )
            return
        }
        launchActivity(activity, config, validated, listener)
    }

    private fun launchActivity(
        activity: Activity,
        config: EzwallConfig,
        wallUrl: String,
        listener: EzwallListener?,
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            listener?.onError(
                EzwallError(EzwallErrorCode.INVALID_PARAMETERS, "Host Activity is not active.")
            )
            return
        }
        val token = EzwallSessionStore.register(listener)
        val intent = EzwallWallActivity.createIntent(
            context = activity,
            wallUrl = wallUrl,
            baseUrl = config.baseUrl,
            collectGaid = config.collectGaid,
            listenerToken = token,
        )
        activity.startActivity(intent)
    }
}
