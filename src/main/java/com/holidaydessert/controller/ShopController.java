package com.holidaydessert.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.dto.CartItem;
import com.holidaydessert.dto.CheckoutForm;
import com.holidaydessert.dto.MemberProfile;
import com.holidaydessert.dto.PasswordChange;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.CurrentMember;
import com.holidaydessert.service.SettingService;
import com.holidaydessert.service.ShopService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** 前台導覽列、商品、購物車與會員中心；Java 版與 Vue 版前台共用。會員一律取自登入狀態，不接受前端傳來的會員 ID */
@RestController
@RequestMapping("/shop")
@Tag(name = "前台商店")
@RequiredArgsConstructor
public class ShopController {

	private final ShopService shopService;

	private final SettingService settingService;

	private final CurrentMember currentMember;

	@GetMapping("/state")
	@Operation(summary = "導覽列資料", description = "登入中的會員（未登入為 null）、購物車、商品分類、最新消息、運費與客服狀態")
	public ApiReturnObject state(HttpServletRequest request) {
		Integer memId = FrontSession.memberId(request);
		Map<String, Object> member = memId == null ? null : shopService.member(memId);
		Map<String, Object> state = new HashMap<>();
		state.put("member", member);
		state.put("cart", member == null ? null : shopService.cart(memId));
		state.put("categories", shopService.categories());
		state.put("news", shopService.news());
		state.put("chatOnline", settingService.chatOnline());
		state.put("deliveryFee", settingService.deliveryFee());
		return ApiReturnObject.success("取得成功", state);
	}

	@GetMapping("/products")
	@Operation(summary = "商品", description = "所有販售中的商品")
	public ApiReturnObject products() {
		return ApiReturnObject.success("取得成功", shopService.products());
	}

	@PostMapping("/cart/add")
	@Operation(summary = "加入購物車", description = "已經有的商品會增加數量")
	public ApiReturnObject addToCart(@RequestBody CartItem item, HttpServletRequest request) {
		return ApiReturnObject.success("已加入購物車", shopService.addToCart(currentMember.requireId(request), item.pdId(), item.quantity()));
	}

	@PostMapping("/cart/update")
	@Operation(summary = "修改購物車的數量")
	public ApiReturnObject updateCart(@RequestBody CartItem item, HttpServletRequest request) {
		return ApiReturnObject.success("已更新數量", shopService.updateCart(currentMember.requireId(request), item.pdId(), item.quantity()));
	}

	@PostMapping("/cart/remove")
	@Operation(summary = "從購物車移除")
	public ApiReturnObject removeFromCart(@RequestBody CartItem item, HttpServletRequest request) {
		return ApiReturnObject.success("已移除", shopService.removeFromCart(currentMember.requireId(request), item.pdId()));
	}

	@PostMapping("/checkout")
	@Operation(summary = "結帳", description = "以貨到付款成立訂單，回傳訂單編號")
	public ApiReturnObject checkout(@RequestBody CheckoutForm form, HttpServletRequest request) {
		return ApiReturnObject.success("訂單已成立", shopService.checkout(currentMember.requireId(request), form));
	}

	@GetMapping("/coupons")
	@Operation(summary = "可以使用的優惠券")
	public ApiReturnObject coupons(HttpServletRequest request) {
		return ApiReturnObject.success("取得成功", shopService.coupons(currentMember.requireId(request)));
	}

	@GetMapping("/orders")
	@Operation(summary = "我的訂單")
	public ApiReturnObject orders(HttpServletRequest request) {
		return ApiReturnObject.success("取得成功", shopService.orders(currentMember.requireId(request)));
	}

	@PostMapping("/profile")
	@Operation(summary = "修改個人資料")
	public ApiReturnObject updateProfile(@RequestBody MemberProfile form, HttpServletRequest request) {
		return ApiReturnObject.success("個人資料已更新", shopService.updateProfile(currentMember.requireId(request), form));
	}

	@PostMapping("/password")
	@Operation(summary = "修改密碼")
	public ApiReturnObject updatePassword(@RequestBody PasswordChange form, HttpServletRequest request) {
		shopService.updatePassword(currentMember.requireId(request), form.current(), form.password());
		return ApiReturnObject.success("密碼已更新", null);
	}

}
