package org.helpinghands.user.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record UpdateProfileRequest(
        @NotBlank String displayName,
        @Email String email,
        @NotBlank String locality,
        List<String> helpAreas
) { }
