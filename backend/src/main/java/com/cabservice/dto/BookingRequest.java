package com.cabservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotBlank String vehicleType,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double pickupLat,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double pickupLng,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double dropoffLat,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double dropoffLng,
        Boolean peak) {
}
