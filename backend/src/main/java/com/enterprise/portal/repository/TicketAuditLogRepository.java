package com.enterprise.portal.repository;

import com.enterprise.portal.entity.TicketAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TicketAuditLogRepository extends JpaRepository<TicketAuditLog, Long> {

    @Query("SELECT l FROM TicketAuditLog l JOIN FETCH l.changedBy u WHERE l.tenantId = :tenantId AND l.ticket.id = :ticketId ORDER BY l.createdAt ASC")
    List<TicketAuditLog> findByTenantIdAndTicketIdOrderByCreatedAtAsc(@Param("tenantId") Long tenantId,
                                                                      @Param("ticketId") Long ticketId);
}
