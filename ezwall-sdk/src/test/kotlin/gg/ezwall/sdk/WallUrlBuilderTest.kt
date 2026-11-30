package gg.ezwall.sdk

import gg.ezwall.sdk.internal.WallUrlBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallUrlBuilderTest {
    private val validPlacement = "11111111-1111-4111-8111-111111111111"

    @Test
    fun normalizeBaseUrlAcceptsHttpsOriginAndRejectsInsecureOrPaths() {
        assertEquals("https://ezwall.org", WallUrlBuilder.normalizeBaseUrl("https://Ezwall.org/"))
        assertEquals("https://dev.ezwall.org", WallUrlBuilder.normalizeBaseUrl("https://dev.ezwall.org:443"))
        assertEquals("https://dev.ezwall.org:8443", WallUrlBuilder.normalizeBaseUrl("https://dev.ezwall.org:8443/"))

        assertNull(WallUrlBuilder.normalizeBaseUrl("http://ezwall.org"))
        assertNull(WallUrlBuilder.normalizeBaseUrl("https://ezwall.org/wall"))
        assertNull(WallUrlBuilder.normalizeBaseUrl("https://ezwall.org?a=1"))
        assertNull(WallUrlBuilder.normalizeBaseUrl("https://user:pass@ezwall.org"))
        assertNull(WallUrlBuilder.normalizeBaseUrl("javascript:alert(1)"))
    }

    @Test
    fun buildQuickLaunchUrlEncodesUserViewAndSubidsSafely() {
        val url = WallUrlBuilder.buildQuickLaunchUrl(
            baseUrl = "https://dev.ezwall.org",
            placementId = validPlacement.uppercase(),
            externalUserId = "player 1+a&b",
            options = EzwallOptions(view = EzwallView.OFFERS, subId1 = "campaign 1", subId2 = "slot/a"),
        )
        assertEquals(
            "https://dev.ezwall.org/wall/$validPlacement?user_id=player%201%2Ba%26b&view=offers&subid1=campaign%201&subid2=slot%2Fa",
            url,
        )
    }

    @Test
    fun buildQuickLaunchUrlRejectsInvalidPlacementUserOrControlChars() {
        assertNull(WallUrlBuilder.buildQuickLaunchUrl("https://ezwall.org", "not-a-uuid", "player-1"))
        assertNull(WallUrlBuilder.buildQuickLaunchUrl("https://ezwall.org", validPlacement, "   "))
        assertNull(WallUrlBuilder.buildQuickLaunchUrl("https://ezwall.org", validPlacement, "x".repeat(256)))
        assertNull(
            WallUrlBuilder.buildQuickLaunchUrl(
                "https://ezwall.org",
                validPlacement,
                "player-1",
                EzwallOptions(subId1 = "bad\nline"),
            )
        )
    }

    @Test
    fun validateSessionUrlPinsOriginAndRequiresSingleUseFragmentCode() {
        val code = "a".repeat(48)
        val valid = "https://dev.ezwall.org/wall/$validPlacement#s=$code&view=surveys"
        assertEquals(valid, WallUrlBuilder.validateSessionUrl("https://dev.ezwall.org", valid))

        // Foreign host, http scheme, missing code, short code, mixed query or wrong path all rejected.
        assertNull(WallUrlBuilder.validateSessionUrl("https://dev.ezwall.org", "https://evil.example/wall/$validPlacement#s=$code"))
        assertNull(WallUrlBuilder.validateSessionUrl("https://dev.ezwall.org", "http://dev.ezwall.org/wall/$validPlacement#s=$code"))
        assertNull(WallUrlBuilder.validateSessionUrl("https://dev.ezwall.org", "https://dev.ezwall.org/wall/$validPlacement#s=short"))
        assertNull(WallUrlBuilder.validateSessionUrl("https://dev.ezwall.org", "https://dev.ezwall.org/wall/$validPlacement?user_id=u1#s=$code"))
        assertNull(WallUrlBuilder.validateSessionUrl("https://dev.ezwall.org", "https://dev.ezwall.org/admin#s=$code"))
    }

    @Test
    fun isSameOriginWallNavigationAllowsOnlyWallRouteOnPinnedOrigin() {
        assertTrue(WallUrlBuilder.isSameOriginWallNavigation("https://ezwall.org", "https://ezwall.org/wall/$validPlacement"))
        assertFalse(WallUrlBuilder.isSameOriginWallNavigation("https://ezwall.org", "https://ezwall.org/api/v1/partner/out/abcdef1234567890"))
        assertFalse(WallUrlBuilder.isSameOriginWallNavigation("https://ezwall.org", "https://evil.example/wall/$validPlacement"))
    }
}
