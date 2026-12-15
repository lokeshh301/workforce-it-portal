package com.enterprise.portal.mapper;

import com.enterprise.portal.dto.response.AuditLogResponse;
import com.enterprise.portal.entity.TicketAuditLog;
import com.enterprise.portal.entity.User;
import com.enterprise.portal.enums.TicketStatus;
import java.time.Instant;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-15T09:00:53+0530",
    comments = "version: 1.6.2, compiler: Eclipse JDT (IDE) 3.42.0.v20250526-2018, environment: Java 21.0.10 (Eclipse Adoptium)"
)
@Component
public class TicketMapperImpl implements TicketMapper {

    @Override
    public AuditLogResponse toAuditResponse(TicketAuditLog log) {
        if ( log == null ) {
            return null;
        }

        String changedByName = null;
        Long id = null;
        String action = null;
        TicketStatus fromStatus = null;
        TicketStatus toStatus = null;
        String comment = null;
        Instant createdAt = null;

        changedByName = logChangedByFullName( log );
        id = log.getId();
        action = log.getAction();
        fromStatus = log.getFromStatus();
        toStatus = log.getToStatus();
        comment = log.getComment();
        createdAt = log.getCreatedAt();

        AuditLogResponse auditLogResponse = new AuditLogResponse( id, action, fromStatus, toStatus, changedByName, comment, createdAt );

        return auditLogResponse;
    }

    private String logChangedByFullName(TicketAuditLog ticketAuditLog) {
        User changedBy = ticketAuditLog.getChangedBy();
        if ( changedBy == null ) {
            return null;
        }
        return changedBy.getFullName();
    }
}
