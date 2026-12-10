package com.autoadda.apis.identity.util;

import com.autoadda.apis.identity.exception.InvalidInputException;

import java.util.Locale;
import java.util.Set;

/** ISO 3166-1 alpha-2 country codes (e.g. "AE", "IN"). */
public final class CountryCodes {

    private static final Set<String> ISO_ALPHA2 = Set.of(Locale.getISOCountries());

    private CountryCodes() {
    }

    /** Trims and upper-cases the code; throws if it is not a known ISO alpha-2 code. */
    public static String normalize(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (!ISO_ALPHA2.contains(normalized)) {
            throw new InvalidInputException("nationality must be an ISO 3166-1 alpha-2 country code, e.g. AE");
        }
        return normalized;
    }
}
