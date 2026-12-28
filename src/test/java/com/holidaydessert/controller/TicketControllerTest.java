package com.holidaydessert.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.service.TicketService;
import com.holidaydessert.utils.JWTUtil;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketController：搶票 API")
class TicketControllerTest {

	@Mock
	private TicketService ticketService;

	@InjectMocks
	private TicketController ticketController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(ticketController).build();
	}

	/** 以指定會員的 JWT 登入 */
	private JwtAuthenticationToken loginAs(Integer memId) {
		Jwt.Builder jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("holidaydessertAPI");
		if (memId != null) {
			jwt.claim(JWTUtil.CLAIM_MEM_ID, memId.longValue()); // 解碼後的數字型別為 Long
		}
		return new JwtAuthenticationToken(jwt.build());
	}

	@ParameterizedTest(name = "{0} → {1}")
	@CsvSource({ "搶票成功！購買 1 張, 200", "票已售罄, 409", "已超過個人購買上限, 400", "購買張數至少 1 張, 400", "系統繁忙請稍後再試, 429", "此票種尚未開放或已停止售票, 409", "其他狀況, 500" })
	@DisplayName("購票結果轉成對應的代碼")
	void purchase_mapsMessageToCode(String message, int code) throws Exception {
		when(ticketService.purchaseTicket(1, 101, 1)).thenReturn(message);

		mockMvc.perform(post("/api/tickets/purchase").param("typeId", "1").principal(loginAs(101)))
				.andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.message").value(message));
	}

	@Test
	@DisplayName("會員身分以 JWT 為準，前端傳別人的 memId 也沒用")
	void purchase_ignoresMemIdParameter() throws Exception {
		when(ticketService.purchaseTicket(1, 101, 2)).thenReturn("搶票成功！");

		mockMvc.perform(post("/api/tickets/purchase").param("typeId", "1").param("quantity", "2").param("memId", "999").principal(loginAs(101)))
				.andExpect(jsonPath("$.code").value(200));
		verify(ticketService).purchaseTicket(1, 101, 2);
	}

	@Test
	@DisplayName("Token 沒有會員 ID 時要求重新登入，不搶票")
	void purchase_tokenWithoutMember_returnsUnauthorized() throws Exception {
		mockMvc.perform(post("/api/tickets/purchase").param("typeId", "1").principal(loginAs(null))).andExpect(jsonPath("$.code").value(401));
		verifyNoInteractions(ticketService);
	}

	@Test
	@DisplayName("缺少必要參數時回 400")
	void purchase_missingParameter_returnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/tickets/purchase").principal(loginAs(101))).andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("查詢剩餘票數")
	void remain_returnsCount() throws Exception {
		when(ticketService.remainCount(1)).thenReturn(42);

		mockMvc.perform(get("/api/tickets/remain").param("typeId", "1")).andExpect(jsonPath("$.result").value(42));
	}

	@Test
	@DisplayName("預熱與快取管理不開放給會員的 Token 使用")
	void adminOperations_areNotExposed() throws Exception {
		mockMvc.perform(post("/api/tickets/init").param("ticketName", "演唱會")).andExpect(status().isNotFound());
		mockMvc.perform(post("/api/tickets/cache")).andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/tickets/cache/1")).andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("Redis 異常時回傳 500 代碼，不洩漏細節")
	void redisDown_returnsServerError() throws Exception {
		RuntimeException error = new IllegalStateException("redis down");
		when(ticketService.purchaseTicket(anyInt(), anyInt(), anyInt())).thenThrow(error);
		when(ticketService.remainCount(1)).thenThrow(error);

		for (var request : java.util.List.of(
				post("/api/tickets/purchase").param("typeId", "1").principal(loginAs(101)),
				get("/api/tickets/remain").param("typeId", "1"))) {
			mockMvc.perform(request).andExpect(jsonPath("$.code").value(500))
					.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("redis"))));
		}
	}

}
