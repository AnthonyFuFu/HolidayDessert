package com.holidaydessert.dto;

import com.holidaydessert.model.ProductCollection;

/** 後台新增或修改商品分類 */
public record ProductCollectionForm(String pdcId, String pdcName, String pdcKeyword, String pdcStatus) {

	public ProductCollection toEntity() {
		return ProductCollection.builder()
				.pdcId(pdcId)
				.pdcName(pdcName)
				.pdcKeyword(pdcKeyword)
				.pdcStatus(pdcStatus)
				.build();
	}

}
