package com.holidaydessert.dto;

import com.holidaydessert.model.TicketType;

/** 後台新增或修改票務活動的分區，剩餘票數由已售出的張數決定 */
public record TicketZoneForm(Integer typeId, String typeArea, String typeName, Integer typePrice, Integer typeMaxPerPerson, Integer typeRows, Integer typeSeatsPerRow, Integer typeQuantity, String typeColor) {

	public TicketType toEntity() {
		TicketType ticketType = new TicketType();
		ticketType.setTypeId(typeId);
		ticketType.setTypeArea(typeArea);
		ticketType.setTypeName(typeName);
		ticketType.setTypePrice(typePrice);
		ticketType.setTypeMaxPerPerson(typeMaxPerPerson);
		ticketType.setTypeRows(typeRows);
		ticketType.setTypeSeatsPerRow(typeSeatsPerRow);
		ticketType.setTypeQuantity(typeQuantity);
		ticketType.setTypeColor(typeColor);
		return ticketType;
	}

}
