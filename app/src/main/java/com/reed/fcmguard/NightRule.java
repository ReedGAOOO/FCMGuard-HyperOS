package com.reed.fcmguard;

import java.util.Objects;

/**
 * Experimental HyperOS 4 allowlist. Based on rsps1008's investigation and
 * implementation in PR #13. One serial worker owns the engine. Settings has
 * no compare-and-set, so check both sides of a write and journal before PUT.
 */
final class NightRule {
    static final String KEY = "com.miui.game.allowlist";
    static final String GMS = "com.google.android.gms";
    static final long RETRY_MS = 60_000L;

    enum Result { OFF, PRESENT, LIMITED, FAILED, REVIEW, UNSUPPORTED }

    interface Port {
        boolean canWrite();
        String read();
        boolean write(String value);
        void save(Change change);
        void thaw();
        void reconnect();
    }

    static final class Change {
        final String before;
        final String expected;
        final boolean keepGms;
        final boolean verified;
        final int boot;

        Change(String before, String expected, boolean keepGms, boolean verified, int boot) {
            this.before = before;
            this.expected = expected;
            this.keepGms = keepGms;
            this.verified = verified;
            this.boot = boot;
        }
    }

    private final Port port;
    private final int boot;
    private final boolean knownBuild;
    private long retryAt;
    private long nextBroadcast;
    private long writeWindowEnd;
    private int recentWrites;
    private boolean recoveryPending;

    NightRule(Port port, int boot, boolean knownBuild) {
        this.port = port;
        this.boot = boot;
        this.knownBuild = knownBuild;
    }

    static boolean contains(String raw) {
        if (raw != null) {
            for (String item : raw.split("_")) if (GMS.equals(item)) return true;
        }
        return false;
    }

    static String append(String raw) {
        if (contains(raw)) return raw;
        if (raw == null || raw.isEmpty()) return GMS;
        return raw + (raw.endsWith("_") ? "" : "_") + GMS;
    }

    // The framework splits on underscores and ignores trailing empty tokens.
    private static String refresh(String current) {
        return current.endsWith("_") ? current.substring(0, current.length() - 1) : current + "_";
    }

    private static String removeOne(String current) {
        int start = ("_" + current + "_").indexOf("_" + GMS + "_");
        if (start < 0) return current;
        int end = start + GMS.length();
        if (end < current.length()) return current.substring(0, start) + current.substring(end + 1);
        return current.substring(0, Math.max(0, start - 1));
    }

    Result check(Change previous, long now, boolean manual) {
        if (!manual && now < retryAt) return Result.FAILED;
        try {
            if (!port.canWrite()) return failed(now);
            String current = port.read();
            // Null may also mean an unknown private key. Never create one on an unknown ROM.
            if (current == null && !knownBuild) return Result.UNSUPPORTED;
            boolean present = contains(current);
            if (present && previous != null && previous.verified
                    && !Objects.equals(current, previous.expected)) {
                previous = new Change(previous.before, previous.expected, previous.keepGms,
                        false, previous.boot);
                port.save(previous);
            }
            if (present && previous != null && previous.boot == boot) {
                // An incomplete PUT cannot be treated as successfully verified after a restart.
                if (!previous.verified) return Result.LIMITED;
                retryAt = 0;
                return recoveryPending ? recover(now) : Result.PRESENT;
            }

            // A ROM may repeatedly overwrite successful PUTs. Allow the initial
            // repair and one further change per minute, then wait for a later check.
            if (now >= writeWindowEnd) {
                writeWindowEnd = now + RETRY_MS;
                recentWrites = 0;
            }
            if (!manual && recentWrites >= 2) return Result.FAILED;

            // Request one cache refresh on activation / reboot, never on ordinary callbacks.
            String candidate = present ? refresh(current) : append(current);
            boolean keep = previous == null ? present : previous.keepGms;
            String before = present && previous != null ? previous.before : current;
            if (!Objects.equals(current, port.read())) return failed(now);
            port.save(new Change(before, candidate, keep, false, boot));
            if (!Objects.equals(current, port.read())) {
                port.save(previous);
                return failed(now);
            }
            recentWrites++;
            if (!port.write(candidate)) {
                port.save(previous);
                return failed(now);
            }
            if (!Objects.equals(candidate, port.read())) return failed(now);
            boolean ownershipKnown = !present || previous == null || previous.verified;
            port.save(new Change(before, candidate, keep, ownershipKnown, boot));
            retryAt = 0;
            Result result = recover(now);
            return ownershipKnown ? result : Result.LIMITED;
        } catch (RuntimeException deniedOrUnavailable) {
            return failed(now);
        }
    }

    private Result failed(long now) {
        retryAt = now + RETRY_MS;
        return Result.FAILED;
    }

    private Result recover(long now) {
        recoveryPending = true;
        if (now < nextBroadcast) return Result.LIMITED;
        nextBroadcast = now + 10_000L;
        boolean dispatched = true;
        try { port.thaw(); } catch (RuntimeException denied) { dispatched = false; }
        try { port.reconnect(); } catch (RuntimeException denied) { dispatched = false; }
        recoveryPending = !dispatched;
        return dispatched ? Result.PRESENT : Result.LIMITED;
    }

    /** No automatic deletion after an external edit or an interrupted write. */
    Result disable(Change change, boolean confirmed) {
        recoveryPending = false;
        retryAt = 0;
        recentWrites = 0;
        try {
            if (change == null) return Result.OFF;
            if (!port.canWrite()) return Result.FAILED;
            String current = port.read();
            if (!contains(current)) {
                port.save(null);
                return Result.OFF;
            }
            boolean unchanged = change.verified && current.equals(change.expected);
            String restore;
            if (change.keepGms) {
                // Undo a delimiter-only refresh only when it still matches our exact write.
                if (!unchanged || !contains(change.before)
                        || !current.equals(refresh(change.before))) {
                    port.save(null);
                    return Result.OFF;
                }
                restore = change.before;
            } else if (unchanged) {
                restore = change.before == null ? "" : change.before;
            } else if (confirmed) {
                restore = removeOne(current);
            } else {
                return Result.REVIEW;
            }
            // An empty string clears the last entry without deleting the vendor key.
            if (!Objects.equals(current, port.read())
                    || !port.write(restore) || !restore.equals(port.read())) return Result.FAILED;
            port.save(null);
            return Result.OFF;
        } catch (RuntimeException deniedOrUnavailable) {
            return Result.FAILED;
        }
    }
}
