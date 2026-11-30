package gg.ezwall.sdk

/** Lifecycle callbacks delivered on the main thread. */
interface EzwallListener {
    fun onOpened() {}
    fun onClosed() {}
    fun onError(error: EzwallError) {}
}
