package com.enterprise.portal.service.impl;

import com.enterprise.portal.dto.request.AttendanceApprovalRequest;
import com.enterprise.portal.dto.response.AttendanceResponse;
import com.enterprise.portal.entity.AttendanceLog;
import com.enterprise.portal.entity.User;
import com.enterprise.portal.enums.AttendanceStatus;
import com.enterprise.portal.exception.BusinessRuleException;
import com.enterprise.portal.exception.ResourceNotFoundException;
import com.enterprise.portal.mapper.AttendanceMapper;
import com.enterprise.portal.repository.AttendanceLogRepository;
import com.enterprise.portal.repository.UserRepository;
import com.enterprise.portal.security.CustomUserDetails;
import com.enterprise.portal.security.SecurityUtils;
import com.enterprise.portal.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceLogRepository attendanceLogRepository;
    private final UserRepository userRepository;
    private final AttendanceMapper attendanceMapper;

    @Override
    @Transactional
    public AttendanceResponse checkIn() {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        attendanceLogRepository.findByTenantIdAndUserIdAndWorkDate(tenantId, currentUser.getUserId(), today)
                .ifPresent(existing -> {
                    throw new BusinessRuleException("Duplicate check-in prevented: already checked in for " + today);
                });

        User user = userRepository.findByIdAndTenantId(currentUser.getUserId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found in tenant"));

        AttendanceLog log = AttendanceLog.builder()
                .user(user)
                .workDate(today)
                .checkInTime(Instant.now())
                .status(AttendanceStatus.PRESENT)
                .build();
        log.setTenantId(tenantId);

        return attendanceMapper.toResponse(attendanceLogRepository.save(log));
    }

    @Override
    @Transactional
    public AttendanceResponse checkOut() {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        AttendanceLog log = attendanceLogRepository
                .findByTenantIdAndUserIdAndWorkDate(tenantId, currentUser.getUserId(), today)
                .orElseThrow(() -> new BusinessRuleException("Cannot check out before checking in for " + today));

        if (log.getCheckOutTime() != null) {
            throw new BusinessRuleException("Already checked out for " + today);
        }

        Instant now = Instant.now();
        int minutes = (int) Duration.between(log.getCheckInTime(), now).toMinutes();

        log.setCheckOutTime(now);
        log.setWorkMinutes(Math.max(minutes, 0));
        if (minutes < 240) {
            log.setStatus(AttendanceStatus.HALF_DAY);
        }

        return attendanceMapper.toResponse(attendanceLogRepository.save(log));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getMyAttendance() {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        return attendanceLogRepository
                .findByTenantIdAndUserIdOrderByWorkDateDesc(currentUser.getTenantId(), currentUser.getUserId())
                .stream()
                .map(attendanceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getTeamAttendance() {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        List<AttendanceLog> logs = currentUser.hasRole("ROLE_ADMIN")
                ? attendanceLogRepository.findAllByTenantId(tenantId)
                : attendanceLogRepository.findTeamAttendanceByManager(tenantId, currentUser.getUserId());

        return logs.stream().map(attendanceMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public AttendanceResponse approveAttendance(Long attendanceId, AttendanceApprovalRequest request) {
        CustomUserDetails currentUser = SecurityUtils.getCurrentUser();
        Long tenantId = currentUser.getTenantId();

        AttendanceLog log = attendanceLogRepository.findByIdAndTenantId(attendanceId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance log not found"));

        boolean isAdmin = currentUser.hasRole("ROLE_ADMIN");
        boolean isDirectManager = currentUser.getUserId().equals(log.getUser().getManagerId());

        if (!isAdmin && !isDirectManager) {
            throw new AccessDeniedException("Managers may only approve attendance for their direct reports");
        }

        User approver = userRepository.findByIdAndTenantId(currentUser.getUserId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Approver not found"));

        log.setStatus(request.status());
        log.setApprovedBy(approver);
        log.setRemarks(request.remarks());

        return attendanceMapper.toResponse(attendanceLogRepository.save(log));
    }
}
