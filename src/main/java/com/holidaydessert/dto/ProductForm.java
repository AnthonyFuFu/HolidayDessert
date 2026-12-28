package com.holidaydessert.dto;

import com.holidaydessert.model.Product;

/** 後台新增或修改商品，建立與修改的人由登入狀態決定 */
public record ProductForm(String pdId, String pdName, String pdcId, String pdPrice, String pdDescription, String pdDisplayQuantity, String pdStatus, String pdIsDel) {

	public Product toEntity() {
		return Product.builder()
				.pdId(pdId)
				.pdName(pdName)
				.pdcId(pdcId)
				.pdPrice(pdPrice)
				.pdDescription(pdDescription)
				.pdDisplayQuantity(pdDisplayQuantity)
				.pdStatus(pdStatus)
				.pdIsDel(pdIsDel)
				.build();
	}

}
