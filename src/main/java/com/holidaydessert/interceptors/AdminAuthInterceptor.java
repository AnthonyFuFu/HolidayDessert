package com.holidaydessert.interceptors;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Authority;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.AuthorityService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

/**
 * 後台統一檢查：一定要登入，而且要有該功能的權限。
 * 集中在這裡檢查，新增後台網址時就不會漏掉。
 */
@RequiredArgsConstructor
public class AdminAuthInterceptor implements HandlerInterceptor {

	private static final Set<String> PUBLIC_PATHS = Set.of("/admin/login", "/admin/doLogin", "/admin/logout");

	/** 後台功能，對應 emp_function.FUNC_LINK 的 /admin/{功能}/list */
	private static final Set<String> FUNCTIONS = Set.of("company", "employee", "calendar", "member", "order", "product", "promotion", "coupon", "news", "ticket");

	private final AuthorityService authorityService;
	private final ObjectMapper objectMapper;

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
		String path = request.getServletPath();
		// 圖片、js、css 等靜態檔案不需要登入
		if (!(handler instanceof HandlerMethod) || PUBLIC_PATHS.contains(path)) {
			return true;
		}
		HttpSession session = request.getSession(false);
		if (session == null || !(session.getAttribute("employeeSession") instanceof Employee employee)) {
			return reject(request, response, ApiReturnObject.unauthorized("登入已過期，請重新登入"), HttpServletResponse.SC_UNAUTHORIZED, "/admin/login");
		}
		if (!allowed(employee, path)) {
			return reject(request, response, ApiReturnObject.forbidden("您沒有這項功能的權限"), HttpServletResponse.SC_FORBIDDEN, "/admin/index");
		}
		return true;
	}

	private boolean allowed(Employee employee, String path) {
		String[] parts = path.split("/"); // ["", "admin", 功能, ...]
		String function = parts.length > 2 ? parts[2] : "";
		// 內建的最高管理者不在員工資料裡，沒有權限紀錄，視為擁有全部功能
		if (!FUNCTIONS.contains(function) || employee.getEmpId() == null) {
			return true;
		}
		Authority authority = new Authority();
		authority.setEmpId(employee.getEmpId());
		List<Map<String, Object>> authorities = authorityService.list(authority);
		String link = "/admin/" + function + "/list";
		return authorities != null && authorities.stream().anyMatch(row -> link.equals(row.get("FUNC_LINK")));
	}

	/** 開啟頁面時導向指定網址；程式呼叫的 API 回傳狀態碼與 JSON */
	private boolean reject(HttpServletRequest request, HttpServletResponse response, ApiReturnObject body, int status, String page) throws IOException {
		String accept = request.getHeader("Accept");
		boolean opensPage = accept != null && accept.contains(MediaType.TEXT_HTML_VALUE) && request.getHeader("X-Requested-With") == null;
		if (opensPage) {
			response.sendRedirect(request.getContextPath() + page);
		} else {
			response.setStatus(status);
			response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
			response.getWriter().write(objectMapper.writeValueAsString(body));
		}
		return false;
	}

}
