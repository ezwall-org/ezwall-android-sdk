package gg.ezwall.sdk

import gg.ezwall.sdk.internal.GaidNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GaidNormalizerTest {
    @Test
    fun normalizesValidUuidAndDropsOptOutOrZeroSentinel() {
        assertEquals(
            "a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d",
            GaidNormalizer.normalize(" A1B2C3D4-E5F6-4A7B-8C9D-0E1F2A3B4C5D ", false),
        )
        assertNull(GaidNormalizer.normalize("A1B2C3D4-E5F6-4A7B-8C9D-0E1F2A3B4C5D", true))
        assertNull(GaidNormalizer.normalize(GaidNormalizer.ZERO_GAID, false))
        assertNull(GaidNormalizer.normalize("", false))
        assertNull(GaidNormalizer.normalize(null, false))
        assertNull(GaidNormalizer.normalize("not-a-uuid", false))
    }
}
