package com.holidaydessert.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.model.Member;
import com.holidaydessert.service.MemberService;

@ExtendWith(MockitoExtension.class)
@DisplayName("FrontLoginController：登入登出 API")
class FrontLoginControllerTest {

	@Mock
	private MemberService memberService;

	@InjectMocks
	private FrontLoginController frontLoginController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(frontLoginController).build();
	}

	private static Member member(String status, String verification) {
		return Member.builder().memId(1).memEmail("demo@example.com").memStatus(status).memVerificationStatus(verification).build();
	}

	private ResultActions login(String body) throws Exception {
		return mockMvc.perform(post("/front/login").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	@Test
	@DisplayName("帳號密碼正確：登入成功並記住會員 ID")
	void login_correct_storesMemberId() throws Exception {
		when(memberService.login(any(), any())).thenReturn(Optional.of(member("1", "1")));

		login("{\"memEmail\":\"demo@example.com\",\"memPassword\":\"secret\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.STATUS").value("Y"))
				.andExpect(request().sessionAttribute(FrontSession.MEMBER_ID, 1));
	}

	@ParameterizedTest(name = "狀態 {0}、驗證 {1} → {2}")
	@CsvSource({ "0, 1, 帳號未啟用", "1, 0, 信箱認證未通過" })
	@DisplayName("帳號停用或信箱未驗證時不能登入")
	void login_notAllowed_isRejected(String memStatus, String verification, String message) throws Exception {
		when(memberService.login(any(), any())).thenReturn(Optional.of(member(memStatus, verification)));

		login("{\"memPassword\":\"secret\"}")
				.andExpect(jsonPath("$.STATUS").value("N"))
				.andExpect(jsonPath("$.MSG").value(message))
				.andExpect(request().sessionAttributeDoesNotExist(FrontSession.MEMBER_ID));
	}

	@Test
	@DisplayName("帳號或密碼錯誤")
	void login_wrong_isRejected() throws Exception {
		when(memberService.login(any(), any())).thenReturn(Optional.empty());

		login("{\"memPassword\":\"wrong\"}").andExpect(jsonPath("$.MSG").value("帳號或密碼輸入錯誤！"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"memPassword\":\"\"}", "{\"memPassword\":\"  \"}" })
	@DisplayName("空白密碼一律拒絕，避免登入只有 Google 帳號的會員")
	void login_blankPassword_isRejected(String body) throws Exception {
		login(body).andExpect(jsonPath("$.STATUS").value("N"));
		verifyNoInteractions(memberService);
	}

	@Test
	@DisplayName("服務異常時回傳錯誤訊息，不洩漏細節")
	void login_exception_returnsGenericMessage() throws Exception {
		when(memberService.login(any(), any())).thenThrow(new IllegalStateException("db down"));

		login("{\"memPassword\":\"secret\"}").andExpect(status().isOk()).andExpect(jsonPath("$.MSG").value("伺服器錯誤"));
	}

	@Test
	@DisplayName("登出後 Session 失效")
	void logout_invalidatesSession() throws Exception {
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/front/logout").session(session)).andExpect(jsonPath("$.STATUS").value("Y"));
		org.assertj.core.api.Assertions.assertThat(session.isInvalid()).isTrue();
	}

	@Test
	@DisplayName("Google 登入：已連結的會員登入成功，停權的會員失敗")
	void googleLogin_checksMemberStatus() throws Exception {
		var user = new DefaultOAuth2User(List.of(), Map.of("sub", "google-1"), "sub");
		var authentication = new TestingAuthenticationToken(user, null);
		when(memberService.getDataByGoogleUid("google-1")).thenReturn(Optional.of(member("1", "1")), Optional.of(member("0", "1")));

		mockMvc.perform(get("/front/google/login").principal(authentication))
				.andExpect(jsonPath("$.STATUS").value("GLY"))
				.andExpect(request().sessionAttribute(FrontSession.MEMBER_ID, 1));
		mockMvc.perform(get("/front/google/login").principal(authentication)).andExpect(jsonPath("$.STATUS").value("N"));
	}

	@Test
	@DisplayName("還沒有完成 Google 驗證")
	void googleLogin_withoutAuthentication_returnsGln() throws Exception {
		mockMvc.perform(get("/front/google/login")).andExpect(jsonPath("$.STATUS").value("GLN"));
	}

}
