package com.enterprise.portal.mapper;

import com.enterprise.portal.dto.response.AuditLogResponse;
import com.enterprise.portal.dto.response.TicketResponse;
import com.enterprise.portal.entity.ItTicket;
import com.enterprise.portal.entity.TicketAuditLog;
import com.enterprise.portal.enums.TicketStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring")
public interface TicketMapper {

    @Mapping(source = "changedBy.fullName", target = "changedByName")
    AuditLogResponse toAuditResponse(TicketAuditLog log);

    default TicketResponse toResponse(ItTicket ticket, List<TicketAuditLog> logs) {
        Instant effectiveEnd = ticket.getResolvedAt() != null ? ticket.getResolvedAt() : Instant.now();
        boolean breached = ticket.getStatus() != TicketStatus.CLOSED
                && effectiveEnd.isAfter(ticket.getSlaDeadline());

        List<AuditLogResponse> auditResponses = logs == null
                ? List.of()
                : logs.stream().map(this::toAuditResponse).toList();

        return new TicketResponse(
                ticket.getId(),
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getRequester().getId(),
                ticket.getRequester().getFullName(),
                ticket.getAssignee() != null ? ticket.getAssignee().getId() : null,
                ticket.getAssignee() != null ? ticket.getAssignee().getFullName() : null,
                ticket.getSlaDeadline(),
                breached,
                ticket.getResolvedAt(),
                ticket.getClosedAt(),
                ticket.getCreatedAt(),
                auditResponses
        );
    }
}
