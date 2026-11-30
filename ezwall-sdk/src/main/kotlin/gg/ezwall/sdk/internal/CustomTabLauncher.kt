package gg.ezwall.sdk.internal

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent

internal object CustomTabLauncher {
    private const val TOOLBAR_COLOR = 0xFFFFFFFF.toInt()

    /**
     * Opens an HTTPS URL in Chrome Custom Tabs so offers hand off seamlessly to Google Play
     * and surveys preserve real browser cookies. Falls back to ACTION_VIEW if Custom Tabs fails.
     */
    fun open(context: Context, url: String): Boolean {
        val uri = Uri.parse(url)
        try {
            val colors = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(TOOLBAR_COLOR)
                .setNavigationBarColor(Color.WHITE)
                .build()
            val intent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colors)
                .setShowTitle(true)
                .build()
            intent.launchUrl(context, uri)
            return true
        } catch (_: Throwable) {
            // Fall through to default system browser / Play Store resolver.
        }
        return try {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(fallback)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
