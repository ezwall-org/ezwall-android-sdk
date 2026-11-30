package gg.ezwall.sdk

import gg.ezwall.sdk.internal.ExternalRedirectGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalRedirectGuardTest {
    @Test
    fun allowsOnlyPinnedOriginSingleUsePartnerRedirects() {
        assertTrue(
            ExternalRedirectGuard.isAllowedExternalRedirect(
                "https://dev.ezwall.org",
                "https://dev.ezwall.org/api/v1/partner/out/8Qk3mT7xR4bLp0sVnA3dYc6FhJ1uWg8Z",
            )
        )
        assertTrue(
            ExternalRedirectGuard.isAllowedExternalRedirect(
                "https://dev.ezwall.org",
                "https://dev.ezwall.org/api/v1/partner/survey-profile-out/8Qk3mT7xR4bLp0sVnA3dYc6FhJ1uWg8Z",
            )
        )

        // Rejects foreign origins, query strings, fragments, non-https, traversal, arbitrary endpoints.
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "https://evil.example/api/v1/partner/out/8Qk3mT7xR4bLp0sVnA3dYc6FhJ1uWg8Z"))
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "http://dev.ezwall.org/api/v1/partner/out/8Qk3mT7xR4bLp0sVnA3dYc6FhJ1uWg8Z"))
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "https://dev.ezwall.org/api/v1/partner/out/8Qk3mT7xR4bLp0sVnA3dYc6FhJ1uWg8Z?extra=1"))
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "https://dev.ezwall.org/admin"))
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "javascript:alert(1)"))
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "file:///etc/passwd"))
        assertFalse(ExternalRedirectGuard.isAllowedExternalRedirect("https://dev.ezwall.org", "intent://scan/#Intent;end"))
    }

    @Test
    fun safeHttpsFallbackRejectsNonHttpsAndCredentials() {
        assertTrue(ExternalRedirectGuard.isSafeHttpsFallback("https://play.google.com/store/apps/details?id=com.example.app"))
        assertFalse(ExternalRedirectGuard.isSafeHttpsFallback("http://play.google.com/store/apps/details?id=com.example.app"))
        assertFalse(ExternalRedirectGuard.isSafeHttpsFallback("https://user:pass@play.google.com/"))
        assertFalse(ExternalRedirectGuard.isSafeHttpsFallback("javascript:alert(1)"))
        assertFalse(ExternalRedirectGuard.isSafeHttpsFallback("file:///sdcard/test"))
    }
}
