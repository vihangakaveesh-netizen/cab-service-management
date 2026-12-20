package com.cabservice.dto;

import com.cabservice.domain.Role;

public record AuthResponse(String token, String email, String fullName, Role role) {
}
