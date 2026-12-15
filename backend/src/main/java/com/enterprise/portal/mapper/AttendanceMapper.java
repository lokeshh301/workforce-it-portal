package com.enterprise.portal.mapper;

import com.enterprise.portal.dto.response.AttendanceResponse;
import com.enterprise.portal.entity.AttendanceLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AttendanceMapper {

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.fullName", target = "employeeName")
    @Mapping(source = "user.employeeCode", target = "employeeCode")
    @Mapping(source = "approvedBy.fullName", target = "approvedByName")
    AttendanceResponse toResponse(AttendanceLog entity);
}
