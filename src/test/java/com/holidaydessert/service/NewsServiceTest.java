package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.holidaydessert.dao.NewsDao;
import com.holidaydessert.model.News;
import com.holidaydessert.repository.NewsRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("NewsService：最新消息")
class NewsServiceTest {

	@Mock
	private NewsDao newsDao;

	@Mock
	private NewsRepository newsRepository;

	@InjectMocks
	private NewsService newsService;

	private final News news = News.builder().newsId("1").newsName("新品上架").build();

	@Test
	@DisplayName("前台清單：沒有關鍵字時查全部")
	void frontList_withoutKeyword_listsAll() {
		when(newsRepository.frontList(any())).thenReturn(new PageImpl<>(List.of(news)));

		assertThat(newsService.frontList(Map.of("keyword", "  "))).containsEntry("list", List.of(news)).containsEntry("totalRecords", 1L);
		verify(newsRepository, never()).frontListByKeyword(any(), any());
	}

	@Test
	@DisplayName("前台清單：有關鍵字時以關鍵字查詢")
	void frontList_withKeyword_searches() {
		when(newsRepository.frontListByKeyword(eq("馬卡龍"), any())).thenReturn(new PageImpl<>(List.of()));

		assertThat(newsService.frontList(Map.of("keyword", " 馬卡龍 "))).containsEntry("totalRecords", 0L);
		verify(newsRepository, never()).frontList(any());
	}

	@Test
	@DisplayName("隨機消息：沒有資料時為 null")
	void frontRandList_empty_returnsNull() {
		when(newsRepository.frontRandList()).thenReturn(List.of());

		assertThat(newsService.frontRandList(news)).isNull();
	}

	@Test
	@DisplayName("查無消息時回傳空的 News")
	void getData_notFound_returnsEmptyNews() {
		when(newsRepository.findDataById("1")).thenReturn(Optional.empty());

		assertThat(newsService.getData(news)).isNotNull().extracting(News::getNewsId).isNull();
	}

	@Test
	@DisplayName("後台：查詢、新增、修改與下架")
	void back_delegates() {
		when(newsRepository.backList(eq(""), any())).thenReturn(new PageImpl<>(List.of(Map.of("NEWS_ID", 1))));
		when(newsRepository.findOnlineList()).thenReturn(List.of(Map.of("NEWS_ID", 1)));
		when(newsDao.getListForBanner()).thenReturn(List.of());

		assertThat(newsService.list(Map.of("draw", "1"))).containsEntry("draw", 1).containsEntry("recordsTotal", 1L);
		assertThat(newsService.getList()).hasSize(1);
		assertThat(newsService.getListForBanner()).isEmpty();
		newsService.add(news);
		newsService.update(news);
		newsService.delete(news);
		verify(newsDao).add(news);
		verify(newsDao).update(news);
		verify(newsRepository).offlineById("1");
	}

}
