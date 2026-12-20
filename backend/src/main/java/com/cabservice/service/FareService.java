package com.cabservice.service;

import com.cabservice.domain.VehicleType;
import com.cabservice.dto.FareQuote;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

/** Fare = (base + perKm * distance) * (1.25 when peak), rounded HALF_UP to 2 decimals (LKR). */
@Service
public class FareService {

    static final BigDecimal PEAK_MULTIPLIER = new BigDecimal("1.25");
    static final BigDecimal MAX_DISTANCE_KM = new BigDecimal("1000");

    public FareQuote quote(String vehicleType, BigDecimal distanceKm, boolean peak) {
        return quote(VehicleType.parse(vehicleType), distanceKm, peak);
    }

    public FareQuote quote(VehicleType type, BigDecimal distanceKm, boolean peak) {
        if (distanceKm == null || distanceKm.signum() <= 0) {
            throw new IllegalArgumentException("distanceKm must be greater than 0");
        }
        if (distanceKm.compareTo(MAX_DISTANCE_KM) > 0) {
            throw new IllegalArgumentException("distanceKm must not exceed 1000");
        }
        BigDecimal total = type.getBaseFareLkr().add(type.getPerKmLkr().multiply(distanceKm));
        if (peak) {
            total = total.multiply(PEAK_MULTIPLIER);
        }
        total = total.setScale(2, RoundingMode.HALF_UP);
        return new FareQuote(type.getDisplayName(), distanceKm, peak,
                type.getBaseFareLkr(), type.getPerKmLkr(), total, "LKR");
    }
}
