package com.cabservice.domain;

import java.math.BigDecimal;
import java.util.Locale;

/** Supported vehicle types with LKR fare rates (base fare + per-km rate). */
public enum VehicleType {
    CAR("Car", 250, 115),
    BIKE("Bike", 100, 60),
    TUKTUK("TukTuk", 150, 80),
    VAN("Van", 400, 150);

    private final String displayName;
    private final BigDecimal baseFareLkr;
    private final BigDecimal perKmLkr;

    VehicleType(String displayName, long baseFareLkr, long perKmLkr) {
        this.displayName = displayName;
        this.baseFareLkr = BigDecimal.valueOf(baseFareLkr);
        this.perKmLkr = BigDecimal.valueOf(perKmLkr);
    }

    public String getDisplayName() {
        return displayName;
    }

    public BigDecimal getBaseFareLkr() {
        return baseFareLkr;
    }

    public BigDecimal getPerKmLkr() {
        return perKmLkr;
    }

    /** Case-insensitive parse that ignores spaces and hyphens ("tuk tuk", "Tuk-Tuk"). */
    public static VehicleType parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("vehicleType is required");
        }
        String normalized = value.trim().replaceAll("[\\s\\-_]", "").toLowerCase(Locale.ROOT);
        for (VehicleType type : values()) {
            if (type.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException(
                "Unsupported vehicleType. Supported: Car, Bike, TukTuk, Van");
    }
}
