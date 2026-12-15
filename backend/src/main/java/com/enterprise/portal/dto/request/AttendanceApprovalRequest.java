package com.enterprise.portal.dto.request;

import com.enterprise.portal.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceApprovalRequest(
        @NotNull(message = "Approval status is required")
        AttendanceStatus status,

        @Size(max = 255, message = "Remarks cannot exceed 255 characters")
        String remarks
) {
}
