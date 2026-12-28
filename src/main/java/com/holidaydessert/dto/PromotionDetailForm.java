package com.holidaydessert.dto;

import com.holidaydessert.model.PromotionDetail;

/** 後台新增或修改單品優惠 */
public record PromotionDetailForm(String pmdId, String pdId, String pmId, String pmdStart, String pmdEnd, String pmdPdDiscountPrice) {

	public PromotionDetail toEntity() {
		return PromotionDetail.builder()
				.pmdId(pmdId)
				.pdId(pdId)
				.pmId(pmId)
				.pmdStart(pmdStart)
				.pmdEnd(pmdEnd)
				.pmdPdDiscountPrice(pmdPdDiscountPrice)
				.build();
	}

}
