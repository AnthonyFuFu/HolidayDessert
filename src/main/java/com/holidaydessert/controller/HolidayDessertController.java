package com.holidaydessert.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import static com.holidaydessert.constant.BuildPath.FRONT_INDEX_HTML;

@Controller
@RequestMapping("/")
@Tag(name = "前台")
public class HolidayDessertController {
	
	// 首頁是靜態的 index.html；POST /index 由 IndexController 處理
	@GetMapping("/index")
	@Operation(summary = "首頁", description = "導向首頁")
	public String index() {
		return "redirect:" + FRONT_INDEX_HTML;
	}

}
