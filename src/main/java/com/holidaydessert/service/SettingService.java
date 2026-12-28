package com.holidaydessert.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

/** 後台「設定」的內容，存在 system_setting */
@Slf4j
@Service
public class SettingService {

	private static final String DELIVERY_FEE = "shop.deliveryFee";
	private static final String CHAT_ONLINE = "shop.chatOnline";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/** 後台還沒設定過運費時的預設值 */
	@Value("${shop.delivery-fee:100}")
	private int defaultDeliveryFee;

	/** 沒有設定過，或資料表還沒建立時，使用預設值，不影響前台 */
	public String get(String key, String defaultValue) {
		try {
			List<String> values = jdbcTemplate.queryForList(
					"SELECT SET_VALUE FROM holiday_dessert.system_setting WHERE SET_KEY = ?", String.class, key);
			return values.isEmpty() ? defaultValue : values.get(0);
		} catch (DataAccessException e) {
			log.warn("讀取設定 {} 失敗，使用預設值", key, e);
			return defaultValue;
		}
	}

	public void put(String key, String value) {
		jdbcTemplate.update(
				"INSERT INTO holiday_dessert.system_setting (SET_KEY, SET_VALUE) VALUES (?, ?) ON DUPLICATE KEY UPDATE SET_VALUE = ?",
				key, value, value);
	}

	/** 每筆訂單的運費 */
	public int deliveryFee() {
		return Integer.parseInt(get(DELIVERY_FEE, String.valueOf(defaultDeliveryFee)));
	}

	public void setDeliveryFee(int fee) {
		put(DELIVERY_FEE, String.valueOf(fee));
	}

	/** 客服是否在線上，會顯示在前台的客服視窗 */
	public boolean chatOnline() {
		return "1".equals(get(CHAT_ONLINE, "1"));
	}

	public void setChatOnline(boolean online) {
		put(CHAT_ONLINE, online ? "1" : "0");
	}

}
