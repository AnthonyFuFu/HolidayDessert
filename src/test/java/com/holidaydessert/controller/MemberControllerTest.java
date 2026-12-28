package com.holidaydessert.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.constant.BuildPath;
import com.holidaydessert.model.Member;
import com.holidaydessert.service.CommonService;
import com.holidaydessert.service.MemberService;
import com.holidaydessert.service.PasswordResetService;
import com.holidaydessert.service.RegistrationService;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberController：會員 API")
class MemberControllerTest {

	private static final String EMAIL = "demo@example.com";
	private static final String BODY = "{\"memEmail\":\"demo@example.com\",\"memPassword\":\"secret\"}";

	@Mock
	private MemberService memberService;
	@Mock
	private CommonService commonService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new MemberController(new RegistrationService(memberService, commonService),
				new PasswordResetService(memberService, commonService))).build();
	}

	private static Member member(String verification) {
		return Member.builder().memId(1).memEmail(EMAIL).memPassword("secret").memStatus("1").memVerificationStatus(verification).build();
	}

	private ResultActions postJson(String path) throws Exception {
		return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(BODY));
	}

	@Test
	@DisplayName("註冊：建立未驗證的會員並寄出驗證信")
	void register_newEmail_savesAndSendsMail() throws Exception {
		when(commonService.generateEncryptedToken(EMAIL)).thenReturn("token+1");
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.empty());

		postJson("/member/register").andExpect(jsonPath("$.STATUS").value("T"));

		verify(memberService).register(argThat(member -> EMAIL.equals(member.getMemAccount()) && "0".equals(member.getMemVerificationStatus())
				&& member.getMemVerificationCode().matches("[0-9a-f]{64}")));
		verify(commonService).sendGmail(eq(EMAIL), anyString(), contains("verificationEmail?code=token%2B1"));
	}

	@Test
	@DisplayName("註冊：信箱已經用過時不重複建立")
	void register_existingEmail_isRejected() throws Exception {
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.of(member("1")));

		postJson("/member/register").andExpect(jsonPath("$.STATUS").value("F")).andExpect(jsonPath("$.MSG").value("請勿重複註冊"));
		verify(memberService, never()).register(any());
	}

	@Test
	@DisplayName("註冊：寫入失敗時回傳失敗，不會讓畫面誤以為註冊成功")
	void register_exception_fails() throws Exception {
		when(memberService.findByEmail(EMAIL)).thenThrow(new IllegalStateException("db down"));

		postJson("/member/register").andExpect(jsonPath("$.STATUS").value("F")).andExpect(jsonPath("$.MSG").value("註冊失敗，請稍後再試"));
	}

	@Test
	@DisplayName("檢查信箱是否可以使用")
	void checkEmail_returnsAvailability() throws Exception {
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.empty(), Optional.of(member("1")));

		postJson("/member/checkMemberAccountEmail").andExpect(jsonPath("$.STATUS").value("T"));
		postJson("/member/checkMemberAccountEmail").andExpect(jsonPath("$.STATUS").value("F"));
	}

	@ParameterizedTest(name = "驗證狀態 {0} → {1}")
	@CsvSource({ "0, RS", "1, T" })
	@DisplayName("重寄驗證信：已驗證過的不再寄")
	void reSendEmail_onlyWhenUnverified(String verification, String expected) throws Exception {
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.of(member(verification)));
		lenient().when(commonService.generateEncryptedToken(EMAIL)).thenReturn("token");
		lenient().when(commonService.sendGmail(any(), any(), any())).thenReturn(true);

		postJson("/member/reSendEmail").andExpect(jsonPath("$.STATUS").value(expected));
		verify(commonService, "RS".equals(expected) ? org.mockito.Mockito.times(1) : never()).sendGmail(any(), any(), any());
	}

	@Test
	@DisplayName("重寄驗證信：信寄不出去時不會顯示已寄出")
	void reSendEmail_mailFailed_fails() throws Exception {
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.of(member("0")));
		when(commonService.generateEncryptedToken(EMAIL)).thenReturn("token");

		postJson("/member/reSendEmail").andExpect(jsonPath("$.STATUS").value("F"));
	}

	@Test
	@DisplayName("重寄驗證信：找不到會員時回傳失敗")
	void reSendEmail_unknownMember_fails() throws Exception {
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.empty());

		postJson("/member/reSendEmail").andExpect(jsonPath("$.STATUS").value("F"));
	}

	@Test
	@DisplayName("信箱驗證成功後導向成功頁")
	void verificationEmail_valid_redirectsToSuccess() throws Exception {
		Member saved = member("0");
		when(commonService.decryptToken("ok")).thenReturn(EMAIL);
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.of(saved));

		mockMvc.perform(get("/member/verificationEmail").param("code", "ok"))
				.andExpect(redirectedUrl(BuildPath.FRONT_MEMBER_VERIFICATION_SUCCESS_HTML));
		verify(memberService).verificationEmail(saved);
	}

	@Test
	@DisplayName("驗證碼不正確時導向失敗頁")
	void verificationEmail_invalid_redirectsToFailure() throws Exception {
		when(commonService.decryptToken("bad")).thenThrow(new java.security.GeneralSecurityException("bad"));

		mockMvc.perform(get("/member/verificationEmail").param("code", "bad")).andExpect(redirectedUrl(BuildPath.FRONT_MEMBER_VERIFICATION_HTML));
		verifyNoInteractions(memberService);
	}

	@Test
	@DisplayName("註冊時指定會員 ID、狀態或 Google 帳號一律無效，不能覆蓋別人的帳號")
	void register_ignoresProtectedFields() throws Exception {
		when(commonService.generateEncryptedToken(EMAIL)).thenReturn("token");

		mockMvc.perform(post("/member/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"memId\":1,\"memStatus\":\"1\",\"memVerificationStatus\":\"1\",\"memGoogleUid\":\"g\",\"memEmail\":\"" + EMAIL + "\",\"memPassword\":\"secret\"}"));

		verify(memberService).register(argThat(member -> member.getMemId() == null && member.getMemStatus() == null
				&& "0".equals(member.getMemVerificationStatus()) && member.getMemGoogleUid() == null));
	}

	@Test
	@DisplayName("已驗證的會員再點驗證連結不會更新狀態，停權的人不能藉此解除停權")
	void verificationEmail_alreadyVerified_keepsStatus() throws Exception {
		when(commonService.decryptToken("ok")).thenReturn(EMAIL);
		when(memberService.findByEmail(EMAIL)).thenReturn(Optional.of(member("1")));

		mockMvc.perform(get("/member/verificationEmail").param("code", "ok")).andExpect(redirectedUrl(BuildPath.FRONT_MEMBER_VERIFICATION_SUCCESS_HTML));
		verify(memberService, never()).verificationEmail(any());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/member/setPD", "/member/updateSubmit", "/member/updatePasswordSubmit", "/member/checkPassword" })
	@DisplayName("舊版的密碼與資料修改網址已移除")
	void legacyEndpoints_areGone(String path) throws Exception {
		mockMvc.perform(post(path).param("email", EMAIL)).andExpect(status().isNotFound());
		verifyNoInteractions(memberService);
	}

}
