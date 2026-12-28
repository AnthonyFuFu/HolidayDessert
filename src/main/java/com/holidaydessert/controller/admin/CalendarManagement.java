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
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.bind.annotation.SessionAttributes;

import com.holidaydessert.dto.LeaveReview;
import com.holidaydessert.dto.ScheduleForm;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.FullcalendarService;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** 排班行事曆：行程的查詢、新增、修改、刪除，以及假單審核 */
@Controller
@RequestMapping("/admin/calendar")
@SessionAttributes("employeeSession")
@Hidden
@RequiredArgsConstructor
public class CalendarManagement {

	private final FullcalendarService fullcalendarService;

	@GetMapping("/list")
	public String list(@SessionAttribute Employee employeeSession, Model model) {
		model.addAttribute("employees", fullcalendarService.employees(employeeSession));
		model.addAttribute("reviewer", fullcalendarService.isReviewer(employeeSession));
		return "admin/calendar/list";
	}

	@ResponseBody
	@GetMapping("/events")
	public ApiReturnObject events(@SessionAttribute Employee employeeSession) {
		return ApiReturnObject.success("取得成功", fullcalendarService.events(employeeSession));
	}

	@ResponseBody
	@PostMapping("/events")
	public ApiReturnObject create(@SessionAttribute Employee employeeSession, @Valid @RequestBody ScheduleForm form) {
		fullcalendarService.create(employeeSession, form);
		return ApiReturnObject.success("已新增", null);
	}

	@ResponseBody
	@PutMapping("/events/{id}")
	public ApiReturnObject update(@SessionAttribute Employee employeeSession, @PathVariable Integer id, @Valid @RequestBody ScheduleForm form) {
		fullcalendarService.update(employeeSession, id, form);
		return ApiReturnObject.success("已更新", null);
	}

	@ResponseBody
	@DeleteMapping("/events/{id}")
	public ApiReturnObject delete(@SessionAttribute Employee employeeSession, @PathVariable Integer id) {
		fullcalendarService.delete(employeeSession, id);
		return ApiReturnObject.success("已刪除", null);
	}

	@ResponseBody
	@PostMapping("/events/{id}/review")
	public ApiReturnObject review(@SessionAttribute Employee employeeSession, @PathVariable Integer id, @RequestBody LeaveReview review) {
		fullcalendarService.review(employeeSession, id, review.approved());
		return ApiReturnObject.success(review.approved() ? "已准假" : "已改為不准假", null);
	}

}
