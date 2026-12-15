package com.enterprise.portal.controller;

import com.enterprise.portal.dto.request.AttendanceApprovalRequest;
import com.enterprise.portal.dto.response.AttendanceResponse;
import com.enterprise.portal.service.AttendanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
@Tag(name = "Workforce Attendance", description = "Check-in, check-out, and manager attendance approvals")
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Record daily check-in")
    public ResponseEntity<AttendanceResponse> checkIn() {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceService.checkIn());
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Record daily check-out and compute worked minutes")
    public ResponseEntity<AttendanceResponse> checkOut() {
        return ResponseEntity.ok(attendanceService.checkOut());
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Fetch authenticated user's attendance history")
    public ResponseEntity<List<AttendanceResponse>> getMyAttendance() {
        return ResponseEntity.ok(attendanceService.getMyAttendance());
    }

    @GetMapping("/team")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Fetch team attendance logs (direct reports for Manager, all for Admin)")
    public ResponseEntity<List<AttendanceResponse>> getTeamAttendance() {
        return ResponseEntity.ok(attendanceService.getTeamAttendance());
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Approve or flag a team member's attendance record")
    public ResponseEntity<AttendanceResponse> approveAttendance(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceApprovalRequest request) {
        return ResponseEntity.ok(attendanceService.approveAttendance(id, request));
    }
}
