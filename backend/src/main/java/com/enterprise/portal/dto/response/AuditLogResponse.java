package com.enterprise.portal.dto.response;

import com.enterprise.portal.enums.TicketStatus;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String action,
        TicketStatus fromStatus,
        TicketStatus toStatus,
        String changedByName,
        String comment,
        Instant createdAt
) {
}
