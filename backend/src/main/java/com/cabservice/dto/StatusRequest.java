package com.cabservice.dto;

import com.cabservice.domain.BookingStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull BookingStatus status) {
}
