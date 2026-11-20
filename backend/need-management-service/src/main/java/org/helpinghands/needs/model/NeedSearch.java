package org.helpinghands.needs.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record NeedSearch(
        NeedStatus status,
        NeedCategory category,
        Urgency urgency,
        String locality,
        @Min(1) @Max(200) Integer limit
) { }
