package com.holidaydessert.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.holidaydessert.model.Ticket;

/** 後台新增或修改票務活動，票數由場地決定 */
public record TicketForm(
		Integer ticketId,
		String ticketName,
		String ticketVenue,
		@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime ticketStart,
		@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime ticketSaleStart,
		@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime ticketSaleEnd,
		Integer ticketStatus) {

	public Ticket toEntity() {
		Ticket ticket = new Ticket();
		ticket.setTicketId(ticketId);
		ticket.setTicketName(ticketName);
		ticket.setTicketVenue(ticketVenue);
		ticket.setTicketStart(ticketStart);
		ticket.setTicketSaleStart(ticketSaleStart);
		ticket.setTicketSaleEnd(ticketSaleEnd);
		ticket.setTicketStatus(ticketStatus);
		return ticket;
	}

}
