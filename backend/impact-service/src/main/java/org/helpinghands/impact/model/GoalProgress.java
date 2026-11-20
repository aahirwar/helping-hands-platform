package org.helpinghands.impact.model;

public record GoalProgress(ImpactGoal goal, double currentValue, double percentComplete, boolean breached) { }
