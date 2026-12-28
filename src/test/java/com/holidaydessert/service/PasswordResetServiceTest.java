package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.holidaydessert.model.Member;

@ExtendWith(MockitoExtension.class)
@DisplayName("PasswordResetService：忘記密碼")
class PasswordResetServiceTest {

	private static final String EMAIL = "demo@example.com";

	@Mock
	private MemberService memberService;

	/** 只有寄信換成假的，驗證碼使用真正的加密與解密 */
	private final CommonService commonService = spy(new CommonService());

	private PasswordResetService passwordResetService;
	private Member member;

	@BeforeEach
	void setUp() throws Exception {
		passwordResetService = new PasswordResetService(memberService, commonService);
		member = Member.builder().memId(1).memEmail(EMAIL).memPassword("old-pass").build();
		lenient().when(memberService.findByEmail(EMAIL)).thenReturn(Optional.of(member));
		lenient().doReturn(true).when(commonService).sendGmail(any(), any(), any());
	}

	/** 申請重設，取得信件連結中的驗證碼 */
	private String requestCode() throws Exception {
		passwordResetService.sendResetMail(EMAIL);
		ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
		verify(commonService).sendGmail(eq(EMAIL), anyString(), content.capture());
		return content.getValue().replaceAll("(?s).*reset-password\\.html\\?code=([\\w-]+).*", "$1");
	}

	@Test
	@DisplayName("用信件中的連結可以設定新密碼")
	void reset_withMailedCode_updatesPassword() throws Exception {
		String code = requestCode();

		assertThat(passwordResetService.reset(code, "new-pass").status()).isEqualTo("T");
		assertThat(member.getMemPassword()).isEqualTo("new-pass");
		verify(memberService).updatePassword(member);
	}

	@Test
	@DisplayName("同一個連結只能使用一次")
	void reset_sameCodeTwice_fails() throws Exception {
		String code = requestCode();
		passwordResetService.reset(code, "new-pass");

		assertThat(passwordResetService.reset(code, "hacked1").status()).isEqualTo("F");
		assertThat(member.getMemPassword()).isEqualTo("new-pass");
	}

	@Test
	@DisplayName("過期的連結不能使用")
	void reset_expiredCode_fails() throws Exception {
		String text = commonService.decryptToken(requestCode(), "password-reset");
		String expired = commonService.generateEncryptedToken(text, "password-reset", Duration.ofMinutes(-1));

		assertThat(passwordResetService.reset(expired, "new-pass").status()).isEqualTo("F");
		verify(memberService, never()).updatePassword(any());
	}

	@Test
	@DisplayName("信箱驗證信的驗證碼不能拿來重設密碼")
	void reset_verificationCode_fails() throws Exception {
		String text = commonService.decryptToken(requestCode(), "password-reset");

		assertThat(passwordResetService.reset(commonService.generateEncryptedToken(text), "new-pass").status()).isEqualTo("F");
		verify(memberService, never()).updatePassword(any());
	}

	@ParameterizedTest(name = "驗證碼「{0}」")
	@NullSource
	@ValueSource(strings = { "", "abc", "!!!" })
	@DisplayName("不正確的驗證碼不能使用")
	void reset_invalidCode_fails(String code) {
		assertThat(passwordResetService.reset(code, "new-pass").message()).contains("連結已失效");
		verify(memberService, never()).updatePassword(any());
	}

	@ParameterizedTest(name = "密碼「{0}」")
	@NullSource
	@ValueSource(strings = { "", "12345", "123456789012345678901", "有中文的密碼", "with space" })
	@DisplayName("新密碼不符合規則時不處理")
	void reset_invalidPassword_fails(String password) {
		assertThat(passwordResetService.reset("code", password).status()).isEqualTo("F");
		verifyNoInteractions(memberService);
	}

	@Test
	@DisplayName("沒有註冊的信箱得到同樣的訊息，但不會寄信")
	void sendResetMail_unknownEmail_looksTheSame() throws Exception {
		when(memberService.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

		assertThat(passwordResetService.sendResetMail("nobody@example.com")).isEqualTo(passwordResetService.sendResetMail(EMAIL));
		verify(commonService, never()).sendGmail(eq("nobody@example.com"), any(), any());
	}

	@Test
	@DisplayName("信寄不出去時告訴使用者")
	void sendResetMail_mailFailed_fails() throws Exception {
		Mockito.doReturn(false).when(commonService).sendGmail(any(), any(), any());

		assertThat(passwordResetService.sendResetMail(EMAIL).status()).isEqualTo("F");
	}

}
