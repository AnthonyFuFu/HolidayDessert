package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.KeyHolder;

import com.holidaydessert.dto.CheckoutForm;
import com.holidaydessert.dto.MemberProfile;
import com.holidaydessert.model.ApiReturnObject;

@ExtendWith(MockitoExtension.class)
@DisplayName("ShopService：購物車、結帳與會員資料")
class ShopServiceTest {

	private static final Integer MEM_ID = 1;
	private static final int DELIVERY_FEE = 100;

	@Mock
	private JdbcTemplate jdbcTemplate;

	@Mock
	private SettingService settingService;

	@InjectMocks
	private ShopService shopService;

	private static Map<String, Object> cartItem(int pdId, int price, int salePrice, int quantity) {
		Map<String, Object> item = new HashMap<>();
		item.put("PD_ID", pdId);
		item.put("PD_PRICE", price);
		item.put("SALE_PRICE", salePrice);
		item.put("QUANTITY", quantity);
		return item;
	}

	@SafeVarargs
	private void givenCart(Map<String, Object>... items) {
		when(jdbcTemplate.queryForList(contains("holiday_dessert.cart c"), eq(MEM_ID))).thenReturn(List.of(items));
	}

	private static void assertShopError(org.assertj.core.api.ThrowableAssert.ThrowingCallable action, int status, String message) {
		assertThatThrownBy(action).isInstanceOf(ShopException.class).hasMessageContaining(message)
				.extracting(e -> ((ShopException) e).getStatus()).isEqualTo(status);
	}

	@Nested
	@DisplayName("商品與最新消息")
	class Catalog {

		@Test
		@DisplayName("商品、分類與最新消息直接回傳查詢結果")
		void catalog_returnsRows() {
			when(jdbcTemplate.queryForList(contains("PDC_STATUS = 1 ORDER BY PDC_ID"))).thenReturn(List.of(Map.of("PDC_ID", 1)));
			when(jdbcTemplate.queryForList(contains("ORDER BY p.PD_UPDATE_TIME DESC"))).thenReturn(List.of(Map.of("PD_ID", 2)));
			when(jdbcTemplate.queryForList(contains("holiday_dessert.news n"))).thenReturn(List.of(Map.of("NEWS_ID", 3)));

			assertThat(shopService.categories()).containsExactly(Map.of("PDC_ID", 1));
			assertThat(shopService.products()).containsExactly(Map.of("PD_ID", 2));
			assertThat(shopService.news()).containsExactly(Map.of("NEWS_ID", 3));
		}
	}

	@Nested
	@DisplayName("購物車")
	class Cart {

		@Test
		@DisplayName("以優惠價計算小計與總件數")
		void cart_sumsQuantityAndSalePrice() {
			givenCart(cartItem(1, 200, 150, 2), cartItem(2, 80, 80, 3));

			Map<String, Object> cart = shopService.cart(MEM_ID);

			assertThat(cart).containsEntry("count", 5).containsEntry("subtotal", 540);
		}

		@Test
		@DisplayName("購物車沒有商品時金額為 0")
		void cart_empty_returnsZero() {
			givenCart();

			assertThat(shopService.cart(MEM_ID)).containsEntry("count", 0).containsEntry("subtotal", 0);
		}

		@Test
		@DisplayName("加入販售中的商品後回傳最新購物車")
		void addToCart_onSale_insertsAndReturnsCart() {
			when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(10))).thenReturn(1);
			givenCart(cartItem(10, 100, 100, 2));

			Map<String, Object> cart = shopService.addToCart(MEM_ID, 10, 2);

