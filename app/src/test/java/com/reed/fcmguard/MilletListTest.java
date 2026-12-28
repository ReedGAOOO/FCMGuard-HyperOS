package com.reed.fcmguard;

import org.junit.Test;
import static org.junit.Assert.*;

public final class MilletListTest {
    @Test public void compact() {
        assertEquals("a,b,g", MilletList.repair("a,b", "x, y", "g"));
    }

    @Test public void spaced() {
        assertEquals("a, b, g", MilletList.repair("a, b", null, "g"));
    }

    @Test public void noCosmeticWrites() {
        String raw = "  a , b, g,,a ";
        assertSame(raw, MilletList.repair(raw, null, "g"));
    }

    @Test public void snapshotPreservesSpacingThroughReset() {
        String backup = MilletList.normalize("a, b, g");
        assertEquals("a, b, g", MilletList.repair(",, ", backup, "g"));
    }

    @Test public void distinctTokensOnly() {
        assertEquals("one, two, g", MilletList.repair(" ,one, two, one,,", null, " g "));
        assertFalse(MilletList.contains("g.extra,ag", "g"));
        assertFalse(MilletList.contains(" , ", " "));
        assertTrue(MilletList.contains("a, g ,b", "g"));
    }

    @Test public void defaultsAndCustomItem() {
        assertEquals("com.tencent.mm,com.android.vending,custom", MilletList.repair(null, null, "custom"));
        assertEquals("a,g", MilletList.repair("a", "b, c", "g"));
    }

    @Test public void verifyReadBackBeforeReconnect() {
        assertTrue(MilletList.verified("a, g", "a,g", "g"));
        assertFalse(MilletList.verified("a,g", null, "g"));
        assertFalse(MilletList.verified("a,g", "a", "g"));
        assertFalse(MilletList.verified("a,g", "g", "g"));
    }
}
