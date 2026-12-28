package com.holidaydessert.controller;

import static com.holidaydessert.constant.BuildPath.FRONT_INDEX_HTML;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.CommentService;
import com.holidaydessert.service.ProductService;
import com.holidaydessert.utils.JWTUtil;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@Tag(name = "首頁")
@RequiredArgsConstructor
public class IndexController {

	private final ProductService productService;

	private final CommentService commentService;

	// 直接輸入網域（GET /）時顯示首頁，網址維持在根目錄
	@Hidden
	@GetMapping("/")
	public ModelAndView home() {
		return new ModelAndView("forward:" + FRONT_INDEX_HTML);
	}

	@Hidden
	@PostMapping({ "/", "/index" })
	public RedirectView index() {
		return new RedirectView(FRONT_INDEX_HTML);
	}

	@PostMapping("/getMainProductList")
	@Operation(summary = "主要產品", description = "顯示於首頁的主要產品清單")
	public ApiReturnObject getMainProductList() {
		return productService.getMainProductList();
	}

	@PostMapping("/getPopularList")
	@Operation(summary = "熱門推薦", description = "顯示於首頁的熱門推薦清單，目前與新品上市相同")
	public ApiReturnObject getPopularList() {
		return productService.getNewArrivalList();
	}

	@PostMapping("/getNewArrivalList")
	@Operation(summary = "新品上市", description = "顯示於首頁的新品上市清單")
	public ApiReturnObject getNewArrivalList() {
		return productService.getNewArrivalList();
	}

	@PostMapping("/getCommentList")
	@Operation(summary = "留言", description = "顯示於首頁的留言清單")
	public ApiReturnObject getCommentList() {
		return commentService.getCommentList();
	}

	// 測試JWT token是否有效(使用JWTUtil來驗證 舊方法)
	@PostMapping("/getNewList")
	@Operation(summary = "新品上市", description = "需要 Token 的新品上市清單")
	public ResponseEntity<ApiReturnObject> getNewList(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token) {
		return newArrivalsWithToken(token);
	}

	// 測試JWT token是否有效(使用SecurityFilterChain來驗證 新方法)
	@SecurityRequirement(name = "memberAuth")
	@PostMapping("/api/getApiNewList")
	@Operation(summary = "新品上市", description = "需要 Token 的新品上市清單")
	public ResponseEntity<ApiReturnObject> getApiNewList(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token) {
		return newArrivalsWithToken(token);
	}

	private ResponseEntity<ApiReturnObject> newArrivalsWithToken(String token) {
		try {
			boolean valid = JWTUtil.getSubject(token) != null;
			return ResponseEntity.ok(valid ? productService.getNewArrivalList() : new ApiReturnObject());
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiReturnObject.forbidden("Token 無效"));
		}
	}

}
