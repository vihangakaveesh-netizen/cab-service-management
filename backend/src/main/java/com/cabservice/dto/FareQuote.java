package com.cabservice.dto;

import java.math.BigDecimal;

public record FareQuote(
        String vehicleType,
        BigDecimal distanceKm,
        boolean peakHours,
        BigDecimal baseFareLkr,
        BigDecimal perKmRateLkr,
        BigDecimal totalFareLkr,
        String currency) {
}
