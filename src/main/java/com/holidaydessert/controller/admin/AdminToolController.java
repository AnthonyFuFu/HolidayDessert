package com.holidaydessert.controller.admin;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.holidaydessert.constant.AdminSession;
import com.holidaydessert.dto.EmployeeProfile;
import com.holidaydessert.dto.PasswordChange;
import com.holidaydessert.dto.SettingChange;
import com.holidaydessert.dto.StatusChange;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.AdminToolService;
import com.holidaydessert.service.ChatRoomService;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** 後台的提醒、搜尋、設定與個人資料，以及訂單、會員、留言的處理。除了個人資料頁，都回傳 JSON */
@Controller
@RequestMapping("/admin")
@Hidden
@RequiredArgsConstructor
public class AdminToolController {

	private final AdminToolService adminToolService;

	private final ChatRoomService chatRoomService;

	@GetMapping("/profile")
	public String profile(HttpServletRequest request) {
		// 最高管理者的內建帳號不在員工資料裡，沒有個人資料可以修改
		if (AdminSession.requireEmployee(request).getEmpId() == null) {
			return "redirect:/admin/index";
		}
		return "admin/profile";
	}

	@ResponseBody
	@GetMapping("/notifications")
	public ApiReturnObject notifications(HttpServletRequest request) {
		return ok(adminToolService.notifications(AdminSession.requireEmployee(request)));
	}

	@ResponseBody
	@GetMapping("/search")
	public ApiReturnObject search(@RequestParam String q, HttpServletRequest request) {
		return ok(adminToolService.search(AdminSession.requireEmployee(request), q));
	}

	@ResponseBody
	@GetMapping("/settings")
	public ApiReturnObject settings(HttpServletRequest request) {
		return ok(adminToolService.settings(AdminSession.requireEmployee(request)));
	}

	@ResponseBody
	@PostMapping("/settings")
	public ApiReturnObject updateSetting(@RequestBody SettingChange setting, HttpServletRequest request) {
		adminToolService.updateSetting(AdminSession.requireEmployee(request), setting.name(), setting.value());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/profile")
	public ApiReturnObject updateProfile(@RequestBody EmployeeProfile form, HttpServletRequest request) {
		adminToolService.updateProfile(AdminSession.requireEmployee(request), form.name(), form.phone(), form.email());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/password")
	public ApiReturnObject updatePassword(@RequestBody PasswordChange form, HttpServletRequest request) {
		adminToolService.updatePassword(AdminSession.requireEmployee(request), form.current(), form.password());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/chat/read")
	public ApiReturnObject readChat(@RequestBody StatusChange change, HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.MEMBER);
		chatRoomService.markRead(change.id());
		return ok(null);
	}

	@ResponseBody
	@GetMapping("/order/data")
	public ApiReturnObject order(@RequestParam Integer id, HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.ORDER);
		return ok(adminToolService.order(id));
	}

	@ResponseBody
	@PostMapping("/order/status")
	public ApiReturnObject updateOrderStatus(@RequestBody StatusChange change, HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.ORDER);
		adminToolService.updateOrderStatus(change.id(), change.status());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/member/status")
	public ApiReturnObject updateMemberStatus(@RequestBody StatusChange change, HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.MEMBER);
		adminToolService.updateMemberStatus(change.id(), isOn(change));
		return ok(null);
	}

	/** DataTables 讀取的格式 */
	@ResponseBody
	@GetMapping("/member/forms")
	public Map<String, List<Map<String, Object>>> forms(HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.MEMBER);
		return Map.of("data", adminToolService.forms());
	}

	@ResponseBody
	@PostMapping("/member/formsSeen")
	public ApiReturnObject markFormsSeen(@RequestBody StatusChange change, HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.MEMBER);
		adminToolService.markFormsSeen(change.id());
		return ok(null);
	}

	@ResponseBody
	@GetMapping("/member/comments")
	public Map<String, List<Map<String, Object>>> comments(HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.MEMBER);
		return Map.of("data", adminToolService.comments());
	}

	@ResponseBody
	@PostMapping("/member/commentStatus")
	public ApiReturnObject updateComment(@RequestBody StatusChange change, HttpServletRequest request) {
		adminToolService.require(AdminSession.requireEmployee(request), AdminToolService.MEMBER);
		adminToolService.updateComment(change.id(), isOn(change));
		return ok(null);
	}

	private static boolean isOn(StatusChange change) {
		return Integer.valueOf(1).equals(change.status());
	}

	private static ApiReturnObject ok(Object result) {
		return ApiReturnObject.success("成功", result);
	}

}
