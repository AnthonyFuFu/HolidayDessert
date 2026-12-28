package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("SettingService：運費與客服狀態")
class SettingServiceTest {

	@Mock
	private JdbcTemplate jdbcTemplate;

	@InjectMocks
	private SettingService settingService;

	@BeforeEach
	void setUp() {
		ReflectionTestUtils.setField(settingService, "defaultDeliveryFee", 100);
	}

	private void givenSetting(String key, List<String> values) {
		when(jdbcTemplate.queryForList(anyString(), eq(String.class), eq(key))).thenReturn(values);
	}

	@Test
	@DisplayName("設定過運費時使用設定值")
	void deliveryFee_configured_returnsSavedValue() {
		givenSetting("shop.deliveryFee", List.of("80"));

		assertThat(settingService.deliveryFee()).isEqualTo(80);
	}

	@Test
	@DisplayName("還沒設定過運費時使用預設值")
	void deliveryFee_notConfigured_returnsDefault() {
		givenSetting("shop.deliveryFee", List.of());

		assertThat(settingService.deliveryFee()).isEqualTo(100);
	}

	@Test
	@DisplayName("讀取失敗時使用預設值，不影響前台")
	void deliveryFee_databaseError_returnsDefault() {
		when(jdbcTemplate.queryForList(anyString(), eq(String.class), eq("shop.deliveryFee")))
				.thenThrow(new DataAccessResourceFailureException("connection refused"));

		assertThat(settingService.deliveryFee()).isEqualTo(100);
	}

	@ParameterizedTest(name = "資料庫「{0}」→ {1}")
	@CsvSource({ "1, true", "0, false" })
	@DisplayName("客服狀態轉成布林值")
	void chatOnline_convertsValue(String saved, boolean expected) {
		givenSetting("shop.chatOnline", List.of(saved));

		assertThat(settingService.chatOnline()).isEqualTo(expected);
	}

	@Test
	@DisplayName("儲存運費與客服狀態")
	void setters_saveAsText() {
		settingService.setDeliveryFee(120);
		settingService.setChatOnline(true);
		settingService.setChatOnline(false);

		verify(jdbcTemplate).update(anyString(), eq("shop.deliveryFee"), eq("120"), eq("120"));
		verify(jdbcTemplate).update(anyString(), eq("shop.chatOnline"), eq("1"), eq("1"));
		verify(jdbcTemplate).update(anyString(), eq("shop.chatOnline"), eq("0"), eq("0"));
	}

}
