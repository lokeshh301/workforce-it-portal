package com.enterprise.portal.repository;

import com.enterprise.portal.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByIdAndTenantId(Long id, Long tenantId);
    List<User> findByTenantIdAndManagerId(Long tenantId, Long managerId);
    List<User> findByTenantId(Long tenantId);
}
