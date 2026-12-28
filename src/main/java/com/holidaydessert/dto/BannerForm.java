package com.holidaydessert.dto;

import com.holidaydessert.model.Banner;

/** 後台新增或修改最新消息的圖片，檔案另外上傳 */
public record BannerForm(String banId, String newsId) {

	public Banner toEntity() {
		return Banner.builder()
				.banId(banId)
				.newsId(newsId)
				.build();
	}

}
