package com.holidaydessert.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.model.Member;
import com.holidaydessert.service.MemberService;
import com.holidaydessert.utils.CommonUtil;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Hidden;

@Slf4j
@RestController
@RequestMapping("/front")
@Tag(name = "登入登出")
public class FrontLoginController {
	
	public record LoginForm(String memEmail, String memPassword) {
	}

	@Autowired
	private MemberService memberService;
	
	@PostMapping(value = "/login")
	@Operation(summary = "登入", description = "登入獲取會員資料")
    public ResponseEntity<?> login(@Parameter(name = "Member", description = "會員", required = true) @RequestBody LoginForm form, HttpServletRequest request) {
    	Map<String, Object> responseMap = new HashMap<>();
        try {
            // 用 Google 註冊的會員沒有密碼，不能用空白密碼登入
            boolean hasPassword = form.memPassword() != null && !form.memPassword().isBlank();
            Member login = hasPassword ? memberService.login(Member.builder().memEmail(form.memEmail()).memPassword(form.memPassword()).build()) : null;
            // 檢查帳號密碼是否符合
            if (login != null && login.getMemEmail() != null) {
                if ("0".equals(login.getMemStatus())) {
                    responseMap.put("STATUS", "N");
                    responseMap.put("MSG", "帳號未啟用");
                } else if ("0".equals(login.getMemVerificationStatus())) {
                    responseMap.put("STATUS", "N");
                    responseMap.put("MSG", "信箱認證未通過");
                } else {
                    responseMap.put("STATUS", "Y");
                    responseMap.put("MSG", "登入成功");
                    FrontSession.login(request, login);
                }
            } else {
                responseMap.put("STATUS", "N");
                responseMap.put("MSG", "帳號或密碼輸入錯誤！");
            }
        } catch (Exception ex) {
            log.error("處理失敗", ex);
            responseMap.put("STATUS", "N");
            responseMap.put("MSG", "伺服器錯誤");
        }
        return ResponseEntity.ok(responseMap);
    }

    @Hidden
    @PostMapping(value = "/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
    	Map<String, Object> responseMap = new HashMap<>();
        try {
            // 清除 Spring Security session（含 OAuth2 登入狀態）
            SecurityContextHolder.clearContext();
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
        	responseMap.put("STATUS", "Y");
        	responseMap.put("MSG", "登出成功");
        } catch (Exception ex) {
            log.error("處理失敗", ex);
            responseMap.put("STATUS", "N");
            responseMap.put("MSG", "伺服器錯誤");
        }
        return ResponseEntity.ok(responseMap);
    }

    @Hidden
	@RequestMapping(value = "/google/login", method = { RequestMethod.GET, RequestMethod.POST })
	public ResponseEntity<?> googleLogin(HttpServletRequest pRequest, HttpServletResponse pResponse, Authentication authentication) {
		Map<String, Object> responseMap = new HashMap<>();

		if (authentication != null) {
			// 獲取google已驗證用戶的Principal
			Object principal = authentication.getPrincipal();
			String ip = CommonUtil.getRemoteHost(pRequest);
			log.info(ip);
			// 獲取google用戶的屬性
			if (principal instanceof OAuth2User) {
				OAuth2User oAuth2User = (OAuth2User) principal;
				String oAuth2UserSub = (String) oAuth2User.getAttribute("sub");
				Optional<Member> optional = memberService.getDataByGoogleUid(oAuth2UserSub);
				Member memberAccountData = optional.orElse(null);
				// 專案已有帳號
				try {
					if (memberAccountData != null && !"0".equals(memberAccountData.getMemStatus())) {
						// session登錄
						responseMap.put("STATUS", "GLY");
						responseMap.put("MSG", "登入成功");
						FrontSession.login(pRequest, memberAccountData);
					} else {
						responseMap.put("STATUS", "N");
						responseMap.put("MSG", "登入失敗");
					}
				} catch (Exception ex) {
					log.error("處理失敗", ex);
				}
			}
		} else {
			responseMap.put("STATUS", "GLN");
		}
		return ResponseEntity.ok(responseMap);
	}
    
}
