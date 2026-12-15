package com.enterprise.portal.mapper;

import com.enterprise.portal.dto.response.AttendanceResponse;
import com.enterprise.portal.entity.AttendanceLog;
import com.enterprise.portal.entity.User;
import com.enterprise.portal.enums.AttendanceStatus;
import java.time.Instant;
import java.time.LocalDate;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-15T09:00:53+0530",
    comments = "version: 1.6.2, compiler: Eclipse JDT (IDE) 3.42.0.v20250526-2018, environment: Java 21.0.10 (Eclipse Adoptium)"
)
@Component
public class AttendanceMapperImpl implements AttendanceMapper {

    @Override
    public AttendanceResponse toResponse(AttendanceLog entity) {
        if ( entity == null ) {
            return null;
        }

        Long userId = null;
        String employeeName = null;
        String employeeCode = null;
        String approvedByName = null;
        Long id = null;
        LocalDate workDate = null;
        Instant checkInTime = null;
        Instant checkOutTime = null;
        Integer workMinutes = null;
        AttendanceStatus status = null;
        String remarks = null;

        userId = entityUserId( entity );
        employeeName = entityUserFullName( entity );
        employeeCode = entityUserEmployeeCode( entity );
        approvedByName = entityApprovedByFullName( entity );
        id = entity.getId();
        workDate = entity.getWorkDate();
        checkInTime = entity.getCheckInTime();
        checkOutTime = entity.getCheckOutTime();
        workMinutes = entity.getWorkMinutes();
        status = entity.getStatus();
        remarks = entity.getRemarks();

        AttendanceResponse attendanceResponse = new AttendanceResponse( id, userId, employeeName, employeeCode, workDate, checkInTime, checkOutTime, workMinutes, status, approvedByName, remarks );

        return attendanceResponse;
    }

    private Long entityUserId(AttendanceLog attendanceLog) {
        User user = attendanceLog.getUser();
        if ( user == null ) {
            return null;
        }
        return user.getId();
    }

    private String entityUserFullName(AttendanceLog attendanceLog) {
        User user = attendanceLog.getUser();
        if ( user == null ) {
            return null;
        }
        return user.getFullName();
    }

    private String entityUserEmployeeCode(AttendanceLog attendanceLog) {
        User user = attendanceLog.getUser();
        if ( user == null ) {
            return null;
        }
        return user.getEmployeeCode();
    }

    private String entityApprovedByFullName(AttendanceLog attendanceLog) {
        User approvedBy = attendanceLog.getApprovedBy();
        if ( approvedBy == null ) {
            return null;
        }
        return approvedBy.getFullName();
    }
}
