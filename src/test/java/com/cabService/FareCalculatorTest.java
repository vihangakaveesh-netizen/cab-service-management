package com.cabService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.cabService.service.FareCalculator;
import com.cabService.service.FareCalculator.FareQuote;
import org.junit.jupiter.api.Test;

class FareCalculatorTest {
    private final FareCalculator calculator = new FareCalculator();

    @Test
    void calculatesStandardCarFare() {
        FareQuote quote = calculator.calculate("Car", 10.0, false);
        assertEquals("Car", quote.vehicleType());
        assertEquals(1400.0, quote.totalFareLkr());
    }

    @Test
    void appliesPeakSurgeMultiplier() {
        FareQuote quote = calculator.calculate("tuk", 10.0, true);
        assertEquals("Tuk", quote.vehicleType());
        assertEquals(1125.0, quote.totalFareLkr());
    }

    @Test
    void rejectsInvalidVehicleOrNegativeDistance() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate("Helicopter", 5.0, false));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate("Bike", -1.0, false));
    }
}
