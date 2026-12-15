package com.enterprise.portal.dto.request;

import com.enterprise.portal.enums.TicketCategory;
import com.enterprise.portal.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketCreateRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 160, message = "Title must be between 5 and 160 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 4000, message = "Description must be between 10 and 4000 characters")
        String description,

        @NotNull(message = "Category is required")
        TicketCategory category,

        @NotNull(message = "Priority is required")
        TicketPriority priority
) {
}
