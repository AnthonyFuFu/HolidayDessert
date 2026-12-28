package com.holidaydessert.dto;

import com.holidaydessert.model.News;

/** 後台新增或修改最新消息 */
public record NewsForm(String newsId, String newsName, String pmId, String newsContent, String newsStatus, String newsStart, String newsEnd) {

	public News toEntity() {
		return News.builder()
				.newsId(newsId)
				.newsName(newsName)
				.pmId(pmId)
				.newsContent(newsContent)
				.newsStatus(newsStatus)
				.newsStart(newsStart)
				.newsEnd(newsEnd)
				.build();
	}

}
