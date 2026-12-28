package com.holidaydessert.controller.admin;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.bind.annotation.SessionAttributes;

import com.holidaydessert.model.Employee;
import com.holidaydessert.service.DashboardService;
import com.holidaydessert.service.EmployeeService;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import static com.holidaydessert.utils.ControllerUtil.*;

@Slf4j
@Controller
@RequestMapping("/admin")
@SessionAttributes("employeeSession")
@Hidden
@RequiredArgsConstructor
public class IndexManagement {
	
	private final EmployeeService employeeService;
	
	private final DashboardService dashboardService;
	
	@RequestMapping(value = "/index", method = { RequestMethod.GET, RequestMethod.POST })
	public String index(Model model) {
		
		LocalDateTime now = LocalDateTime.now();
		int hour = now.getHour();
		model.addAttribute("greeting", hour < 11 ? "早安" : hour < 18 ? "午安" : "晚安");
		model.addAttribute("today", now.format(DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.TAIWAN)));
		model.addAttribute("updatedAt", now.format(DateTimeFormatter.ofPattern("HH:mm")));
		
		// 每個區塊各自查詢，單一區塊失敗不影響整個首頁
		model.addAttribute("revenue", safe("revenue", dashboardService::revenue, Collections.emptyMap()));
		model.addAttribute("orderStatus", safe("orderStatus", dashboardService::orderStatus, Collections.emptyList()));
		model.addAttribute("revenueTrend", safe("revenueTrend", dashboardService::revenueTrend, Collections.emptyList()));
		model.addAttribute("recentOrders", safe("recentOrders", dashboardService::recentOrders, Collections.emptyList()));
		model.addAttribute("topProducts", safe("topProducts", dashboardService::topProducts, Collections.emptyList()));
		model.addAttribute("members", safe("members", dashboardService::members, Collections.emptyMap()));
		model.addAttribute("content", safe("content", dashboardService::content, Collections.emptyMap()));
		model.addAttribute("schedules", safe("schedules", dashboardService::schedules, Collections.emptyList()));
		model.addAttribute("ticketSummary", safe("ticketSummary", dashboardService::ticketSummary, Collections.emptyMap()));
		model.addAttribute("ticketEvents", safe("ticketEvents", dashboardService::ticketEvents, Collections.emptyList()));
		model.addAttribute("system", safe("system", dashboardService::system, Collections.emptyMap()));
		model.addAttribute("recentActions", safe("recentActions", dashboardService::recentActions, Collections.emptyList()));
		
		return "admin/index";
	}
	

	@ResponseBody
	@PostMapping("/updateTheme")
	public void updateTheme(@SessionAttribute Employee employeeSession, @RequestParam(defaultValue = "") String empTheme, HttpSession session) {
		
		Employee employee = new Employee();
		employee.setEmpId(employeeSession.getEmpId()); // 只能改自己的主題
		employee.setEmpTheme(empTheme);
		employeeService.updateTheme(employee);
		
		employeeSession.setEmpTheme(empTheme);
		session.setAttribute("employeeSession", employeeSession);
	}
	
}
