package com.holidaydessert.controller.admin;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.AdminToolService;
import com.holidaydessert.service.ChatRoomService;
import com.holidaydessert.service.ShopException;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;

/** 後台的提醒、搜尋、設定與個人資料，以及訂單、會員、留言的處理。除了個人資料頁，都回傳 JSON */
@Controller
@RequestMapping("/admin")
@Hidden
public class AdminToolController {

	@Autowired
	private AdminToolService adminToolService;

	@Autowired
	private ChatRoomService chatRoomService;

	public record Setting(String name, String value) {
	}

	public record Profile(String name, String phone, String email) {
	}

	public record Password(String current, String password) {
	}

	/** id：訂單、會員、聊天室、表單或評論的 ID */
	public record Change(Integer id, Integer status) {
	}

	@GetMapping("/profile")
	public String profile(@SessionAttribute Employee employeeSession, Model model) {
		// 最高管理者的內建帳號不在員工資料裡，沒有個人資料可以修改
		if (employeeSession.getEmpId() == null) {
			return "redirect:/admin/index";
		}
		model.addAttribute("employeeSession", employeeSession);
		return "admin/profile";
	}

	@ResponseBody
	@GetMapping("/notifications")
	public ApiReturnObject notifications(HttpServletRequest request) {
		return ok(adminToolService.notifications(employee(request)));
	}

	@ResponseBody
	@GetMapping("/search")
	public ApiReturnObject search(@RequestParam String q, HttpServletRequest request) {
		return ok(adminToolService.search(employee(request), q));
	}

	@ResponseBody
	@GetMapping("/settings")
	public ApiReturnObject settings(HttpServletRequest request) {
		return ok(adminToolService.settings(employee(request)));
	}

	@ResponseBody
	@PostMapping("/settings")
	public ApiReturnObject updateSetting(@RequestBody Setting setting, HttpServletRequest request) {
		adminToolService.updateSetting(employee(request), setting.name(), setting.value());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/profile")
	public ApiReturnObject updateProfile(@RequestBody Profile form, HttpServletRequest request) {
		adminToolService.updateProfile(employee(request), form.name(), form.phone(), form.email());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/password")
	public ApiReturnObject updatePassword(@RequestBody Password form, HttpServletRequest request) {
		adminToolService.updatePassword(employee(request), form.current(), form.password());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/chat/read")
	public ApiReturnObject readChat(@RequestBody Change change, HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.MEMBER);
		chatRoomService.markRead(change.id());
		return ok(null);
	}

	@ResponseBody
	@GetMapping("/order/data")
	public ApiReturnObject order(@RequestParam Integer id, HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.ORDER);
		return ok(adminToolService.order(id));
	}

	@ResponseBody
	@PostMapping("/order/status")
	public ApiReturnObject updateOrderStatus(@RequestBody Change change, HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.ORDER);
		adminToolService.updateOrderStatus(change.id(), change.status());
		return ok(null);
	}

	@ResponseBody
	@PostMapping("/member/status")
	public ApiReturnObject updateMemberStatus(@RequestBody Change change, HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.MEMBER);
		adminToolService.updateMemberStatus(change.id(), isOn(change));
		return ok(null);
	}

	/** DataTables 讀取的格式 */
	@ResponseBody
	@GetMapping("/member/forms")
	public Map<String, List<Map<String, Object>>> forms(HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.MEMBER);
		return Map.of("data", adminToolService.forms());
	}

	@ResponseBody
	@PostMapping("/member/formsSeen")
	public ApiReturnObject markFormsSeen(@RequestBody Change change, HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.MEMBER);
		adminToolService.markFormsSeen(change.id());
		return ok(null);
	}

	@ResponseBody
	@GetMapping("/member/comments")
	public Map<String, List<Map<String, Object>>> comments(HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.MEMBER);
		return Map.of("data", adminToolService.comments());
	}

	@ResponseBody
	@PostMapping("/member/commentStatus")
	public ApiReturnObject updateComment(@RequestBody Change change, HttpServletRequest request) {
		adminToolService.require(employee(request), AdminToolService.MEMBER);
		adminToolService.updateComment(change.id(), isOn(change));
		return ok(null);
	}

	private static boolean isOn(Change change) {
		return Integer.valueOf(1).equals(change.status());
	}

	private static ApiReturnObject ok(Object result) {
		return ApiReturnObject.success("成功", result);
	}

	private static Employee employee(HttpServletRequest request) {
		Object employee = request.getSession(false) == null ? null : request.getSession(false).getAttribute("employeeSession");
		if (employee instanceof Employee login) {
			return login;
		}
		throw new ShopException(ApiReturnObject.UNAUTHORIZED, "登入已過期，請重新登入");
	}

	@ExceptionHandler(ShopException.class)
	@ResponseBody
	public ResponseEntity<ApiReturnObject> handle(ShopException e) {
		return ResponseEntity.status(e.getStatus()).body(new ApiReturnObject(e.getStatus(), e.getMessage(), null));
	}

}
