package com.holidaydessert.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.security.auth.message.AuthException;

@DisplayName("JWTUtil：簽發與驗證 Token")
class JWTUtilTest {

	private final String token = JWTUtil.createJWT("member-1", "issuer", 60_000);

	@Test
	@DisplayName("可以讀回 subject 與 issuer，有沒有 Bearer 前綴都可以")
	void decode_validToken_returnsClaims() {
		assertThat(JWTUtil.getSubject(token)).isEqualTo("member-1");
		assertThat(JWTUtil.getIssuer("Bearer " + token)).isEqualTo("issuer");
		assertThatCode(() -> JWTUtil.validate(token)).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("過期的 Token 不通過")
	void validate_expired_throws() {
		String expired = JWTUtil.createJWT("member-1", "issuer", -1_000);

		assertThatThrownBy(() -> JWTUtil.validate(expired)).isInstanceOf(AuthException.class).hasMessageContaining("expired");
	}

	@Test
	@DisplayName("內容被竄改的 Token 不通過")
	void validate_tampered_throws() {
		String[] parts = token.split("\\.");
		String other = JWTUtil.createJWT("admin", "issuer", 60_000).split("\\.")[1];

		assertThatThrownBy(() -> JWTUtil.validate(parts[0] + "." + other + "." + parts[2])).isInstanceOf(AuthException.class);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { " ", "abc" })
	@DisplayName("空白或格式錯誤的 Token 不通過")
	void validate_malformed_throws(String malformed) {
		assertThatThrownBy(() -> JWTUtil.validate(malformed)).isInstanceOf(AuthException.class);
	}

}
