package com.enterprise.portal.service.impl;

import com.enterprise.portal.dto.request.TicketAssignRequest;
import com.enterprise.portal.dto.request.TicketCreateRequest;
import com.enterprise.portal.dto.request.TicketStatusUpdateRequest;
import com.enterprise.portal.dto.response.TicketResponse;
import com.enterprise.portal.entity.ItTicket;
import com.enterprise.portal.entity.TicketAuditLog;
import com.enterprise.portal.entity.User;
import com.enterprise.portal.enums.TicketPriority;
import com.enterprise.portal.enums.TicketStatus;
import com.enterprise.portal.exception.BusinessRuleException;
import com.enterprise.portal.exception.InvalidStateTransitionException;
import com.enterprise.portal.exception.ResourceNotFoundException;
import com.enterprise.portal.mapper.TicketMapper;
import com.enterprise.portal.repository.ItTicketRepository;
import com.enterprise.portal.repository.TicketAuditLogRepository;
import com.enterprise.portal.repository.UserRepository;
import com.enterprise.portal.security.CustomUserDetails;
import com.enterprise.portal.security.SecurityUtils;
import com.enterprise.portal.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final ItTicketRepository ticketRepository;
    private final TicketAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final TicketMapper ticketMapper;

    @Value("${app.sla.hours.CRITICAL:4}")
    private long criticalSlaHours = 4;

    @Value("${app.sla.hours.HIGH:8}")
    private long highSlaHours = 8;

    @Value("${app.sla.hours.MEDIUM:24}")
    private long mediumSlaHours = 24;

    @Value("${app.sla.hours.LOW:72}")
    private long lowSlaHours = 72;

    @Override
    @Transactional
    public TicketResponse createTicket(TicketCreateRequest request) {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        User requester = userRepository.findByIdAndTenantId(currentUser.getUserId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Requester not found in tenant"));

        Instant now = Instant.now();
        Instant slaDeadline = calculateSlaDeadline(now, request.priority());

        ItTicket ticket = ItTicket.builder()
                .ticketNumber("TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .requester(requester)
                .title(request.title())
                .description(request.description())
                .category(request.category())
                .priority(request.priority())
                .status(TicketStatus.OPEN)
                .slaDeadline(slaDeadline)
                .build();
        ticket.setTenantId(tenantId);

        ItTicket savedTicket = ticketRepository.save(ticket);

        TicketAuditLog creationAudit = recordAudit(
                tenantId,
                savedTicket,
                requester,
                "CREATED",
                null,
                TicketStatus.OPEN,
                "Ticket created with SLA deadline " + slaDeadline
        );

        return ticketMapper.toResponse(savedTicket, List.of(creationAudit));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> listTickets() {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        List<ItTicket> tickets;
        if (currentUser.hasRole("ROLE_ADMIN")) {
            tickets = ticketRepository.findAllByTenantIdWithUsers(tenantId);
        } else if (currentUser.hasRole("ROLE_MANAGER")) {
            tickets = ticketRepository.findManagerScopedTickets(tenantId, currentUser.getUserId());
        } else {
            tickets = ticketRepository.findUserScopedTickets(tenantId, currentUser.getUserId());
        }

        return tickets.stream()
                .map(t -> ticketMapper.toResponse(t, List.of()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long ticketId) {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        ItTicket ticket = ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));

        enforceTicketReadAccess(currentUser, ticket);

        List<TicketAuditLog> logs = auditLogRepository
                .findByTenantIdAndTicketIdOrderByCreatedAtAsc(tenantId, ticketId);

        return ticketMapper.toResponse(ticket, logs);
    }

    @Override
    @Transactional
    public TicketResponse assignTicket(Long ticketId, TicketAssignRequest request) {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        ItTicket ticket = ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessRuleException("Cannot assign a CLOSED ticket");
        }

        User assignee = userRepository.findByIdAndTenantId(request.assigneeId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignee not found in current tenant"));

        User actor = userRepository.findByIdAndTenantId(currentUser.getUserId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        TicketStatus previousStatus = ticket.getStatus();
        ticket.setAssignee(assignee);

        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
        }

        ItTicket updated = ticketRepository.save(ticket);

        String auditComment = request.comment() != null
                ? request.comment()
                : "Assigned to " + assignee.getFullName();

        recordAudit(
                tenantId,
                updated,
                actor,
                "ASSIGNED",
                previousStatus,
                updated.getStatus(),
                auditComment
        );

        List<TicketAuditLog> logs = auditLogRepository
                .findByTenantIdAndTicketIdOrderByCreatedAtAsc(tenantId, ticketId);

        return ticketMapper.toResponse(updated, logs);
    }

    @Override
    @Transactional
    public TicketResponse updateTicketStatus(Long ticketId, TicketStatusUpdateRequest request) {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        ItTicket ticket = ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));

        enforceTicketTransitionAccess(currentUser, ticket, request.status());

        TicketStatus currentStatus = ticket.getStatus();
        TicketStatus targetStatus = request.status();

        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    String.format("Invalid ticket transition from %s to %s", currentStatus, targetStatus)
            );
        }

        User actor = userRepository.findByIdAndTenantId(currentUser.getUserId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        Instant now = Instant.now();
        ticket.setStatus(targetStatus);

        if (targetStatus == TicketStatus.RESOLVED) {
            ticket.setResolvedAt(now);
        } else if (targetStatus == TicketStatus.CLOSED) {
            if (ticket.getResolvedAt() == null) {
                ticket.setResolvedAt(now);
            }
            ticket.setClosedAt(now);
        } else if (targetStatus == TicketStatus.IN_PROGRESS) {
            ticket.setResolvedAt(null);
            ticket.setClosedAt(null);
        }

        ItTicket saved = ticketRepository.save(ticket);

        recordAudit(
                tenantId,
                saved,
                actor,
                "STATUS_CHANGED",
                currentStatus,
                targetStatus,
                request.comment() != null ? request.comment() : "Status updated to " + targetStatus
        );

        List<TicketAuditLog> logs = auditLogRepository
                .findByTenantIdAndTicketIdOrderByCreatedAtAsc(tenantId, ticketId);

        return ticketMapper.toResponse(saved, logs);
    }

    public Instant calculateSlaDeadline(Instant createdAt, TicketPriority priority) {
        long hours = switch (priority) {
            case CRITICAL -> criticalSlaHours;
            case HIGH -> highSlaHours;
            case MEDIUM -> mediumSlaHours;
            case LOW -> lowSlaHours;
        };
        return createdAt.plus(hours, ChronoUnit.HOURS);
    }

    private void enforceTicketReadAccess(CustomUserDetails user, ItTicket ticket) {
        if (user.hasRole("ROLE_ADMIN")) {
            return;
        }
        Long uid = user.getUserId();
        boolean isRequester = ticket.getRequester().getId().equals(uid);
        boolean isAssignee = ticket.getAssignee() != null && ticket.getAssignee().getId().equals(uid);
        boolean isManagerOfRequester = user.hasRole("ROLE_MANAGER")
                && uid.equals(ticket.getRequester().getManagerId());

        if (!isRequester && !isAssignee && !isManagerOfRequester) {
            throw new AccessDeniedException("You do not have permission to view this ticket");
        }
    }

    private void enforceTicketTransitionAccess(CustomUserDetails user, ItTicket ticket, TicketStatus targetStatus) {
        if (user.hasRole("ROLE_ADMIN") || user.hasRole("ROLE_MANAGER")) {
            return;
        }
        boolean isRequester = ticket.getRequester().getId().equals(user.getUserId());
        boolean isAssignee = ticket.getAssignee() != null && ticket.getAssignee().getId().equals(user.getUserId());

        if (isAssignee) {
            return;
        }
        if (isRequester && (targetStatus == TicketStatus.CLOSED || targetStatus == TicketStatus.IN_PROGRESS)) {
            return;
        }
        throw new AccessDeniedException("Insufficient permissions to perform transition to " + targetStatus);
    }

    private TicketAuditLog recordAudit(
            Long tenantId,
            ItTicket ticket,
            User actor,
            String action,
            TicketStatus fromStatus,
            TicketStatus toStatus,
            String comment) {
        TicketAuditLog audit = TicketAuditLog.builder()
                .tenantId(tenantId)
                .ticket(ticket)
                .changedBy(actor)
                .action(action)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .comment(comment)
                .build();
        return auditLogRepository.save(audit);
    }
}
