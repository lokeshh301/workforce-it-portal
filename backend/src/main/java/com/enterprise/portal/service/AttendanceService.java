package com.enterprise.portal.service;

import com.enterprise.portal.dto.request.AttendanceApprovalRequest;
import com.enterprise.portal.dto.response.AttendanceResponse;

import java.util.List;

public interface AttendanceService {
    AttendanceResponse checkIn();
    AttendanceResponse checkOut();
    List<AttendanceResponse> getMyAttendance();
    List<AttendanceResponse> getTeamAttendance();
    AttendanceResponse approveAttendance(Long attendanceId, AttendanceApprovalRequest request);
}
