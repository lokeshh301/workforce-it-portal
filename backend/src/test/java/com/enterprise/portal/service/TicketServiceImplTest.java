package com.enterprise.portal.service;

import com.enterprise.portal.dto.request.TicketCreateRequest;
import com.enterprise.portal.dto.request.TicketStatusUpdateRequest;
import com.enterprise.portal.dto.response.TicketResponse;
import com.enterprise.portal.entity.ItTicket;
import com.enterprise.portal.entity.Role;
import com.enterprise.portal.entity.TicketAuditLog;
import com.enterprise.portal.entity.User;
import com.enterprise.portal.enums.RoleName;
import com.enterprise.portal.enums.TicketCategory;
import com.enterprise.portal.enums.TicketPriority;
import com.enterprise.portal.enums.TicketStatus;
import com.enterprise.portal.exception.InvalidStateTransitionException;
import com.enterprise.portal.mapper.TicketMapper;
import com.enterprise.portal.repository.ItTicketRepository;
import com.enterprise.portal.repository.TicketAuditLogRepository;
import com.enterprise.portal.repository.UserRepository;
import com.enterprise.portal.security.CustomUserDetails;
import com.enterprise.portal.security.TenantContext;
import com.enterprise.portal.service.impl.TicketServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock
    private ItTicketRepository ticketRepository;

    @Mock
    private TicketAuditLogRepository auditLogRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private TicketMapper ticketMapper = Mappers.getMapper(TicketMapper.class);

    @InjectMocks
    private TicketServiceImpl ticketService;

    private static final Long TENANT_ID = 100L;
    private User managerUser;
    private User employeeUser;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(ticketService, "criticalSlaHours", 4L);
        ReflectionTestUtils.setField(ticketService, "highSlaHours", 8L);
        ReflectionTestUtils.setField(ticketService, "mediumSlaHours", 24L);
        ReflectionTestUtils.setField(ticketService, "lowSlaHours", 72L);

        managerUser = User.builder()
                .id(10L)
                .tenantId(TENANT_ID)
                .employeeCode("EMP-10")
                .fullName("Marcus Vance")
                .email("manager@acme.com")
                .passwordHash("hashed")
                .department("IT")
                .active(true)
                .roles(Set.of(Role.builder().id(1L).name(RoleName.ROLE_MANAGER).build()))
                .build();

        employeeUser = User.builder()
                .id(20L)
                .tenantId(TENANT_ID)
                .managerId(10L)
                .employeeCode("EMP-20")
                .fullName("Elena Rostova")
                .email("employee@acme.com")
                .passwordHash("hashed")
                .department("Engineering")
                .active(true)
                .roles(Set.of(Role.builder().id(2L).name(RoleName.ROLE_EMPLOYEE).build()))
                .build();

        authenticateAs(managerUser);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    private void authenticateAs(User user) {
        TenantContext.setTenantId(user.getTenantId());
        CustomUserDetails details = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("Should calculate 4-hour SLA deadline for CRITICAL priority and persist initial audit log")
    void createTicket_CriticalPriority_CalculatesFourHourSla() {
        TicketCreateRequest request = new TicketCreateRequest(
                "Production VPN Gateway Down",
                "All engineering staff in EU region unable to connect to corp VPN.",
                TicketCategory.NETWORK,
                TicketPriority.CRITICAL
        );

        when(userRepository.findByIdAndTenantId(managerUser.getId(), TENANT_ID))
                .thenReturn(Optional.of(managerUser));
        when(ticketRepository.save(any(ItTicket.class))).thenAnswer(invocation -> {
            ItTicket t = invocation.getArgument(0);
            t.setId(501L);
            t.setCreatedAt(Instant.now());
            return t;
        });
        when(auditLogRepository.save(any(TicketAuditLog.class))).thenAnswer(invocation -> {
            TicketAuditLog log = invocation.getArgument(0);
            log.setId(1L);
            log.setCreatedAt(Instant.now());
            return log;
        });

        Instant before = Instant.now();
        TicketResponse response = ticketService.createTicket(request);
        Instant after = Instant.now();

        assertThat(response.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(response.priority()).isEqualTo(TicketPriority.CRITICAL);
        assertThat(response.slaDeadline())
                .isAfterOrEqualTo(before.plus(Duration.ofHours(4)))
                .isBeforeOrEqualTo(after.plus(Duration.ofHours(4)));
        assertThat(response.auditHistory()).hasSize(1);
        assertThat(response.auditHistory().get(0).action()).isEqualTo("CREATED");
    }

    @Test
    @DisplayName("Should transition ticket from IN_PROGRESS to RESOLVED, stamp resolvedAt, and record audit entry")
    void updateTicketStatus_ValidTransition_UpdatesStateAndAuditLog() {
        ItTicket existingTicket = ItTicket.builder()
                .id(77L)
                .ticketNumber("TKT-ABC12345")
                .requester(employeeUser)
                .assignee(managerUser)
                .title("Laptop Docker Daemon Crash")
                .description("Docker desktop fails to boot after OS patch")
                .category(TicketCategory.SOFTWARE)
                .priority(TicketPriority.HIGH)
                .status(TicketStatus.IN_PROGRESS)
                .slaDeadline(Instant.now().plus(Duration.ofHours(6)))
                .build();
        existingTicket.setTenantId(TENANT_ID);

        when(ticketRepository.findByIdAndTenantId(77L, TENANT_ID)).thenReturn(Optional.of(existingTicket));
        when(userRepository.findByIdAndTenantId(managerUser.getId(), TENANT_ID)).thenReturn(Optional.of(managerUser));
        when(ticketRepository.save(any(ItTicket.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any(TicketAuditLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.findByTenantIdAndTicketIdOrderByCreatedAtAsc(TENANT_ID, 77L))
                .thenReturn(List.of());

        TicketStatusUpdateRequest updateRequest =
                new TicketStatusUpdateRequest(TicketStatus.RESOLVED, "Reinstalled hypervisor kernel module");

        TicketResponse response = ticketService.updateTicketStatus(77L, updateRequest);

        assertThat(response.status()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(response.resolvedAt()).isNotNull();

        ArgumentCaptor<TicketAuditLog> auditCaptor = ArgumentCaptor.forClass(TicketAuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        TicketAuditLog captured = auditCaptor.getValue();
        assertThat(captured.getFromStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(captured.getToStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(captured.getComment()).isEqualTo("Reinstalled hypervisor kernel module");
    }

    @Test
    @DisplayName("Should reject illegal transition directly from OPEN to RESOLVED")
    void updateTicketStatus_IllegalTransition_ThrowsInvalidStateTransitionException() {
        ItTicket openTicket = ItTicket.builder()
                .id(88L)
                .ticketNumber("TKT-99999999")
                .requester(employeeUser)
                .title("Monitor Flickering")
                .description("External 4K display drops signal intermittently")
                .category(TicketCategory.HARDWARE)
                .priority(TicketPriority.LOW)
                .status(TicketStatus.OPEN)
                .slaDeadline(Instant.now().plus(Duration.ofHours(72)))
                .build();
        openTicket.setTenantId(TENANT_ID);

        when(ticketRepository.findByIdAndTenantId(88L, TENANT_ID)).thenReturn(Optional.of(openTicket));

        TicketStatusUpdateRequest invalidRequest =
                new TicketStatusUpdateRequest(TicketStatus.RESOLVED, "Skipping IN_PROGRESS");

        assertThatThrownBy(() -> ticketService.updateTicketStatus(88L, invalidRequest))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("Invalid ticket transition from OPEN to RESOLVED");

        verify(ticketRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }
}
