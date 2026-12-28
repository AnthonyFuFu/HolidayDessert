package com.holidaydessert.utils;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import jakarta.security.auth.message.AuthException;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class JWTUtil {

	private JWTUtil() {
	}

	/*
	 * HS256 至少需要 32 bytes 的 key，由環境變數 JWT_SECRET 提供，不可寫死在程式裡。
	 *
	 * 沒有設定時（本機開發）改用每次啟動隨機產生的 key，重啟後先前發出的 token 會失效。
	 */
	private static final SecretKey SIGNING_KEY = createSigningKey(System.getenv("JWT_SECRET"));

	private static SecretKey createSigningKey(String secret) {
		if (secret == null || secret.isBlank()) {
			log.warn("未設定環境變數 JWT_SECRET，改用隨機產生的 key，重啟後 token 會失效");
			return Jwts.SIG.HS256.key().build();
		}
		return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
	}

	// 簽發與驗證 token 共用同一把 key
	public static SecretKey getSigningKey() {
		return SIGNING_KEY;
	}

	// 會員 ID 的 claim 名稱
	public static final String CLAIM_MEM_ID = "memId";

	// 建立 JWT
	public static String createJWT(String subject, String issuer, long ttlMillis) {
		return createJWT(subject, issuer, ttlMillis, null);
	}

	// 建立帶有會員 ID 的 JWT，API 以此辨識是哪一位會員，不採用前端傳入的 ID
	public static String createJWT(String subject, String issuer, long ttlMillis, Integer memId) {

		Date now = new Date();
		Date expiration = new Date(now.getTime() + ttlMillis);

		return Jwts.builder().claim(CLAIM_MEM_ID, memId).subject(subject).issuer(issuer).issuedAt(now).expiration(expiration).signWith(SIGNING_KEY, Jwts.SIG.HS256)
				.compact();
	}

	// 解析並驗證 JWT
	public static Claims decodeJWT(String jwt) {
		String token = removeBearerPrefix(jwt);
		return Jwts.parser().verifyWith(SIGNING_KEY).build().parseSignedClaims(token).getPayload();
	}

	// 驗證 JWT
	public static void validate(String token) throws AuthException {
		try {
			decodeJWT(token);
		} catch (ExpiredJwtException e) {
			throw new AuthException("JWT token expired.");
		} catch (JwtException e) {
			throw new AuthException("Invalid JWT token.");
		} catch (IllegalArgumentException e) {
			throw new AuthException("JWT token is invalid.");
		}
	}

	// 取得 issuer。可以傳入： - 純 token - Bearer token
	public static String getIssuer(String token) {
		return decodeJWT(token).getIssuer();
	}

	// 取得 subject
	public static String getSubject(String token) {
		return decodeJWT(token).getSubject();
	}

	// 移除 Bearer 前綴
	private static String removeBearerPrefix(String token) {
		if (token == null || token.isBlank()) {
			throw new IllegalArgumentException("JWT token is empty.");
		}
		if (token.startsWith("Bearer ")) {
			return token.substring(7);
		}
		return token;
	}
	
}
