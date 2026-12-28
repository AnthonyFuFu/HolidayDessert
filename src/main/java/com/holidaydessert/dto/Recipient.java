package com.holidaydessert.dto;

import com.holidaydessert.model.ReceiptInformation;

/** 回傳給前台的常用收貨資訊。不直接回傳 Entity，因為 Entity 會連到會員資料（含密碼） */
public record Recipient(Integer id, String name, String phone, int delivery, String address) {

	public static final int STORE_PICKUP = 0;
	public static final int HOME_DELIVERY = 1;

	public static Recipient from(ReceiptInformation entity) {
		boolean homeDelivery = entity.getRcpAddress() != null;
		return new Recipient(entity.getRcpId(), entity.getRcpName(), entity.getRcpPhone(),
				homeDelivery ? HOME_DELIVERY : STORE_PICKUP, homeDelivery ? entity.getRcpAddress() : entity.getRcpCvs());
	}

}
