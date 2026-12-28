package com.holidaydessert.controller.admin;

import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttributes;

import com.holidaydessert.service.MainOrderService;
import com.holidaydessert.service.OrderDetailService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/order")
@SessionAttributes("employeeSession")
@Hidden
@RequiredArgsConstructor
public class OrderManagement {
	
	private final MainOrderService mainOrderService;
	
	private final OrderDetailService orderDetailService;
	
	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list() {
		
		return "admin/order/list";
	}
	
	@ResponseBody
	@GetMapping("/orderTables")
	public Map<String, Object> orderTables(@RequestParam Map<String, String> params) {
		return mainOrderService.list(params);
	}

	@ResponseBody
	@GetMapping("/orderDetailTables")
	public Map<String, Object> orderDetailTables(@RequestParam Map<String, String> params) {
		return orderDetailService.list(params);
	}
	
}
