package org.helpinghands.notification.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ProcessQueueRequest(@Min(1) @Max(100) Integer limit) { }
