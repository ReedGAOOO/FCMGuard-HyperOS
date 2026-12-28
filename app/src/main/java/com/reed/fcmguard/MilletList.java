package com.reed.fcmguard;

import java.util.LinkedHashSet;

/** MILLET is a CSV of package names. Different ROMs use different spacing. */
final class MilletList {
    private MilletList() {}

    static boolean contains(String value, String required) {
        if (value == null || required == null || required.trim().isEmpty()) return false;
        String wanted = required.trim();
        for (String part : value.split(",")) {
            if (wanted.equals(part.trim())) return true;
        }
        return false;
    }

    static String normalize(String value) {
        return join(parse(value), separator(value));
    }

    static String repair(String current, String backup, String required) {
        if (contains(current, required)) return current;
        LinkedHashSet<String> packages = parse(current);
        String source = current;
        if (packages.isEmpty()) {
            source = backup;
            packages = parse(backup);
        }
        if (packages.isEmpty()) {
            packages.add("com.tencent.mm");
            packages.add("com.android.vending");
        }
        if (required != null && !required.trim().isEmpty()) packages.add(required.trim());
        return join(packages, separator(source));
    }

    static boolean verified(String expected, String actual, String required) {
        return contains(actual, required) && parse(actual).equals(parse(expected));
    }

    private static LinkedHashSet<String> parse(String value) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (value != null) {
            for (String token : value.split(",")) {
                if (!token.trim().isEmpty()) out.add(token.trim());
            }
        }
        return out;
    }

    // Keep the first meaningful separator. A single entry has no format to infer.
    private static String separator(String value) {
        if (value != null) {
            boolean seen = false;
            for (String token : value.split(",")) {
                if (token.trim().isEmpty()) continue;
                if (seen) return token.startsWith(" ") ? ", " : ",";
                seen = true;
            }
        }
        return ",";
    }

    private static String join(LinkedHashSet<String> packages, String separator) {
        StringBuilder out = new StringBuilder();
        for (String name : packages) {
            if (out.length() != 0) out.append(separator);
            out.append(name);
        }
        return out.toString();
    }
}
