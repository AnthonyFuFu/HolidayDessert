package com.holidaydessert.constant;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.ShopException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** 後台員工的登入狀態 */
public final class AdminSession {

	public static final String EMPLOYEE = "employeeSession";

	private AdminSession() {
	}

	/** 登入中的員工，未登入時為 null */
	public static Employee employee(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session == null ? null : (Employee) session.getAttribute(EMPLOYEE);
	}

	/** 登入中的員工，未登入時丟出 401 */
	public static Employee requireEmployee(HttpServletRequest request) {
		Employee employee = employee(request);
		if (employee == null) {
			throw new ShopException(ApiReturnObject.UNAUTHORIZED, "登入已過期，請重新登入");
		}
		return employee;
	}

}
