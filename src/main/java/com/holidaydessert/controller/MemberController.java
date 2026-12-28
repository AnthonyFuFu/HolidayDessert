package com.holidaydessert.controller;

import static com.holidaydessert.constant.BuildPath.FRONT_MEMBER_VERIFICATION_HTML;
import static com.holidaydessert.constant.BuildPath.FRONT_MEMBER_VERIFICATION_SUCCESS_HTML;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import com.holidaydessert.dto.EmailForm;
import com.holidaydessert.dto.PasswordReset;
import com.holidaydessert.dto.RegisterForm;
import com.holidaydessert.dto.StatusMessage;
import com.holidaydessert.service.PasswordResetService;
import com.holidaydessert.service.RegistrationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/member")
@Tag(name = "會員")
@RequiredArgsConstructor
public class MemberController {

	private final RegistrationService registrationService;

	private final PasswordResetService passwordResetService;

	@PostMapping("/register")
	@Operation(summary = "註冊", description = "註冊會員資料")
	public StatusMessage register(@RequestBody RegisterForm form) {
		return registrationService.register(form);
	}

	@PostMapping("/checkMemberAccountEmail")
	@Operation(summary = "驗證信箱是否重複使用", description = "驗證信箱是否重複使用")
	public StatusMessage checkMemberAccountEmail(@RequestBody EmailForm form) {
		return registrationService.checkEmail(form.memEmail());
	}

	@PostMapping("/reSendEmail")
	@Operation(summary = "重寄驗證信", description = "重寄註冊驗證信")
	public StatusMessage reSendEmail(@RequestBody EmailForm form) {
		return registrationService.resendVerificationMail(form.memEmail());
	}

	@PostMapping("/forgetPassword")
	@Operation(summary = "忘記密碼", description = "寄出重設密碼的連結，30 分鐘內有效")
	public StatusMessage forgetPassword(@RequestBody EmailForm form) {
		return passwordResetService.sendResetMail(form.memEmail());
	}

	@PostMapping("/resetPassword")
	@Operation(summary = "重設密碼", description = "用信件連結中的驗證碼設定新密碼，每個連結只能使用一次")
	public StatusMessage resetPassword(@RequestBody PasswordReset form) {
		return passwordResetService.reset(form.code(), form.password());
	}

	@GetMapping("/verificationEmail")
	@Operation(summary = "信箱驗證", description = "註冊信箱驗證連結，完成後導向結果頁")
	public RedirectView verificationEmail(@RequestParam String code) {
		try {
			registrationService.verify(code);
			return new RedirectView(FRONT_MEMBER_VERIFICATION_SUCCESS_HTML);
		} catch (Exception e) {
			log.warn("信箱驗證失敗：{}", e.getMessage());
			return new RedirectView(FRONT_MEMBER_VERIFICATION_HTML);
		}
	}

}
