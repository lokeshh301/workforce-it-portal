package com.enterprise.portal.dto.request;

import com.enterprise.portal.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketStatusUpdateRequest(
        @NotNull(message = "Target status is required")
        TicketStatus status,

        @Size(max = 500, message = "Comment cannot exceed 500 characters")
        String comment
) {
}
