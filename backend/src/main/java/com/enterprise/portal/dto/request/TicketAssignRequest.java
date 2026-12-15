package com.enterprise.portal.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketAssignRequest(
        @NotNull(message = "Assignee ID is required")
        Long assigneeId,

        @Size(max = 500, message = "Comment cannot exceed 500 characters")
        String comment
) {
}
