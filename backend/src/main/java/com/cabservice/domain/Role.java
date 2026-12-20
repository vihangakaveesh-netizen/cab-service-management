package com.cabservice.domain;

public enum Role {
    CUSTOMER,
    DISPATCHER,
    ADMIN;

    public boolean isStaff() {
        return this == DISPATCHER || this == ADMIN;
    }
}
