package com.enterprise.portal.repository;

import com.enterprise.portal.entity.ItTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ItTicketRepository extends JpaRepository<ItTicket, Long> {

    Optional<ItTicket> findByIdAndTenantId(Long id, Long tenantId);

    @Query("SELECT t FROM ItTicket t JOIN FETCH t.requester r LEFT JOIN FETCH t.assignee a WHERE t.tenantId = :tenantId ORDER BY t.createdAt DESC")
    List<ItTicket> findAllByTenantIdWithUsers(@Param("tenantId") Long tenantId);

    @Query("SELECT t FROM ItTicket t JOIN FETCH t.requester r LEFT JOIN FETCH t.assignee a WHERE t.tenantId = :tenantId AND (r.id = :userId OR a.id = :userId) ORDER BY t.createdAt DESC")
    List<ItTicket> findUserScopedTickets(@Param("tenantId") Long tenantId,
                                         @Param("userId") Long userId);

    @Query("SELECT t FROM ItTicket t JOIN FETCH t.requester r LEFT JOIN FETCH t.assignee a WHERE t.tenantId = :tenantId AND (r.managerId = :managerId OR r.id = :managerId OR a.id = :managerId) ORDER BY t.createdAt DESC")
    List<ItTicket> findManagerScopedTickets(@Param("tenantId") Long tenantId,
                                            @Param("managerId") Long managerId);
}
