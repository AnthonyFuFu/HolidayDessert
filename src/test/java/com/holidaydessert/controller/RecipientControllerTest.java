package com.holidaydessert.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.dto.Recipient;
import com.holidaydessert.dto.RecipientForm;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.CurrentMember;
import com.holidaydessert.service.ReceiptInformationService;
import com.holidaydessert.service.ShopException;
import com.holidaydessert.service.ShopService;
import com.holidaydessert.utils.ApiExceptionAdvice;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecipientController：常用收貨資訊 API")
class RecipientControllerTest {

	private static final String PATH = "/shop/recipients";
	private static final Integer MEM_ID = 1;
	private static final String BODY = "{\"name\":\"林小晴\",\"phone\":\"0900000001\",\"delivery\":1,\"address\":\"桃園市\"}";
	private static final RecipientForm FORM = new RecipientForm("林小晴", "0900000001", 1, "桃園市");
	private static final Recipient SAVED = new Recipient(7, "林小晴", "0900000001", 1, "桃園市");

	@Mock
	private ReceiptInformationService receiptInformationService;
	@Mock
	private ShopService shopService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new RecipientController(receiptInformationService, new CurrentMember(shopService)))
				.setControllerAdvice(new ApiExceptionAdvice()).build();
		lenient().when(shopService.member(MEM_ID)).thenReturn(Map.of("memId", MEM_ID));
	}

	private static MockHttpServletRequestBuilder loggedIn(MockHttpServletRequestBuilder request) {
		return request.sessionAttr(FrontSession.MEMBER_ID, MEM_ID).contentType(MediaType.APPLICATION_JSON);
	}

	@Test
	@DisplayName("GET 列出自己的資料")
	void list_loggedIn_returnsOwn() throws Exception {
		when(receiptInformationService.recipients(MEM_ID)).thenReturn(List.of(SAVED));

		mockMvc.perform(loggedIn(get(PATH))).andExpect(status().isOk()).andExpect(jsonPath("$.result[0].id").value(7));
	}

	@Test
	@DisplayName("POST 新增成功回 201")
	void create_valid_returnsCreated() throws Exception {
		when(receiptInformationService.create(MEM_ID, FORM)).thenReturn(SAVED);

		mockMvc.perform(loggedIn(post(PATH)).content(BODY)).andExpect(status().isCreated()).andExpect(jsonPath("$.result.id").value(7));
	}

	@Test
	@DisplayName("PUT 修改、DELETE 刪除")
	void updateAndDelete_callService() throws Exception {
		when(receiptInformationService.update(MEM_ID, 7, FORM)).thenReturn(SAVED);

		mockMvc.perform(loggedIn(put(PATH + "/7")).content(BODY)).andExpect(status().isOk()).andExpect(jsonPath("$.result.name").value("林小晴"));
		mockMvc.perform(loggedIn(delete(PATH + "/7"))).andExpect(status().isOk());
		verify(receiptInformationService).delete(MEM_ID, 7);
	}

	@Test
	@DisplayName("別人的資料回 404")
	void update_notOwned_returnsNotFound() throws Exception {
		when(receiptInformationService.update(eq(MEM_ID), eq(8), any())).thenThrow(new ShopException(ApiReturnObject.NOT_FOUND, "找不到這筆收貨資訊"));

		mockMvc.perform(loggedIn(put(PATH + "/8")).content(BODY)).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("找不到這筆收貨資訊"));
	}

	@Test
	@DisplayName("未登入時回 401")
	void anonymous_returnsUnauthorized() throws Exception {
		mockMvc.perform(get(PATH)).andExpect(status().isUnauthorized());
		mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isUnauthorized());
		mockMvc.perform(delete(PATH + "/7")).andExpect(status().isUnauthorized());
		verifyNoInteractions(receiptInformationService);
	}

	@ParameterizedTest(name = "{4}")
	@CsvSource({ "'', 0900000001, 1, 桃園市, 請填寫收件人", "林小晴, '', 1, 桃園市, 請填寫聯絡電話", "林小晴, 123, 1, 桃園市, 聯絡電話格式不正確",
			"林小晴, 0900000001, 2, 桃園市, 請選擇取貨方式", "林小晴, 0900000001, 0, '', 請填寫收件地址或取貨門市" })
	@DisplayName("資料不正確時回 400 與說明")
	void create_invalid_returnsBadRequest(String name, String phone, int delivery, String address, String message) throws Exception {
		String body = String.format("{\"name\":\"%s\",\"phone\":\"%s\",\"delivery\":%d,\"address\":\"%s\"}", name, phone, delivery, address);

		mockMvc.perform(loggedIn(post(PATH)).content(body)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(message));
		verifyNoInteractions(receiptInformationService);
	}

}
