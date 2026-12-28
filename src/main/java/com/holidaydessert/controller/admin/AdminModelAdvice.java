package com.holidaydessert.controller.admin;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.holidaydessert.constant.AdminSession;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.AuthorityService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** 後台每個頁面都會用到的資料：登入的員工，以及左側選單可以使用的功能 */
@ControllerAdvice(basePackages = "com.holidaydessert.controller.admin")
@RequiredArgsConstructor
public class AdminModelAdvice {

	private final AuthorityService authorityService;

	@ModelAttribute
	public void addLoginEmployee(Model model, HttpServletRequest request) {
		Employee employee = AdminSession.employee(request);
		// 尚未登入時，不查詢權限
		if (employee == null) {
			return;
		}
		model.addAttribute(AdminSession.EMPLOYEE, employee);
		model.addAttribute("authorityList", authorityService.functions(employee));
	}

}
