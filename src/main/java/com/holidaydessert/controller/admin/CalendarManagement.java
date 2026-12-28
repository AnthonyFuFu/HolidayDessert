package com.holidaydessert.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.holidaydessert.constant.AdminSession;
import com.holidaydessert.dto.LeaveReview;
import com.holidaydessert.dto.ScheduleForm;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.FullcalendarService;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** 排班行事曆：行程的查詢、新增、修改、刪除，以及假單審核 */
@Controller
@RequestMapping("/admin/calendar")
@Hidden
@RequiredArgsConstructor
public class CalendarManagement {

	private final FullcalendarService fullcalendarService;

	@GetMapping("/list")
	public String list(HttpServletRequest request, Model model) {
		Employee employee = AdminSession.requireEmployee(request);
		model.addAttribute("employees", fullcalendarService.employees(employee));
		model.addAttribute("reviewer", fullcalendarService.isReviewer(employee));
		return "admin/calendar/list";
	}

	@ResponseBody
	@GetMapping("/events")
	public ApiReturnObject events(HttpServletRequest request) {
		return ApiReturnObject.success("取得成功", fullcalendarService.events(AdminSession.requireEmployee(request)));
	}

	@ResponseBody
	@PostMapping("/events")
	public ApiReturnObject create(HttpServletRequest request, @Valid @RequestBody ScheduleForm form) {
		fullcalendarService.create(AdminSession.requireEmployee(request), form);
		return ApiReturnObject.success("已新增", null);
	}

	@ResponseBody
	@PutMapping("/events/{id}")
	public ApiReturnObject update(HttpServletRequest request, @PathVariable Integer id, @Valid @RequestBody ScheduleForm form) {
		fullcalendarService.update(AdminSession.requireEmployee(request), id, form);
		return ApiReturnObject.success("已更新", null);
	}

	@ResponseBody
	@DeleteMapping("/events/{id}")
	public ApiReturnObject delete(HttpServletRequest request, @PathVariable Integer id) {
		fullcalendarService.delete(AdminSession.requireEmployee(request), id);
		return ApiReturnObject.success("已刪除", null);
	}

	@ResponseBody
	@PostMapping("/events/{id}/review")
	public ApiReturnObject review(HttpServletRequest request, @PathVariable Integer id, @RequestBody LeaveReview review) {
		fullcalendarService.review(AdminSession.requireEmployee(request), id, review.approved());
		return ApiReturnObject.success(review.approved() ? "已准假" : "已改為不准假", null);
	}

}
