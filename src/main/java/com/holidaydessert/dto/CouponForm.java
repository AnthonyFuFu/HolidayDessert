package com.holidaydessert.dto;

import com.holidaydessert.model.Coupon;

/** 後台新增或修改優惠券，圖片另外上傳 */
public record CouponForm(String cpId, String cpName, String cpDiscount, String cpStatus) {

	public Coupon toEntity() {
		return Coupon.builder()
				.cpId(cpId)
				.cpName(cpName)
				.cpDiscount(cpDiscount)
				.cpStatus(cpStatus)
				.build();
	}

}
