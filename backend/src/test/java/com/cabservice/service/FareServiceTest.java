package com.cabservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cabservice.dto.FareQuote;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FareServiceTest {

    private final FareService fares = new FareService();

    @Test
    void carOffPeakMatchesPostmanContract() {
        FareQuote quote = fares.quote("Car", new BigDecimal("12.5"), false);
        assertEquals(0, new BigDecimal("1687.50").compareTo(quote.totalFareLkr()));
        assertEquals("Car", quote.vehicleType());
        assertEquals("LKR", quote.currency());
        assertFalse(quote.peakHours());
    }

    @Test
    void carPeakAppliesMultiplierAndRoundsHalfUp() {
        FareQuote quote = fares.quote("Car", new BigDecimal("12.5"), true);
        assertEquals(new BigDecimal("2109.38"), quote.totalFareLkr());
        assertTrue(quote.peakHours());
    }

    @Test
    void vehicleTypeParsingIgnoresCaseSpacesAndHyphens() {
        assertEquals("TukTuk", fares.quote("tuk-tuk", BigDecimal.ONE, false).vehicleType());
        assertEquals("TukTuk", fares.quote("Tuk Tuk", BigDecimal.ONE, false).vehicleType());
    }

    @Test
    void rejectsUnsupportedVehicle() {
        assertThrows(IllegalArgumentException.class, () -> fares.quote("Spaceship", BigDecimal.TEN, false));
    }

    @Test
    void rejectsNonPositiveAndExcessiveDistance() {
        assertThrows(IllegalArgumentException.class, () -> fares.quote("Car", BigDecimal.ZERO, false));
        assertThrows(IllegalArgumentException.class, () -> fares.quote("Car", new BigDecimal("-1"), false));
        assertThrows(IllegalArgumentException.class, () -> fares.quote("Car", new BigDecimal("1000.01"), false));
    }
}
