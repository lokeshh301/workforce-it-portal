package com.enterprise.portal.repository;

import com.enterprise.portal.entity.Role;
import com.enterprise.portal.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
