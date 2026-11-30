package gg.ezwall.sdk;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** Proves clean static Java / Unity AndroidJavaClass interoperability. */
public class JavaInteropCompileTest {
    @Test
    public void javaCallerCanConfigureAndConstructOptionsWithoutKotlinBoilerplate() {
        EzwallConfig config = new EzwallConfig("https://dev.ezwall.org", false);
        Ezwall.configure(config);

        assertEquals("https://dev.ezwall.org", Ezwall.getConfig().getBaseUrl());
        assertFalse(Ezwall.getConfig().getCollectGaid());

        EzwallOptions defaultOptions = new EzwallOptions();
        assertEquals(EzwallView.ALL, defaultOptions.getView());

        EzwallOptions scopedOptions = new EzwallOptions(EzwallView.OFFERS, "campaign-1");
        assertEquals(EzwallView.OFFERS, scopedOptions.getView());
        assertEquals("campaign-1", scopedOptions.getSubId1());

        // Reset to default for subsequent tests.
        Ezwall.configure(new EzwallConfig());
    }
}
