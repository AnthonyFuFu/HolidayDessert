package com.holidaydessert.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import com.holidaydessert.model.Member;
import com.holidaydessert.service.CommonService;
import com.holidaydessert.service.MemberService;
import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.constant.CommonConstant.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

@Slf4j
@RestController
@RequestMapping("/member")
@Tag(name = "會員")
public class MemberController {

	/** 資料庫只留驗證碼的雜湊值，長度固定，資料外洩時也不能拿來驗證 */
	private static String verificationHash(String code) {
		return DigestUtils.sha256Hex(code);
	}

	private String getEmailContents(String code) {
		return "<div>歡迎您註冊假日甜點</div><br><br>"
			 + "<div>請點擊下列網址以驗證Email信箱:</div><br>" + WEB_PATH
			 + "member/verificationEmail?code=" + code;
	}
	
	/** 註冊時只接受這些欄位；會員 ID、狀態、Google 帳號等不能由前端指定 */
	public record RegisterForm(String memName, String memPhone, String memEmail, String memPassword) {
	}

	public record EmailForm(String memEmail) {
	}

	@Autowired
	private MemberService memberService;
	
	@Autowired
	private CommonService commonService;

	@PostMapping(value = "/register")
	@Operation(summary = "註冊", description = "註冊會員資料")
	public ResponseEntity<?> register(@Parameter(name = "Member", description = "會員", required = true) @RequestBody RegisterForm form) {
		Map<String, Object> responseMap = new HashMap<>();
		try{
			Member member = Member.builder().memName(form.memName()).memPhone(form.memPhone()).memEmail(form.memEmail()).memPassword(form.memPassword()).build();
	        String content = commonService.generateEncryptedToken(member.getMemEmail());
			String contents = getEmailContents(URLEncoder.encode(content, StandardCharsets.UTF_8));
			Member user = memberService.getCheckMemberEmail(member);
			
			if(user == null) {
				member.setMemAccount(member.getMemEmail());
				member.setMemVerificationStatus("0");
				member.setMemVerificationCode(verificationHash(content));
				memberService.register(member);
				//測試拿掉，上正式要打開
				commonService.sendGmail(member.getMemEmail(), HTML_TITLE+"-帳戶電子郵件驗證", contents);
				responseMap.put("STATUS", "T");
				responseMap.put("MSG", "恭喜你成功註冊為假日甜點會員");
			} else {
				responseMap.put("STATUS", "F");
				responseMap.put("MSG", "請勿重複註冊");
			}
			
		} catch (Exception e) {
			log.error("處理失敗", e);
		}
        return ResponseEntity.ok(responseMap);
	}

	@PostMapping(value = "/checkMemberAccountEmail")
	@Operation(summary = "驗證信箱是否重複使用", description = "驗證信箱是否重複使用")
	public ResponseEntity<?> checkMemberAccountEmail(
			@Parameter(name = "Member", description = "會員", required = true) @RequestBody EmailForm form) {
		Map<String, Object> responseMap = new HashMap<>();
		Member checkMemberEmail = memberService.getCheckMemberEmail(Member.builder().memEmail(form.memEmail()).build());
		if (checkMemberEmail == null) {
			responseMap.put("STATUS", "T");
			responseMap.put("MSG", "此email可以使用");
		} else {
			responseMap.put("STATUS", "F");
			responseMap.put("MSG", "此email已經註冊,請選擇其他email");
		}
		return ResponseEntity.ok(responseMap);
	}
	
	@PostMapping(value = "/reSendEmail")
	@Operation(summary = "重寄驗證信", description = "重寄註冊驗證信")
	public ResponseEntity<?> reSendEmail(
			@Parameter(name = "Member", description = "會員", required = true) @RequestBody EmailForm form) {
		Map<String, Object> responseMap = new HashMap<>();
		try {
			Member member = memberService.getCheckMemberEmail(Member.builder().memEmail(form.memEmail()).build());
	        String content = commonService.generateEncryptedToken(member.getMemEmail());
			String contents = getEmailContents(URLEncoder.encode(content, StandardCharsets.UTF_8));
			
			if (member != null) {
				if ("1".equals(member.getMemVerificationStatus())) {
					responseMap.put("STATUS", "T");
					responseMap.put("MSG", "信箱已驗證過");
				} else {
					member.setMemVerificationCode(verificationHash(content));
					// 測試拿掉，上正式要打開
					commonService.sendGmail(member.getMemEmail(), HTML_TITLE + "-帳戶電子郵件驗證", contents);
					memberService.updateVerification(member);
					responseMap.put("STATUS", "RS");
					responseMap.put("MSG", "驗證信已寄出");
				}
			}
		} catch (Exception e) {
			responseMap.put("STATUS", "F");
			responseMap.put("MSG", "驗證信寄出異常");
			log.error("處理失敗", e);
		}
		return ResponseEntity.ok(responseMap);
	}

	@GetMapping(value = "/verificationEmail")
	@Operation(summary = "信箱驗證", description = "註冊信箱驗證連結")
	public RedirectView verificationEmail(
	        @Parameter(name = "code", description = "驗證碼", required = true)
	        @RequestParam(required = true) String code) throws NullPointerException {
    	RedirectView redirectView = new RedirectView();
		try {
			String content = commonService.decryptToken(code);
			Member member = memberService.getCheckMemberEmail(Member.builder().memEmail(content).build());
			// 驗證會同時啟用帳號，只處理還沒驗證的會員，避免被停權的人用舊連結自行解除停權
			if (!"1".equals(member.getMemVerificationStatus())) {
				memberService.verificationEmail(member);
			}
	    	redirectView.setUrl(FRONT_MEMBER_VERIFICATION_SUCCESS_HTML); // 設置要跳轉的URL
			
		} catch (Exception e) {
	    	redirectView.setUrl(FRONT_MEMBER_VERIFICATION_HTML); // 設置要跳轉的URL
		}
    	return redirectView;
	}

}
