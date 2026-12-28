package com.autoadda.apis.identity.util;

import java.util.Locale;

/** Canonical form for stored and looked-up emails: trimmed, lower case, blank as null. */
public final class EmailNormalizer {

    private EmailNormalizer() {
    }

    public static String normalize(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
