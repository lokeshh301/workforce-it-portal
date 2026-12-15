package com.enterprise.portal.config;

import com.enterprise.portal.entity.Role;
import com.enterprise.portal.entity.Tenant;
import com.enterprise.portal.entity.User;
import com.enterprise.portal.enums.RoleName;
import com.enterprise.portal.repository.RoleRepository;
import com.enterprise.portal.repository.TenantRepository;
import com.enterprise.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final TenantRepository tenantRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (tenantRepository.count() > 0) {
            return;
        }

        log.info("Seeding default multi-tenant demo organizations and users...");

        Tenant acme = tenantRepository.save(Tenant.builder()
                .tenantCode("ACME-CORP")
                .name("Acme Global Technologies")
                .active(true)
                .build());

        Tenant globex = tenantRepository.save(Tenant.builder()
                .tenantCode("GLOBEX-INC")
                .name("Globex Enterprise Systems")
                .active(true)
                .build());

        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        Role managerRole = roleRepository.findByName(RoleName.ROLE_MANAGER).orElseThrow();
        Role employeeRole = roleRepository.findByName(RoleName.ROLE_EMPLOYEE).orElseThrow();

        String encodedPwd = passwordEncoder.encode("Password@123");

        User admin = userRepository.save(User.builder()
                .tenantId(acme.getId())
                .employeeCode("ACM-001")
                .fullName("Sarah Connor")
                .email("admin@acme.com")
                .passwordHash(encodedPwd)
                .department("IT Operations")
                .active(true)
                .roles(Set.of(adminRole))
                .build());

        User manager = userRepository.save(User.builder()
                .tenantId(acme.getId())
                .managerId(admin.getId())
                .employeeCode("ACM-002")
                .fullName("Marcus Vance")
                .email("manager@acme.com")
                .passwordHash(encodedPwd)
                .department("Platform Engineering")
                .active(true)
                .roles(Set.of(managerRole))
                .build());

        userRepository.save(User.builder()
                .tenantId(acme.getId())
                .managerId(manager.getId())
                .employeeCode("ACM-003")
                .fullName("Elena Rostova")
                .email("employee@acme.com")
                .passwordHash(encodedPwd)
                .department("Platform Engineering")
                .active(true)
                .roles(Set.of(employeeRole))
                .build());

        userRepository.save(User.builder()
                .tenantId(globex.getId())
                .employeeCode("GLX-001")
                .fullName("Hank Scorpio")
                .email("admin@globex.com")
                .passwordHash(encodedPwd)
                .department("Executive")
                .active(true)
                .roles(Set.of(adminRole))
                .build());

        log.info("Demo seed complete. Login with admin@acme.com / manager@acme.com / employee@acme.com (Password@123)");
    }
}
