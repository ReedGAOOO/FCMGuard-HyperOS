package com.reed.fcmguard;

import org.junit.Test;
import static com.reed.fcmguard.NightRule.GMS;
import static com.reed.fcmguard.NightRule.Result.*;
import static org.junit.Assert.*;

public class NightRuleTest {
    private static final class Device implements NightRule.Port {
        String raw;
        NightRule.Change journal;
        int reads, writes, thaws, reconnects, saves;
        boolean deny, throwRead, reject, corrupt, failSave, failThaw, failReconnect;
        int race;

        public boolean canWrite() { return !deny; }
        public String read() {
            if (throwRead) throw new SecurityException();
            if (++reads == race) raw = "external";
            return raw;
        }
        public boolean write(String value) {
            writes++;
            assertNotNull("no unjournaled writes", journal);
            if (reject) return false;
            raw = corrupt ? value + "_external" : value;
            return true;
        }
        public void save(NightRule.Change change) {
            saves++;
            if (failSave) throw new IllegalStateException();
            journal = change;
        }
        public void thaw() {
            thaws++;
            if (failThaw) throw new SecurityException();
        }
        public void reconnect() {
            reconnects++;
            if (failReconnect) throw new SecurityException();
        }
    }

    private final Device d = new Device();
    private NightRule engine = new NightRule(d, 1, true);

    private NightRule.Result check(long now) { return engine.check(d.journal, now, false); }
    private NightRule.Result disable() { return engine.disable(d.journal, false); }

    @Test public void exactTokens() {
        assertFalse(NightRule.contains(null));
        assertFalse(NightRule.contains(" " + GMS));
        assertFalse(NightRule.contains(GMS + ".extra"));
        assertTrue(NightRule.contains("x_" + GMS + "_y"));
        assertEquals("a__" + GMS, NightRule.append("a__"));
        assertEquals(GMS, NightRule.append(""));
    }

    @Test public void unknownRomDoesNotCreateMissingKey() {
        engine = new NightRule(d, 1, false);
        assertEquals(UNSUPPORTED, check(0));
        assertEquals(0, d.writes);
        assertNull(d.journal);
    }

    @Test public void permissionDenied() {
        d.deny = true;
        assertEquals(FAILED, check(0));
        assertEquals(0, d.writes);
        assertEquals(0, d.thaws);
    }

    @Test public void readDenied() {
        d.throwRead = true;
        assertEquals(FAILED, check(0));
        assertEquals(0, d.writes);
    }

    @Test public void journalFailurePreventsWrite() {
        d.failSave = true;
        assertEquals(FAILED, check(0));
        assertEquals(0, d.writes);
    }

    @Test public void providerRejects() {
        d.reject = true;
        assertEquals(FAILED, check(0));
        assertNull(d.journal);
        assertEquals(0, d.thaws);
        assertEquals(0, d.reconnects);
    }

    @Test public void raceBeforeJournal() {
        d.race = 2;
        assertEquals(FAILED, check(0));
        assertEquals("external", d.raw);
        assertEquals(0, d.writes);
    }

    @Test public void raceDuringJournal() {
        d.race = 3;
        assertEquals(FAILED, check(0));
        assertEquals("external", d.raw);
        assertNull(d.journal);
        assertEquals(0, d.writes);
    }

    @Test public void wrongReadbackEvenWithGms() {
        d.corrupt = true;
        assertEquals(FAILED, check(0));
        assertEquals(0, d.thaws);
        assertEquals(0, d.reconnects);
        assertEquals(REVIEW, disable());
        assertEquals(GMS + "_external", d.raw);
    }

    @Test public void backoffAndManualRetry() {
        d.reject = true;
        check(0);
        d.reject = false;
        assertEquals(FAILED, check(59_999));
        assertEquals(1, d.writes);
        assertEquals(PRESENT, engine.check(d.journal, 59_999, true));
    }

    @Test public void fallbackAfterBackoff() {
        d.reject = true;
        check(0);
        d.reject = false;
        assertEquals(PRESENT, check(60_000));
        assertEquals(2, d.writes);
    }

    @Test public void observerFeedbackIsIdle() {
        assertEquals(PRESENT, check(0));
        int saves = d.saves;
        for (int i = 1; i <= 100; i++) assertEquals(PRESENT, check(i));
        assertEquals(saves, d.saves);
        assertEquals(1, d.writes);
        assertEquals(1, d.reconnects);
        assertEquals(1, d.thaws);
    }

    @Test public void boundedRecoveryAfterRomReset() {
        check(0);
        d.raw = "new";
        assertEquals(LIMITED, check(400));
        assertEquals("new_" + GMS, d.raw);
        assertEquals(1, d.reconnects);
        assertEquals(PRESENT, check(11_000));
        assertEquals(2, d.reconnects);
        assertEquals(2, d.writes);
        assertEquals(OFF, disable());
        assertEquals("new", d.raw);
    }

