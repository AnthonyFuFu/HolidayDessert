package com.holidaydessert.dto;

import com.holidaydessert.model.Promotion;

/** 後台新增或修改優惠活動 */
public record PromotionForm(String pmId, String pmName, String pmDescription, String pmDiscount, String pmRegularly, String pmStatus, String pmStart, String pmEnd) {

	public Promotion toEntity() {
		return Promotion.builder()
				.pmId(pmId)
				.pmName(pmName)
				.pmDescription(pmDescription)
				.pmDiscount(pmDiscount)
				.pmRegularly(pmRegularly)
				.pmStatus(pmStatus)
				.pmStart(pmStart)
				.pmEnd(pmEnd)
				.build();
	}

}