			assertThat(cart).containsEntry("count", 2);
			verify(jdbcTemplate).update(contains("INSERT INTO holiday_dessert.cart"), eq(MEM_ID), eq(10), eq(2), eq(ShopService.MAX_QUANTITY), eq(2));
		}

		@Test
		@DisplayName("商品已下架時不能加入")
		void addToCart_notOnSale_throwsNotFound() {
			when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), eq(10))).thenReturn(0);

			assertShopError(() -> shopService.addToCart(MEM_ID, 10, 1), ApiReturnObject.NOT_FOUND, "沒有販售");
			verify(jdbcTemplate, never()).update(anyString(), any(Object[].class));
		}

		@ParameterizedTest(name = "數量 {0}")
		@NullSource
		@ValueSource(ints = { -1, 0, 100 })
		@DisplayName("數量不在 1 到 99 時拒絕，不碰資料庫")
		void quantity_outOfRange_throwsBadRequest(Integer quantity) {
			assertShopError(() -> shopService.addToCart(MEM_ID, 10, quantity), ApiReturnObject.BAD_REQUEST, "數量");
			assertShopError(() -> shopService.updateCart(MEM_ID, 10, quantity), ApiReturnObject.BAD_REQUEST, "數量");
			verifyNoInteractions(jdbcTemplate);
		}

		@Test
		@DisplayName("修改數量只影響自己的購物車")
		void updateCart_updatesOwnItem() {
			givenCart(cartItem(10, 100, 100, 99));

			assertThat(shopService.updateCart(MEM_ID, 10, 99)).containsEntry("count", 99);
			verify(jdbcTemplate).update(contains("WHERE MEM_ID = ? AND PD_ID = ?"), eq(99), eq(MEM_ID), eq(10));
		}

		@Test
		@DisplayName("移除商品後回傳剩下的購物車")
		void removeFromCart_deletesOwnItem() {
			givenCart();

			assertThat(shopService.removeFromCart(MEM_ID, 10)).containsEntry("count", 0);
			verify(jdbcTemplate).update(contains("DELETE FROM holiday_dessert.cart"), eq(MEM_ID), eq(10));
		}
	}

	@Nested
	@DisplayName("訂單")
	class Orders {

		@Test
		@DisplayName("每筆訂單只附上自己的商品")
		void orders_groupsItemsByOrder() {
			when(jdbcTemplate.queryForList(contains("FROM holiday_dessert.main_order WHERE"), eq(MEM_ID)))
					.thenReturn(List.of(new HashMap<>(Map.of("ORD_ID", 2)), new HashMap<>(Map.of("ORD_ID", 1))));
			when(jdbcTemplate.queryForList(contains("holiday_dessert.order_detail od"), eq(MEM_ID)))
					.thenReturn(List.of(Map.of("ORD_ID", 1, "PD_NAME", "可麗露"), Map.of("ORD_ID", 2, "PD_NAME", "馬卡龍")));

			List<Map<String, Object>> orders = shopService.orders(MEM_ID);

			assertThat(orders).extracting(order -> order.get("ITEMS")).containsExactly(
					List.of(Map.of("ORD_ID", 2, "PD_NAME", "馬卡龍")),
					List.of(Map.of("ORD_ID", 1, "PD_NAME", "可麗露")));
		}
	}

	@Nested
	@DisplayName("結帳")
	class CheckoutOrder {

		private static CheckoutForm form(Integer couponId, Integer payable) {
			return new CheckoutForm(" 王小明 ", "0912345678", 1, "桃園市楊梅區", "", couponId, payable);
		}

		/** 結帳時會先鎖定會員，再讀取購物車 */
		@SafeVarargs
		private void givenLockedCart(Map<String, Object>... items) {
			when(jdbcTemplate.queryForList(contains("FOR UPDATE"), eq(MEM_ID))).thenReturn(List.of(Map.of("MEM_ID", MEM_ID)));
			givenCart(items);
		}

		private void givenCoupon(int id, int discount) {
			when(jdbcTemplate.queryForList(contains("holiday_dessert.member_coupon mc"), eq(MEM_ID)))
					.thenReturn(List.of(Map.of("MEM_CP_ID", id, "CP_DISCOUNT", discount)));
		}

		/** 模擬資料庫產生訂單編號，並回傳寫入主檔時用的 PreparedStatement 供驗證 */
		private PreparedStatement givenGeneratedOrderId(int ordId) throws Exception {
			Connection connection = mock(Connection.class);
			PreparedStatement statement = mock(PreparedStatement.class);
			when(connection.prepareStatement(anyString(), anyInt())).thenReturn(statement);
			when(jdbcTemplate.update(any(PreparedStatementCreator.class), any(KeyHolder.class))).thenAnswer(invocation -> {
				invocation.getArgument(0, PreparedStatementCreator.class).createPreparedStatement(connection);
				invocation.getArgument(1, KeyHolder.class).getKeyList().add(new HashMap<>(Map.of("GENERATED_KEY", ordId)));
				return 1;
			});
			return statement;
		}

		@Test
		@DisplayName("成立訂單：寫入明細並清空購物車")
		void checkout_success_createsOrderAndClearsCart() throws Exception {
			givenLockedCart(cartItem(10, 200, 150, 2), cartItem(11, 80, 80, 1));
			when(settingService.deliveryFee()).thenReturn(DELIVERY_FEE);
			PreparedStatement statement = givenGeneratedOrderId(55);

			Integer ordId = shopService.checkout(MEM_ID, form(null, 480));

			assertThat(ordId).isEqualTo(55);
			verify(statement).setObject(3, 380); // 小計
			verify(statement).setObject(4, 380); // 總計
			verify(statement).setObject(5, "王小明"); // 前後空白已去除
			verify(statement).setObject(10, DELIVERY_FEE);
			verify(jdbcTemplate).update(contains("order_detail"), eq(55), eq(10), eq(2), eq(200), eq(150));
			verify(jdbcTemplate).update(contains("order_detail"), eq(55), eq(11), eq(1), eq(80), eq(80));
			verify(jdbcTemplate).update(contains("DELETE FROM holiday_dessert.cart"), eq(MEM_ID), eq(10));
			verify(jdbcTemplate).update(contains("DELETE FROM holiday_dessert.cart"), eq(MEM_ID), eq(11));
			verify(jdbcTemplate, never()).update(contains("member_coupon"), any(Object[].class));
		}

		@Test
		@DisplayName("使用優惠券：扣除折扣並把優惠券改為已使用")
		void checkout_withCoupon_discountsAndMarksUsed() throws Exception {
			givenLockedCart(cartItem(10, 200, 200, 1));
			givenCoupon(7, 50);
			when(settingService.deliveryFee()).thenReturn(DELIVERY_FEE);
			PreparedStatement statement = givenGeneratedOrderId(56);

			shopService.checkout(MEM_ID, form(7, 250));

			verify(statement).setObject(3, 200);
			verify(statement).setObject(4, 150);
			verify(jdbcTemplate).update(contains("SET MEM_CP_STATUS = 0"), eq(7));
		}

		@Test
		@DisplayName("優惠券折扣大於小計時，總計為 0 而不是負數")
		void checkout_couponLargerThanSubtotal_totalIsZero() throws Exception {
			givenLockedCart(cartItem(10, 60, 60, 1));
			givenCoupon(7, 200);
			when(settingService.deliveryFee()).thenReturn(DELIVERY_FEE);
			PreparedStatement statement = givenGeneratedOrderId(57);

			shopService.checkout(MEM_ID, form(7, DELIVERY_FEE));

			verify(statement).setObject(4, 0);
		}

		@Test
		@DisplayName("優惠券不是自己的或已失效時不成立訂單")
		void checkout_invalidCoupon_throwsConflict() {
			givenLockedCart(cartItem(10, 200, 200, 1));
			givenCoupon(7, 50);

			assertShopError(() -> shopService.checkout(MEM_ID, form(8, 250)), ApiReturnObject.CONFLICT, "優惠券");
			verifyNoOrderCreated();
		}

		@ParameterizedTest(name = "畫面上的應付金額 {0}")
		@NullSource
		@ValueSource(ints = { 0, 299, 301 })
		@DisplayName("應付金額和目前算出來的不同時不成立訂單")
		void checkout_payableMismatch_throwsConflict(Integer payable) {
			givenLockedCart(cartItem(10, 200, 200, 1));
			when(settingService.deliveryFee()).thenReturn(DELIVERY_FEE);

			assertShopError(() -> shopService.checkout(MEM_ID, form(null, payable)), ApiReturnObject.CONFLICT, "重新確認金額");
			verifyNoOrderCreated();
		}

		@Test
		@DisplayName("購物車是空的時不成立訂單")
		void checkout_emptyCart_throwsBadRequest() {
			givenLockedCart();

			assertShopError(() -> shopService.checkout(MEM_ID, form(null, 100)), ApiReturnObject.BAD_REQUEST, "購物車是空的");
			verifyNoOrderCreated();
		}

		@ParameterizedTest(name = "{4}")
		@CsvSource(nullValues = "null", value = {
				"null,       0912345678, 1, 桃園市, 請填寫收件人",
				"王小明,     null,       1, 桃園市, 請填寫聯絡電話",
				"王小明,     12345,      1, 桃園市, 聯絡電話格式不正確",
				"王小明,     0912345678, null, 桃園市, 請選擇取貨方式",
				"王小明,     0912345678, 2, 桃園市, 請選擇取貨方式",
				"王小明,     0912345678, 0, null,   請填寫取貨門市",
				"王小明,     0912345678, 1, null,   請填寫收件地址" })
		@DisplayName("收件資料不正確時說明原因，不碰資料庫")
		void checkout_invalidForm_throwsBadRequest(String recipient, String phone, Integer delivery, String address, String message) {
			CheckoutForm form = new CheckoutForm(recipient, phone, delivery, address, null, null, 100);

			assertShopError(() -> shopService.checkout(MEM_ID, form), ApiReturnObject.BAD_REQUEST, message);
			verifyNoInteractions(jdbcTemplate);
		}

		@Test
		@DisplayName("備註超過長度時拒絕")
		void checkout_noteTooLong_throwsBadRequest() {
			CheckoutForm form = new CheckoutForm("王小明", "03-1234567", 1, "桃園市", "字".repeat(101), null, 100);

			assertShopError(() -> shopService.checkout(MEM_ID, form), ApiReturnObject.BAD_REQUEST, "備註最多 100 個字");
		}

		private void verifyNoOrderCreated() {
			verify(jdbcTemplate, never()).update(any(PreparedStatementCreator.class), any(KeyHolder.class));
		}
	}

	@Nested
	@DisplayName("會員資料")
	class MemberData {

		private void givenMember(int hasPassword) {
			lenient().when(jdbcTemplate.queryForList(contains("hasPassword"), eq(MEM_ID)))
					.thenReturn(new ArrayList<>(List.of(new HashMap<>(Map.of("memId", MEM_ID, "hasPassword", hasPassword)))));
		}

		@ParameterizedTest(name = "資料庫 {0} → {1}")
		@CsvSource({ "1, true", "0, false" })
		@DisplayName("hasPassword 轉成布林值")
		void member_convertsHasPassword(int saved, boolean expected) {
			givenMember(saved);

			assertThat(shopService.member(MEM_ID)).containsEntry("hasPassword", expected);
		}

		@Test
		@DisplayName("帳號停用或不存在時為 null")
		void member_notFound_returnsNull() {
			when(jdbcTemplate.queryForList(contains("hasPassword"), eq(MEM_ID))).thenReturn(List.of());

			assertThat(shopService.member(MEM_ID)).isNull();
		}

		@Test
		@DisplayName("更新個人資料：選填欄位空白時存成 null")
		void updateProfile_blankOptional_savesNull() {
			givenMember(1);

			shopService.updateProfile(MEM_ID, new MemberProfile(" 林小晴 ", "", " ", null, ""));

			verify(jdbcTemplate).update(contains("UPDATE holiday_dessert.member SET MEM_NAME"),
					eq("林小晴"), eq(null), eq(null), eq(null), eq(null), eq(MEM_ID));
		}

		@Test
		@DisplayName("更新個人資料：完整填寫")
		void updateProfile_valid_savesAll() {
			givenMember(1);

			Map<String, Object> member = shopService.updateProfile(MEM_ID, new MemberProfile("林小晴", "0912345678", "f", "桃園市", "1995-05-20"));

			assertThat(member).containsEntry("memId", MEM_ID);
			verify(jdbcTemplate).update(anyString(), eq("林小晴"), eq("0912345678"), eq("f"), eq("桃園市"), eq("1995-05-20"), eq(MEM_ID));
		}

		@ParameterizedTest(name = "{4}")
		@CsvSource(nullValues = "null", value = {
				"null,   null,       null, null,       請填寫姓名",
				"林小晴, 0212345678, null, null,       09 開頭",
				"林小晴, null,       x,    null,       性別不正確",
				"林小晴, null,       null, 2020-13-40, 生日不正確",
				"林小晴, null,       null, 1899-12-31, 生日不正確" })
		@DisplayName("個人資料不正確時拒絕")
		void updateProfile_invalid_throwsBadRequest(String name, String phone, String gender, String birthday, String message) {
			assertShopError(() -> shopService.updateProfile(MEM_ID, new MemberProfile(name, phone, gender, null, birthday)),
					ApiReturnObject.BAD_REQUEST, message);
			verifyNoInteractions(jdbcTemplate);
		}

		@Test
		@DisplayName("生日不能是未來的日期")
		void updateProfile_futureBirthday_throwsBadRequest() {
			String future = LocalDate.now().plusDays(2).toString();

			assertShopError(() -> shopService.updateProfile(MEM_ID, new MemberProfile("林小晴", null, null, null, future)),
					ApiReturnObject.BAD_REQUEST, "生日不正確");
		}
	}

	@Nested
	@DisplayName("修改密碼")
	class Password {

		private void givenSavedPassword(String saved) {
			when(jdbcTemplate.queryForObject(contains("SELECT MEM_PASSWORD"), eq(String.class), eq(MEM_ID))).thenReturn(saved);
		}

		@Test
		@DisplayName("目前的密碼正確時更新")
		void updatePassword_correctCurrent_updates() {
			givenSavedPassword("old-pass");

			shopService.updatePassword(MEM_ID, "old-pass", "new-pass");

			verify(jdbcTemplate).update(contains("SET MEM_PASSWORD"), eq("new-pass"), eq(MEM_ID));
		}

		@Test
		@DisplayName("只用 Google 登入的會員第一次設定密碼，不必輸入目前的密碼")
		void updatePassword_googleMember_skipsCurrentCheck() {
			givenSavedPassword("");

			shopService.updatePassword(MEM_ID, null, "new-pass");

			verify(jdbcTemplate).update(contains("SET MEM_PASSWORD"), eq("new-pass"), eq(MEM_ID));
		}

		@Test
		@DisplayName("目前的密碼錯誤時拒絕")
		void updatePassword_wrongCurrent_throwsBadRequest() {
			givenSavedPassword("old-pass");

			assertShopError(() -> shopService.updatePassword(MEM_ID, "wrong", "new-pass"), ApiReturnObject.BAD_REQUEST, "目前的密碼不正確");
			verify(jdbcTemplate, never()).update(anyString(), any(Object[].class));
		}

		@ParameterizedTest(name = "新密碼「{0}」")
		@NullSource
		@ValueSource(strings = { "12345", "has space", "中文密碼測試", "123456789012345678901" })
		@DisplayName("新密碼格式不正確時拒絕")
		void updatePassword_invalidNew_throwsBadRequest(String password) {
			givenSavedPassword("old-pass");

			assertShopError(() -> shopService.updatePassword(MEM_ID, "old-pass", password), ApiReturnObject.BAD_REQUEST, "6 到 20");
		}
	}

}