    @Test public void repeatedRomOverwritesCannotCauseAWriteLoop() {
        check(0);
        for (int i = 1; i <= 100; i++) {
            d.raw = "rom";
            check(i * 400L);
        }
        assertEquals(2, d.writes);
        assertEquals(PRESENT, check(60_000));
        assertEquals(3, d.writes);
        assertEquals("rom_" + GMS, d.raw);
    }

    @Test public void failedCleanupCannotEraseRollbackRecord() {
        d.raw = "a_b";
        check(0);
        d.reject = true;
        assertEquals(FAILED, disable());
        assertNotNull(d.journal);
        d.reject = false;
        assertEquals(OFF, disable());
        assertEquals("a_b", d.raw);
    }

    @Test public void uncertainOwnershipSurvivesRebootRefresh() {
        check(0);
        d.raw = "external_" + GMS;
        engine = new NightRule(d, 2, true);
        assertEquals(LIMITED, check(10_000));
        assertEquals(REVIEW, disable());
        assertTrue(d.raw.startsWith("external_" + GMS));
    }

    @Test public void independentRecoveryRequests() {
        d.failThaw = true;
        assertEquals(LIMITED, check(0));
        assertEquals(1, d.reconnects);
        d.failThaw = false;
        d.failReconnect = true;
        assertEquals(LIMITED, check(10_000));
        d.failReconnect = false;
        assertEquals(PRESENT, check(20_000));
        assertEquals(1, d.writes);
    }

    @Test public void processRestartDoesNotRewrite() {
        check(0);
        engine = new NightRule(d, 1, true);
        assertEquals(PRESENT, check(100));
        assertEquals(1, d.writes);
        assertEquals(OFF, disable());
        assertEquals("", d.raw);
    }

    @Test public void rebootRefreshesOnceAndRestoresOriginalDelimiters() {
        d.raw = "a_b__";
        check(0);
        engine = new NightRule(d, 2, true);
        check(1);
        check(2);
        assertEquals(2, d.writes);
        assertEquals("a_b__" + GMS + "_", d.raw);
        assertEquals(OFF, disable());
        assertEquals("a_b__", d.raw);
    }

    @Test public void preexistingEntryOnlyRefreshes() {
        d.raw = "original_" + GMS + "_";
        check(0);
        assertEquals("original_" + GMS, d.raw);
        assertEquals(OFF, disable());
        assertEquals("original_" + GMS + "_", d.raw);
    }

    @Test public void preexistingEntryRemainsAfterRebuild() {
        d.raw = GMS;
        check(0);
        d.raw = "new";
        check(20_000);
        assertEquals(OFF, disable());
        assertEquals("new_" + GMS, d.raw);
    }

    @Test public void noUnverifiedDeletionAfterCrash() {
        d.raw = GMS;
        d.journal = new NightRule.Change("", GMS, false, false, 1);
        assertEquals(LIMITED, check(0));
        assertEquals(REVIEW, disable());
        assertEquals(0, d.writes);
    }

    @Test public void externallyModifiedValueNeedsConsent() {
        check(0);
        d.raw = "x_" + GMS + "_y";
        assertEquals(REVIEW, disable());
        assertEquals("x_" + GMS + "_y", d.raw);
        assertEquals(OFF, engine.disable(d.journal, true));
        assertEquals("x_y", d.raw);
    }

    @Test public void rememberExternalEditAcrossRestart() {
        check(0);
        d.raw = "x_" + GMS;
        assertEquals(LIMITED, check(500));
        d.raw = GMS;
        engine = new NightRule(d, 1, true);
        assertEquals(REVIEW, disable());
        assertEquals(GMS, d.raw);
    }

    @Test public void explicitCleanupOnlyRemovesOneExactEntry() {
        check(0);
        d.raw = GMS + "_" + GMS + "_x";
        assertEquals(OFF, engine.disable(d.journal, true));
        assertEquals(GMS + "_x", d.raw);
    }

    @Test public void disabledWithMissingTokenDoesNotRewrite() {
        check(0);
        d.raw = "a_b";
        assertEquals(OFF, disable());
        assertEquals("a_b", d.raw);
        assertNull(d.journal);
        assertEquals(1, d.writes);
    }

    @Test public void revocationLeavesCleanupRetryable() {
        check(0);
        d.deny = true;
        assertEquals(FAILED, disable());
        assertNotNull(d.journal);
        d.deny = false;
        assertEquals(OFF, disable());
        assertNull(d.journal);
    }

    @Test public void concurrentCleanupDoesNotOverwrite() {
        check(0);
        d.race = d.reads + 2;
        assertEquals(FAILED, disable());
        assertEquals("external", d.raw);
        assertEquals(1, d.writes);
    }
}
