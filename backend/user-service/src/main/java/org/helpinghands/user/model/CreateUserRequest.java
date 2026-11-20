package org.helpinghands.user.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateUserRequest(
        @NotNull Role role,
        @NotBlank String displayName,
        @NotBlank String phone,
        @Email String email,
        @NotBlank String locality,
        List<String> helpAreas,
        PreferencesRequest preferences,
        AddressRequest address
) { }
