package com.holidaydessert.dto;

import com.holidaydessert.model.ProductPic;

/** 後台新增或修改商品圖片，檔案另外上傳 */
public record ProductPicForm(String pdPicId, String pdId, String pdPicSort) {

	public ProductPic toEntity() {
		return ProductPic.builder()
				.pdPicId(pdPicId)
				.pdId(pdId)
				.pdPicSort(pdPicSort)
				.build();
	}

}
