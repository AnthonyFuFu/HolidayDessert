package com.holidaydessert.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.service.TokenService;
import com.jayway.jsonpath.JsonPath;
import com.holidaydessert.utils.JWTUtil;

@ExtendWith(MockitoExtension.class)
@DisplayName("TokenController：API Token")
class TokenControllerTest {

	private static final String ISSUER = "holidaydesserAPIKey";

	@Mock
	private TokenService tokenService;

	@InjectMocks
	private TokenController tokenController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(tokenController).build();
	}

	private ResultActions getToken() throws Exception {
		return mockMvc.perform(post("/token/getToken").param("memEmail", "demo@example.com").param("memPassword", "secret"));
	}

	private ResultActions refresh(String token) throws Exception {
		return mockMvc.perform(post("/token/refresh").param("refresh", token));
	}

	@Test
	@DisplayName("帳號密碼正確時取得 access 與 refresh token")
	void getToken_correct_returnsTokens() throws Exception {
		when(tokenService.getToken("demo@example.com", "secret")).thenReturn(List.of(Map.of("MEM_ID", 1)));

		getToken().andExpect(status().isOk()).andExpect(jsonPath("$.access").isNotEmpty()).andExpect(jsonPath("$.refresh").isNotEmpty());
	}

	@Test
	@DisplayName("token 帶有登入會員的 ID，換發後仍是同一位")
	void token_carriesMemberId() throws Exception {
		when(tokenService.getToken("demo@example.com", "secret")).thenReturn(List.of(Map.of("MEM_ID", 7)));

		String refresh = JsonPath.read(getToken().andReturn().getResponse().getContentAsString(), "$.refresh");
		String access = JsonPath.read(refresh(refresh).andReturn().getResponse().getContentAsString(), "$.access");

		assertThat(JWTUtil.decodeJWT(refresh).get(JWTUtil.CLAIM_MEM_ID)).isEqualTo(7);
		assertThat(JWTUtil.decodeJWT(access).get(JWTUtil.CLAIM_MEM_ID)).isEqualTo(7);
	}

	@Test
	@DisplayName("帳號密碼錯誤時回 400")
	void getToken_wrong_returnsBadRequest() throws Exception {
		when(tokenService.getToken("demo@example.com", "secret")).thenReturn(List.of());

		getToken().andExpect(status().isBadRequest()).andExpect(jsonPath("$.access").doesNotExist());
	}

	@Test
	@DisplayName("refresh token 有效時換發新的 token")
	void refresh_valid_returnsNewTokens() throws Exception {
		refresh(JWTUtil.createJWT("subject", ISSUER, 60_000)).andExpect(status().isOk()).andExpect(jsonPath("$.access").isNotEmpty());
	}

	@Test
	@DisplayName("過期、被竄改或其他來源簽發的 token 都回 403")
	void refresh_invalid_returnsForbidden() throws Exception {
		refresh(JWTUtil.createJWT("subject", ISSUER, -1_000)).andExpect(status().isForbidden());
		refresh("not-a-token").andExpect(status().isForbidden());
		refresh(JWTUtil.createJWT("subject", "other-issuer", 60_000)).andExpect(status().isForbidden());
	}

}
