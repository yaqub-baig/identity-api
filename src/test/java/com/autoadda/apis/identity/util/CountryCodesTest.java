package com.autoadda.apis.identity.util;

import com.autoadda.apis.identity.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CountryCodesTest {

    @Test
    void normalizesCaseAndWhitespace() {
        assertEquals("AE", CountryCodes.normalize(" ae "));
        assertEquals("IN", CountryCodes.normalize("IN"));
    }

    @Test
    void rejectsUnknownOrMalformedCodes() {
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalize("XX"));
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalize("UAE"));
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalize(""));
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalize(null));
    }
}
