package com.holidaydessert.service;

import static com.holidaydessert.constant.BuildPath.WEB_PATH;
import static com.holidaydessert.constant.CommonConstant.HTML_TITLE;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;

import com.holidaydessert.dto.RegisterForm;
import com.holidaydessert.dto.StatusMessage;
import com.holidaydessert.model.Member;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** 會員註冊與信箱驗證。STATUS：T 成功、F 失敗、RS 已重寄驗證信 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationService {

	private static final String UNVERIFIED = "0";
	private static final String VERIFIED = "1";

	private final MemberService memberService;

	private final CommonService commonService;

	public StatusMessage register(RegisterForm form) {
		try {
			if (memberService.findByEmail(form.memEmail()).isPresent()) {
				return new StatusMessage("F", "請勿重複註冊");
			}
			String code = commonService.generateEncryptedToken(form.memEmail());
			memberService.register(newMember(form, code));
			sendVerificationMail(form.memEmail(), code);
			return new StatusMessage("T", "恭喜你成功註冊為假日甜點會員");
		} catch (Exception e) {
			log.error("註冊失敗", e);
			return new StatusMessage("F", "註冊失敗，請稍後再試");
		}
	}

	public StatusMessage checkEmail(String email) {
		return memberService.findByEmail(email).isPresent()
				? new StatusMessage("F", "此email已經註冊,請選擇其他email")
				: new StatusMessage("T", "此email可以使用");
	}

	public StatusMessage resendVerificationMail(String email) {
		try {
			Member member = memberService.findByEmail(email).orElseThrow();
			if (isVerified(member)) {
				return new StatusMessage("T", "信箱已驗證過");
			}
			String code = commonService.generateEncryptedToken(email);
			member.setMemVerificationCode(hash(code));
			memberService.updateVerification(member);
			if (!sendVerificationMail(email, code)) {
				return new StatusMessage("F", "驗證信寄出異常");
			}
			return new StatusMessage("RS", "驗證信已寄出");
		} catch (Exception e) {
			log.error("重寄驗證信失敗", e);
			return new StatusMessage("F", "驗證信寄出異常");
		}
	}

	/** 驗證碼不正確、過期或找不到會員時丟出例外 */
	public void verify(String code) throws GeneralSecurityException {
		Member member = memberService.findByEmail(commonService.decryptToken(code)).orElseThrow();
		// 驗證會同時啟用帳號，只處理還沒驗證的會員，避免被停權的人用舊連結自行解除停權
		if (!isVerified(member)) {
			memberService.verificationEmail(member);
		}
	}

	private static Member newMember(RegisterForm form, String code) {
		return Member.builder()
				.memName(form.memName())
				.memPhone(form.memPhone())
				.memEmail(form.memEmail())
				.memAccount(form.memEmail())
				.memPassword(form.memPassword())
				.memVerificationStatus(UNVERIFIED)
				.memVerificationCode(hash(code))
				.build();
	}

	private static boolean isVerified(Member member) {
		return VERIFIED.equals(member.getMemVerificationStatus());
	}

	/** 資料庫只留驗證碼的雜湊值，長度固定，資料外洩時也不能拿來驗證 */
	private static String hash(String code) {
		return DigestUtils.sha256Hex(code);
	}

	private boolean sendVerificationMail(String email, String code) throws IOException {
		String content = "<div>歡迎您註冊假日甜點</div><br><br>"
				+ "<div>請點擊下列網址以驗證Email信箱:</div><br>" + WEB_PATH
				+ "member/verificationEmail?code=" + URLEncoder.encode(code, StandardCharsets.UTF_8);
		return commonService.sendGmail(email, HTML_TITLE + "-帳戶電子郵件驗證", content);
	}

}
