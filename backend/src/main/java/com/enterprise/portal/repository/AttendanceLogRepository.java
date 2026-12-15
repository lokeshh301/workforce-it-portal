package com.enterprise.portal.repository;

import com.enterprise.portal.entity.AttendanceLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {

    Optional<AttendanceLog> findByTenantIdAndUserIdAndWorkDate(Long tenantId, Long userId, LocalDate workDate);

    Optional<AttendanceLog> findByIdAndTenantId(Long id, Long tenantId);

    List<AttendanceLog> findByTenantIdAndUserIdOrderByWorkDateDesc(Long tenantId, Long userId);

    @Query("SELECT a FROM AttendanceLog a JOIN FETCH a.user u WHERE a.tenantId = :tenantId AND u.managerId = :managerId ORDER BY a.workDate DESC")
    List<AttendanceLog> findTeamAttendanceByManager(@Param("tenantId") Long tenantId,
                                                    @Param("managerId") Long managerId);

    @Query("SELECT a FROM AttendanceLog a JOIN FETCH a.user u WHERE a.tenantId = :tenantId ORDER BY a.workDate DESC")
    List<AttendanceLog> findAllByTenantId(@Param("tenantId") Long tenantId);
}
