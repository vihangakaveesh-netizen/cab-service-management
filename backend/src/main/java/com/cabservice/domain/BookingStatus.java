package com.cabservice.domain;

import java.util.EnumSet;
import java.util.Set;

/** Booking lifecycle: REQUESTED -> ASSIGNED -> IN_PROGRESS -> COMPLETED, or CANCELLED before completion. */
public enum BookingStatus {
    REQUESTED,
    ASSIGNED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public Set<BookingStatus> allowedNext() {
        return switch (this) {
            case REQUESTED -> EnumSet.of(ASSIGNED, CANCELLED);
            case ASSIGNED -> EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> EnumSet.of(COMPLETED, CANCELLED);
            case COMPLETED, CANCELLED -> EnumSet.noneOf(BookingStatus.class);
        };
    }

    public boolean canTransitionTo(BookingStatus target) {
        return allowedNext().contains(target);
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
