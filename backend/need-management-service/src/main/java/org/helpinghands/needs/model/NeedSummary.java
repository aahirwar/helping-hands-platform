package org.helpinghands.needs.model;

import java.util.List;

public record NeedSummary(
        NeedRequest need,
        List<NeedAuditLog> auditLogs,
        List<NeedDomainEvent> events
) { }
