package com.enterprise.portal.dto.response;

import com.enterprise.portal.enums.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;

public record AttendanceResponse(
        Long id,
        Long userId,
        String employeeName,
        String employeeCode,
        LocalDate workDate,
        Instant checkInTime,
        Instant checkOutTime,
        Integer workMinutes,
        AttendanceStatus status,
        String approvedByName,
        String remarks
) {
}
