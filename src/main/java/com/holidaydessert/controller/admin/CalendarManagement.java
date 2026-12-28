package com.holidaydessert.controller.admin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.bind.annotation.SessionAttributes;

import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Fullcalendar;
import com.holidaydessert.service.FullcalendarService;

import io.swagger.v3.oas.annotations.Hidden;

import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.utils.ControllerUtil.*;

@Slf4j
@Controller
@RequestMapping("/admin/calendar")
@SessionAttributes("employeeSession")
@Hidden
public class CalendarManagement {
	
	@Autowired
	private FullcalendarService fullcalendarService;
	
	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list(@SessionAttribute Employee employeeSession, Model model, HttpServletRequest pRequest, HttpServletResponse pResponse) throws Exception {
		
		return "admin/calendar/list";
	}

	@ResponseBody
	@GetMapping("/listFullcalendar")
	public List<Map<String, Object>>listFullcalendar(@RequestParam(value = "EMP_ID", required = true) String empId) throws Exception {
		
		Fullcalendar fullcalendarData = new Fullcalendar();
		Employee employee = new Employee();
		employee.setEmpId(empId);
		fullcalendarData.setEmployee(employee);
		
		List<Map<String, Object>> fullcalendarList = fullcalendarService.list(fullcalendarData);
		
		if (fullcalendarList == null) {
			fullcalendarList = new ArrayList<Map<String, Object>>();
		}
	    return fullcalendarList;
	}

	@ResponseBody
	@GetMapping("/getManagedEmployees")
	public List<Map<String, Object>>getManagedEmployees(@RequestParam(value = "EMP_ID", required = true) String empId) throws Exception {
		log.info("empId:"+empId);
		Fullcalendar fullcalendarData = new Fullcalendar();
		Employee employee = new Employee();
		employee.setEmpManagerId(empId);
		fullcalendarData.setEmployee(employee);
		
		List<Map<String, Object>> getManagedEmpList = fullcalendarService.getManagedEmployees(fullcalendarData);

		log.info("getManagedEmpList:"+getManagedEmpList);
		if (getManagedEmpList == null) {
			getManagedEmpList = new ArrayList<Map<String, Object>>();
		}
	    return getManagedEmpList;
	}

	@PostMapping(value = "/calendarAddSubmit")
	public String calendarAddSubmit(
			@RequestParam(required = true) String title,
			@RequestParam(required = true) String start,
			@RequestParam(required = true) String end,
			@RequestParam(required = true) String empId,
			Model model) {

		Fullcalendar fullcalendarData = new Fullcalendar();
		fullcalendarData.setTitle(title);
		fullcalendarData.setStart(start);
		fullcalendarData.setEnd(end);
		fullcalendarData.setAllDay("0");
		fullcalendarData.setBackgroundColor("#808080");
		fullcalendarData.setBorderColor("#808080");
		if (fullcalendarData.getEmployee() == null) {
		    fullcalendarData.setEmployee(new Employee());
		}
		fullcalendarData.getEmployee().setEmpId(empId);

		return addSubmit(model, ADMIN_CALENDAR_LIST, () -> fullcalendarService.add(fullcalendarData));
	}
	
	@ResponseBody
	@PostMapping("/approve")
	public Map<String, String> approve(
	        @SessionAttribute Employee employeeSession,
	        @RequestParam(required = true) String id) {
	    Map<String, String> response = new HashMap<>();
	    // 只有該員工的直屬主管可以審核
	    if (!fullcalendarService.isManagerOfEvent(id, employeeSession.getEmpId())) {
	        response.put("status", "error");
	        response.put("message", "只有直屬主管可以審核此假單");
	        return response;
	    }
	    try {
	        Fullcalendar fullcalendarData = new Fullcalendar();
	        fullcalendarData.setId(id);
	        fullcalendarData.setIsApproved("1");
	        fullcalendarData.setBackgroundColor("#32CD32");
	        fullcalendarData.setBorderColor("#32CD32");
	        fullcalendarService.update(fullcalendarData);

	        response.put("status", "success");
	        response.put("message", "准假成功");
	    } catch (Exception e) {
	        log.error("處理失敗", e);
	        response.put("status", "error");
	        response.put("message", "審核失敗：" + e.getMessage());
	    }
	    return response;
	}
	
	@ResponseBody
	@PostMapping("/notApprove")
	public Map<String, String> notApprove(
	        @SessionAttribute Employee employeeSession,
	        @RequestParam(required = true) String id) {
	    Map<String, String> response = new HashMap<>();
	    // 只有該員工的直屬主管可以審核
	    if (!fullcalendarService.isManagerOfEvent(id, employeeSession.getEmpId())) {
	        response.put("status", "error");
	        response.put("message", "只有直屬主管可以審核此假單");
	        return response;
	    }
		try {
			Fullcalendar fullcalendarData = new Fullcalendar();
			fullcalendarData.setId(id);
			fullcalendarData.setIsApproved("0");
			fullcalendarData.setBackgroundColor("#f56954");
			fullcalendarData.setBorderColor("#f56954");
			fullcalendarService.update(fullcalendarData);
			
	        response.put("status", "success");
	        response.put("message", "更新為不准假");
		} catch (Exception e) {
	        log.error("處理失敗", e);
	        response.put("status", "error");
	        response.put("message", "審核失敗：" + e.getMessage());
	    }
	    return response;
	}
	
}
