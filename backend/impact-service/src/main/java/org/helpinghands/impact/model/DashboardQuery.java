package org.helpinghands.impact.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record DashboardQuery(Period period, String locality, String category, @Min(1) @Max(200) Integer limit) { }
