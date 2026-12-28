package com.holidaydessert.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.CurrentMember;
import com.holidaydessert.service.SettingService;
import com.holidaydessert.service.ShopException;
import com.holidaydessert.service.ShopService;
import com.holidaydessert.utils.ApiExceptionAdvice;

@ExtendWith(MockitoExtension.class)
@DisplayName("ShopController：前台商店 API")
class ShopControllerTest {

	private static final Integer MEM_ID = 1;

	@Mock
	private ShopService shopService;

	@Mock
	private SettingService settingService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ShopController(shopService, settingService, new CurrentMember(shopService)))
				.setControllerAdvice(new ApiExceptionAdvice()).build();
	}

	private void givenLogin() {
		when(shopService.member(MEM_ID)).thenReturn(Map.of("memId", MEM_ID));
	}

	private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postJson(String path, String body) {
		return post(path).sessionAttr(FrontSession.MEMBER_ID, MEM_ID).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	@Test
	@DisplayName("GET /shop/state 未登入：會員與購物車為 null")
	void state_anonymous_hasNoMember() throws Exception {
		when(settingService.deliveryFee()).thenReturn(100);
		when(settingService.chatOnline()).thenReturn(true);

		mockMvc.perform(get("/shop/state"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.member").isEmpty())
				.andExpect(jsonPath("$.result.cart").isEmpty())
				.andExpect(jsonPath("$.result.deliveryFee").value(100))
				.andExpect(jsonPath("$.result.chatOnline").value(true));
		verify(shopService, never()).cart(any());
	}

	@Test
	@DisplayName("GET /shop/state 已登入：附上會員與購物車")
	void state_loggedIn_hasMemberAndCart() throws Exception {
		givenLogin();
		when(shopService.cart(MEM_ID)).thenReturn(Map.of("count", 2));

		mockMvc.perform(get("/shop/state").sessionAttr(FrontSession.MEMBER_ID, MEM_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.result.member.memId").value(MEM_ID))
				.andExpect(jsonPath("$.result.cart.count").value(2));
	}

	@Test
	@DisplayName("GET /shop/products 不必登入")
	void products_returnsList() throws Exception {
		when(shopService.products()).thenReturn(List.of(Map.of("PD_NAME", "可麗露")));

		mockMvc.perform(get("/shop/products")).andExpect(status().isOk()).andExpect(jsonPath("$.result[0].PD_NAME").value("可麗露"));
	}

	@ParameterizedTest(name = "POST {0}")
	@ValueSource(strings = { "/shop/cart/add", "/shop/cart/update", "/shop/cart/remove", "/shop/checkout", "/shop/profile", "/shop/password" })
	@DisplayName("未登入時回 401")
	void write_anonymous_returnsUnauthorized(String path) throws Exception {
		mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("請先登入"));
	}

	@Test
	@DisplayName("登入後才被停權的會員也回 401")
	void orders_suspendedMember_returnsUnauthorized() throws Exception {
		when(shopService.member(MEM_ID)).thenReturn(null);

		mockMvc.perform(get("/shop/orders").sessionAttr(FrontSession.MEMBER_ID, MEM_ID)).andExpect(status().isUnauthorized());
		verify(shopService, never()).orders(any());
	}

	@Test
	@DisplayName("購物車新增、修改與移除")
	void cart_loggedIn_callsServiceWithSessionMember() throws Exception {
		givenLogin();
		when(shopService.addToCart(MEM_ID, 10, 2)).thenReturn(Map.of("count", 2));
		when(shopService.updateCart(MEM_ID, 10, 5)).thenReturn(Map.of("count", 5));
		when(shopService.removeFromCart(MEM_ID, 10)).thenReturn(Map.of("count", 0));

		mockMvc.perform(postJson("/shop/cart/add", "{\"pdId\":10,\"quantity\":2}")).andExpect(status().isOk()).andExpect(jsonPath("$.result.count").value(2));
		mockMvc.perform(postJson("/shop/cart/update", "{\"pdId\":10,\"quantity\":5}")).andExpect(status().isOk()).andExpect(jsonPath("$.result.count").value(5));
		mockMvc.perform(postJson("/shop/cart/remove", "{\"pdId\":10}")).andExpect(status().isOk()).andExpect(jsonPath("$.result.count").value(0));
	}

	@Test
	@DisplayName("POST /shop/checkout 成功時回傳訂單編號")
	void checkout_success_returnsOrderId() throws Exception {
		givenLogin();
		when(shopService.checkout(eq(MEM_ID), any())).thenReturn(55);

		mockMvc.perform(postJson("/shop/checkout", "{\"recipient\":\"王小明\",\"payable\":480}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.result").value(55));
	}

	@Test
	@DisplayName("服務層的錯誤會轉成對應的 HTTP 狀態碼與說明")
	void checkout_conflict_returns409() throws Exception {
		givenLogin();
		when(shopService.checkout(eq(MEM_ID), any())).thenThrow(new ShopException(ApiReturnObject.CONFLICT, "請重新確認金額"));

		mockMvc.perform(postJson("/shop/checkout", "{}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value(409))
				.andExpect(jsonPath("$.message").value("請重新確認金額"));
	}

	@Test
	@DisplayName("優惠券、訂單、個人資料與密碼")
	void memberCenter_loggedIn_returnsOk() throws Exception {
		givenLogin();
		when(shopService.coupons(MEM_ID)).thenReturn(List.of(Map.of("MEM_CP_ID", 7)));
		when(shopService.orders(MEM_ID)).thenReturn(List.of(Map.of("ORD_ID", 1)));
		when(shopService.updateProfile(eq(MEM_ID), any())).thenReturn(Map.of("memName", "林小晴"));

		mockMvc.perform(get("/shop/coupons").sessionAttr(FrontSession.MEMBER_ID, MEM_ID)).andExpect(jsonPath("$.result[0].MEM_CP_ID").value(7));
		mockMvc.perform(get("/shop/orders").sessionAttr(FrontSession.MEMBER_ID, MEM_ID)).andExpect(jsonPath("$.result[0].ORD_ID").value(1));
		mockMvc.perform(postJson("/shop/profile", "{\"memName\":\"林小晴\"}")).andExpect(jsonPath("$.result.memName").value("林小晴"));
		mockMvc.perform(postJson("/shop/password", "{\"current\":\"old\",\"password\":\"new-pass\"}")).andExpect(status().isOk());
		verify(shopService).updatePassword(MEM_ID, "old", "new-pass");
	}

}
