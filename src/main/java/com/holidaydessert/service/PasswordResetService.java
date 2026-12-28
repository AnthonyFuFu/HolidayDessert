package com.holidaydessert.service;

import static com.holidaydessert.constant.BuildPath.FRONT_MEMBER_RESET_PASSWORD_HTML;
import static com.holidaydessert.constant.BuildPath.WEB_PATH;
import static com.holidaydessert.constant.CommonConstant.HTML_TITLE;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;

import com.holidaydessert.dto.StatusMessage;
import com.holidaydessert.model.Member;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 忘記密碼：寄出重設連結，再用連結中的驗證碼設定新密碼。STATUS：T 成功、F 失敗。
 * 驗證碼內含目前密碼的雜湊值，密碼改過之後就對不上，所以每個連結只能用一次，也不需要另外存資料庫。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

	private static final String PURPOSE = "password-reset";
	private static final Duration LIFETIME = Duration.ofMinutes(30);
	private static final int FINGERPRINT_LENGTH = 64;
	/** 規則與會員中心的修改密碼相同 */
	private static final String PASSWORD_RULE = "[\\x21-\\x7e]{6,20}";

	private final MemberService memberService;

	private final CommonService commonService;

	/** 不論信箱有沒有註冊都回傳同樣的訊息，避免被用來查詢誰是會員 */
	public StatusMessage sendResetMail(String email) {
		try {
			Optional<Member> member = memberService.findByEmail(email);
			if (member.isPresent() && !sendMail(member.get())) {
				return new StatusMessage("F", "信件寄送失敗，請稍後再試");
			}
			return new StatusMessage("T", "如果這個信箱是會員，重設密碼的信已經寄出，請在 30 分鐘內完成設定");
		} catch (Exception e) {
			log.error("寄送重設密碼信失敗", e);
			return new StatusMessage("F", "信件寄送失敗，請稍後再試");
		}
	}

	public StatusMessage reset(String code, String password) {
		if (password == null || !password.matches(PASSWORD_RULE)) {
			return new StatusMessage("F", "新密碼請使用 6 到 20 個英文、數字或符號");
		}
		Optional<Member> member = findByCode(code);
		if (member.isEmpty()) {
			return new StatusMessage("F", "連結已失效，請重新申請忘記密碼");
		}
		member.get().setMemPassword(password);
		memberService.updatePassword(member.get());
		return new StatusMessage("T", "密碼已更新，請使用新密碼登入");
	}

	/** 驗證碼不正確、過期或已經用過時為空值 */
	private Optional<Member> findByCode(String code) {
		try {
			String text = commonService.decryptToken(code, PURPOSE);
			String fingerprint = text.substring(0, FINGERPRINT_LENGTH);
			return memberService.findByEmail(text.substring(FINGERPRINT_LENGTH)).filter(member -> fingerprint.equals(fingerprint(member)));
		} catch (GeneralSecurityException | RuntimeException e) {
			log.warn("重設密碼的驗證碼無效：{}", e.getMessage());
			return Optional.empty();
		}
	}

	private boolean sendMail(Member member) throws GeneralSecurityException, IOException {
		String code = commonService.generateEncryptedToken(fingerprint(member) + member.getMemEmail(), PURPOSE, LIFETIME);
		String content = "<div>我們收到您重設假日甜點會員密碼的申請。</div><br>"
				+ "<div>請在 30 分鐘內點擊下列網址設定新密碼：</div><br>"
				+ WEB_PATH + FRONT_MEMBER_RESET_PASSWORD_HTML.substring(1) + "?code=" + code
				+ "<br><br><div>如果不是您本人申請，請忽略這封信，您的密碼不會改變。</div>";
		return commonService.sendGmail(member.getMemEmail(), HTML_TITLE + "-重設會員密碼", content);
	}

	private static String fingerprint(Member member) {
		return DigestUtils.sha256Hex(member.getMemId() + ":" + Objects.toString(member.getMemPassword(), ""));
	}

}
