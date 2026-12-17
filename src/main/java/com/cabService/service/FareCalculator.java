package com.cabService.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Map;

public class FareCalculator {

    public record FareQuote(
        String vehicleType,
        double distanceKm,
        boolean peakHours,
        double baseFareLkr,
        double perKmRateLkr,
        double multiplier,
        double totalFareLkr
    ) {}

    private static final Map<String, double[]> RATES = Map.of(
        "BIKE", new double[] { 120.0, 55.0 },
        "TUK", new double[] { 150.0, 75.0 },
        "CAR", new double[] { 250.0, 115.0 },
        "VAN", new double[] { 400.0, 165.0 }
    );

    public FareQuote calculate(String rawVehicleType, double distanceKm, boolean peakHours) {
        if (rawVehicleType == null || rawVehicleType.isBlank()) {
            throw new IllegalArgumentException("vehicleType is required");
        }
        if (Double.isNaN(distanceKm) || distanceKm < 0.0 || distanceKm > 1000.0) {
            throw new IllegalArgumentException("distanceKm must be between 0 and 1000");
        }

        String normalized = rawVehicleType.trim().toUpperCase(Locale.ROOT);
        double[] rate = RATES.get(normalized);
        if (rate == null) {
            throw new IllegalArgumentException("Unsupported vehicleType: " + rawVehicleType);
        }

        double base = rate[0];
        double perKm = rate[1];
        double multiplier = peakHours ? 1.25 : 1.0;
        double rawTotal = (base + (distanceKm * perKm)) * multiplier;
        double roundedTotal = BigDecimal.valueOf(rawTotal).setScale(2, RoundingMode.HALF_UP).doubleValue();

        String label = normalized.charAt(0) + normalized.substring(1).toLowerCase(Locale.ROOT);
        return new FareQuote(label, distanceKm, peakHours, base, perKm, multiplier, roundedTotal);
    }
}
