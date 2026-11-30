package gg.ezwall.sdk

/** Wall sections displayed to the player. */
enum class EzwallView(internal val wireValue: String?) {
    ALL(null),
    OFFERS("offers"),
    SURVEYS("surveys"),
}
