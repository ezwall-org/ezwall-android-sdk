package gg.ezwall.sdk

/** Optional launch settings for Quick launch mode. */
data class EzwallOptions @JvmOverloads constructor(
    val view: EzwallView = EzwallView.ALL,
    val subId1: String? = null,
    val subId2: String? = null,
    val subId3: String? = null,
)
