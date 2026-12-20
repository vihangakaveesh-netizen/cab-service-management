package com.cabservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record FareRequest(
        @NotBlank String vehicleType,
        @NotNull @DecimalMin(value = "0.01", message = "distanceKm must be greater than 0") BigDecimal distanceKm,
        Boolean peak) {
}
