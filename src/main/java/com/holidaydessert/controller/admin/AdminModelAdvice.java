package com.holidaydessert.controller.admin;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.holidaydessert.model.Employee;
import com.holidaydessert.service.AuthorityService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@ControllerAdvice(basePackages = "com.holidaydessert.controller.admin")
@RequiredArgsConstructor
public class AdminModelAdvice {

	private final AuthorityService authorityService;
	
    @ModelAttribute
    public void addAuthorityList(Model model, HttpSession session) {
        Object employee = session.getAttribute("employeeSession");
        // 尚未登入或 Session 不存在時，不查詢權限
        if (!(employee instanceof Employee employeeSession)) {
            return;
        }
        model.addAttribute("authorityList", authorityService.functions(employeeSession));
    }
}
