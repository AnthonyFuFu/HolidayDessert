package com.holidaydessert.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.dto.LoginForm;
import com.holidaydessert.dto.StatusMessage;
import com.holidaydessert.model.Member;
import com.holidaydessert.service.MemberService;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** STATUS：Y 成功、N 失敗、GLY 已用 Google 登入、GLN 還沒有完成 Google 驗證 */
@Slf4j
@RestController
@RequestMapping("/front")
@Tag(name = "登入登出")
@RequiredArgsConstructor
public class FrontLoginController {

	private static final String DISABLED = "0";

	private final MemberService memberService;

	@PostMapping("/login")
	@Operation(summary = "登入", description = "登入獲取會員資料")
	public StatusMessage login(@RequestBody LoginForm form, HttpServletRequest request) {
		try {
			// 用 Google 註冊的會員沒有密碼，不能用空白密碼登入
			if (form.memPassword() == null || form.memPassword().isBlank()) {
				return wrongPassword();
			}
			return memberService.login(form.memEmail(), form.memPassword())
					.map(member -> login(member, request))
					.orElseGet(FrontLoginController::wrongPassword);
		} catch (Exception e) {
			log.error("登入失敗", e);
			return failure("伺服器錯誤");
		}
	}

	@Hidden
	@PostMapping("/logout")
	public StatusMessage logout(HttpServletRequest request) {
		// 清除 Spring Security session（含 OAuth2 登入狀態）
		SecurityContextHolder.clearContext();
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return new StatusMessage("Y", "登出成功");
	}

	@Hidden
	@RequestMapping(value = "/google/login", method = { RequestMethod.GET, RequestMethod.POST })
	public StatusMessage googleLogin(HttpServletRequest request, Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof OAuth2User user)) {
			return new StatusMessage("GLN", null);
		}
		return memberService.getDataByGoogleUid(user.getAttribute("sub"))
				.filter(member -> !DISABLED.equals(member.getMemStatus()))
				.map(member -> {
					FrontSession.login(request, member);
					return new StatusMessage("GLY", "登入成功");
				})
				.orElseGet(() -> failure("登入失敗"));
	}

	private static StatusMessage login(Member member, HttpServletRequest request) {
		if (DISABLED.equals(member.getMemStatus())) {
			return failure("帳號未啟用");
		}
		if (DISABLED.equals(member.getMemVerificationStatus())) {
			return failure("信箱認證未通過");
		}
		FrontSession.login(request, member);
		return new StatusMessage("Y", "登入成功");
	}

	private static StatusMessage wrongPassword() {
		return failure("帳號或密碼輸入錯誤！");
	}

	private static StatusMessage failure(String message) {
		return new StatusMessage("N", message);
	}

}
