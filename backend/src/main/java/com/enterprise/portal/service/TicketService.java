package com.enterprise.portal.service;

import com.enterprise.portal.dto.request.TicketAssignRequest;
import com.enterprise.portal.dto.request.TicketCreateRequest;
import com.enterprise.portal.dto.request.TicketStatusUpdateRequest;
import com.enterprise.portal.dto.response.TicketResponse;

import java.util.List;

public interface TicketService {
    TicketResponse createTicket(TicketCreateRequest request);
    List<TicketResponse> listTickets();
    TicketResponse getTicketById(Long ticketId);
    TicketResponse assignTicket(Long ticketId, TicketAssignRequest request);
    TicketResponse updateTicketStatus(Long ticketId, TicketStatusUpdateRequest request);
}
