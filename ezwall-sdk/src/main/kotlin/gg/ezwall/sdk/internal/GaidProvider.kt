package gg.ezwall.sdk.internal

import android.content.Context
import com.google.android.gms.ads.identifier.AdvertisingIdClient
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

internal object GaidNormalizer {
    private val UUID_RE = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    const val ZERO_GAID: String = "00000000-0000-0000-0000-000000000000"

    /**
     * Normalize an Android Advertising ID. Returns null if absent, opted out, malformed,
     * or Google Play's all-zeros deleted/opt-out sentinel.
     */
    fun normalize(rawId: String?, limitAdTrackingEnabled: Boolean): String? {
        if (limitAdTrackingEnabled || rawId.isNullOrBlank()) return null
        val cleaned = rawId.trim()
        if (!UUID_RE.matches(cleaned)) return null
        val lowered = cleaned.lowercase(Locale.US)
        return if (lowered == ZERO_GAID) null else lowered
    }
}

internal object GaidProvider {
    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "ezwall-gaid").apply { isDaemon = true }
    }

    /**
     * Fetches optional GAID off the main thread with a bounded timeout so unavailable
     * Play Services never blocks opening the offerwall.
     */
    fun fetchAsync(
        context: Context,
        collectGaid: Boolean,
        timeoutMs: Long = 1500L,
        onComplete: (String?) -> Unit,
    ) {
        if (!collectGaid) {
            onComplete(null)
            return
        }
        val appContext = context.applicationContext
        executor.execute {
            val future = executor.submit<String?> {
                try {
                    val info = AdvertisingIdClient.getAdvertisingIdInfo(appContext)
                    GaidNormalizer.normalize(info.id, info.isLimitAdTrackingEnabled)
                } catch (_: Throwable) {
                    null
                }
            }
            val result = try {
                future.get(timeoutMs, TimeUnit.MILLISECONDS)
            } catch (_: Throwable) {
                future.cancel(true)
                null
            }
            onComplete(result)
        }
    }
}
