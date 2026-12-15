package com.enterprise.portal.dto.response;

import com.enterprise.portal.enums.TicketCategory;
import com.enterprise.portal.enums.TicketPriority;
import com.enterprise.portal.enums.TicketStatus;

import java.time.Instant;
import java.util.List;

public record TicketResponse(
        Long id,
        String ticketNumber,
        String title,
        String description,
        TicketCategory category,
        TicketPriority priority,
        TicketStatus status,
        Long requesterId,
        String requesterName,
        Long assigneeId,
        String assigneeName,
        Instant slaDeadline,
        boolean slaBreached,
        Instant resolvedAt,
        Instant closedAt,
        Instant createdAt,
        List<AuditLogResponse> auditHistory
) {
}
