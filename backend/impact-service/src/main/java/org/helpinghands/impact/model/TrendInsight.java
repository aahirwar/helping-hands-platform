package org.helpinghands.impact.model;

public record TrendInsight(String metricKey, double currentValue, double previousValue, double delta, String message) { }
