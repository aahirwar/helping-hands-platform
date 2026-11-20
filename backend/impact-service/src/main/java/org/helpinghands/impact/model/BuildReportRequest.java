package org.helpinghands.impact.model;

public record BuildReportRequest(
        String title,
        String audience,
        Period period,
        String locality
) { }
