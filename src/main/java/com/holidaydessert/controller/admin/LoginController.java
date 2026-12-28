package com.holidaydessert.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.holidaydessert.constant.AdminSession;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.EmployeeService;

import io.swagger.v3.oas.annotations.Hidden;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@RequestMapping("/admin")
@Hidden
@RequiredArgsConstructor
public class LoginController {
	
	private final EmployeeService employeeService;
	
	@GetMapping("/login")
    public String login(){
		return "admin/login";
    }
	
	@PostMapping("/doLogin")
	public String doLogin(HttpSession session,
		@RequestParam String empAccount,
		@RequestParam String empPassword, Model model,
		HttpServletRequest pRequest){
		String msg = "";
//		String ip = pRequest.getRemoteAddr();
		try {
			Employee employee = new Employee();
			employee.setEmpAccount(empAccount);
			employee.setEmpPassword(empPassword);
			
			Employee login = employeeService.login(employee);
			//檢查帳號密碼是否符合
			if(login.getEmpId() != null) {
				
				if("0".equals(login.getEmpStatus())) {
					msg = "此帳號已被停權！";
					model.addAttribute("msg", msg);
					return "admin/login";
				}
				pRequest.changeSessionId(); // 登入後換新的 session ID，避免登入前的 ID 被沿用
				session.setAttribute(AdminSession.EMPLOYEE, login);
				session.setMaxInactiveInterval(60* 60);
				model.addAttribute("PATH", "index");
				return "admin/toPath";
			//檢查最高管理者
			} else if("admin".equals(employee.getEmpAccount()) && "123456".equals(employee.getEmpPassword())) {
				employee.setEmpAccount("admin");
				employee.setEmpName("最高管理者");
				employee.setEmpLevel("0");
				employee.setEmpPicture("admin/upload/images/employee/user.jpg");
				pRequest.changeSessionId(); // 登入後換新的 session ID，避免登入前的 ID 被沿用
				session.setAttribute(AdminSession.EMPLOYEE, employee);
				session.setMaxInactiveInterval(60* 600);
				model.addAttribute("PATH", "index");
				return "admin/toPath";
			} else {
				msg = "帳號或密碼輸入錯誤！";
				model.addAttribute("msg", msg);
				return "admin/login";
			}
			
		} catch(Exception ex) {
			log.error("處理失敗", ex);
		}
		return "admin/login";
    }
	
	@GetMapping("/logout")
	public String logout(HttpSession session){
		
		if(session.getAttribute(AdminSession.EMPLOYEE) != null){
			session.removeAttribute(AdminSession.EMPLOYEE);
		}
		
		return "admin/login";
	}
	
}
