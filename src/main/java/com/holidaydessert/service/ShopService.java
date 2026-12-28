package com.holidaydessert.service;

import static com.holidaydessert.model.ApiReturnObject.*;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.holidaydessert.dto.CheckoutForm;
import com.holidaydessert.dto.MemberProfile;

import lombok.RequiredArgsConstructor;

/** 前台的商品、最新消息、購物車與結帳 */
@Service
@RequiredArgsConstructor
public class ShopService {

	/** 每項商品最多可以買的數量 */
	public static final int MAX_QUANTITY = 99;

	// 資料庫裡的時間都是台灣時間，但資料庫主機的時區可能是 UTC，所以不直接用 NOW()
	private static final String NOW = "CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', '+08:00')";

	// SALE_PRICE：目前有單品優惠時為優惠價，沒有時等於原價
	private static final String PRODUCT_COLUMNS =
			"p.PD_ID, p.PDC_ID, pdc.PDC_NAME, p.PD_NAME, p.PD_PRICE, p.PD_DESCRIPTION, " +
			"(SELECT pic.PD_PICTURE FROM holiday_dessert.product_pic pic WHERE pic.PD_ID = p.PD_ID " +
			" ORDER BY pic.PD_PIC_SORT, pic.PD_PIC_ID LIMIT 1) PD_PICTURE, " +
			"LEAST(p.PD_PRICE, COALESCE((SELECT MIN(d.PMD_PD_DISCOUNT_PRICE) FROM holiday_dessert.promotion_detail d " +
			" JOIN holiday_dessert.promotion pm ON pm.PM_ID = d.PM_ID " +
			" WHERE d.PD_ID = p.PD_ID AND pm.PM_STATUS = 1 AND DATE(" + NOW + ") BETWEEN DATE(d.PMD_START) AND DATE(d.PMD_END)), p.PD_PRICE)) SALE_PRICE ";

	private static final String ON_SALE = "p.PD_STATUS = 1 AND p.PD_IS_DEL = 0 AND pdc.PDC_STATUS = 1 ";

	private final JdbcTemplate jdbcTemplate;

	private final SettingService settingService;

	// =============================================
	// 商品、最新消息
	// =============================================
	public List<Map<String, Object>> categories() {
		return jdbcTemplate.queryForList(
				"SELECT PDC_ID, PDC_NAME FROM holiday_dessert.product_collection WHERE PDC_STATUS = 1 ORDER BY PDC_ID");
	}

	public List<Map<String, Object>> products() {
		return jdbcTemplate.queryForList(
				"SELECT " + PRODUCT_COLUMNS +
				"FROM holiday_dessert.product p " +
				"JOIN holiday_dessert.product_collection pdc ON pdc.PDC_ID = p.PDC_ID " +
				"WHERE " + ON_SALE + "ORDER BY p.PD_UPDATE_TIME DESC, p.PD_ID DESC");
	}

	public List<Map<String, Object>> news() {
		return jdbcTemplate.queryForList(
				"SELECT n.NEWS_ID, n.NEWS_NAME, n.NEWS_CONTENT, " +
				"       DATE_FORMAT(COALESCE(n.NEWS_START, n.NEWS_CREATE), '%Y-%m-%d') NEWS_START, DATE_FORMAT(n.NEWS_END, '%Y-%m-%d') NEWS_END, " +
				"       (SELECT b.BAN_PICTURE FROM holiday_dessert.banner b WHERE b.NEWS_ID = n.NEWS_ID AND b.BAN_PICTURE IS NOT NULL " +
				"        ORDER BY b.BAN_ID LIMIT 1) BAN_PICTURE " +
				"FROM holiday_dessert.news n " +
				"WHERE n.NEWS_STATUS = 1 AND (n.NEWS_START IS NULL OR n.NEWS_START <= " + NOW + ") AND (n.NEWS_END IS NULL OR n.NEWS_END >= " + NOW + ") " +
				"ORDER BY COALESCE(n.NEWS_START, n.NEWS_CREATE) DESC, n.NEWS_ID DESC");
	}

	// =============================================
	// 購物車
	// =============================================
	/** 已經下架的商品不列出，也不計入金額 */
	public Map<String, Object> cart(Integer memId) {
		List<Map<String, Object>> items = jdbcTemplate.queryForList(
				"SELECT " + PRODUCT_COLUMNS + ", c.CART_PD_QUANTITY QUANTITY " +
				"FROM holiday_dessert.cart c " +
				"JOIN holiday_dessert.product p ON p.PD_ID = c.PD_ID " +
				"JOIN holiday_dessert.product_collection pdc ON pdc.PDC_ID = p.PDC_ID " +
				"WHERE c.MEM_ID = ? AND " + ON_SALE + "ORDER BY p.PD_ID", memId);
		int count = 0;
		int subtotal = 0;
		for (Map<String, Object> item : items) {
			count += number(item, "QUANTITY");
			subtotal += number(item, "QUANTITY") * number(item, "SALE_PRICE");
		}
		Map<String, Object> cart = new LinkedHashMap<>();
		cart.put("items", items);
		cart.put("count", count);
		cart.put("subtotal", subtotal);
		return cart;
	}

	@Transactional
	public Map<String, Object> addToCart(Integer memId, Integer pdId, Integer quantity) {
		checkQuantity(quantity);
		Integer found = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM holiday_dessert.product p " +
				"JOIN holiday_dessert.product_collection pdc ON pdc.PDC_ID = p.PDC_ID WHERE p.PD_ID = ? AND " + ON_SALE, Integer.class, pdId);
		if (found == null || found == 0) {
			throw new ShopException(NOT_FOUND, "這項商品目前沒有販售");
		}
		jdbcTemplate.update(
				"INSERT INTO holiday_dessert.cart (MEM_ID, PD_ID, CART_PD_QUANTITY) VALUES (?, ?, ?) " +
				"ON DUPLICATE KEY UPDATE CART_PD_QUANTITY = LEAST(?, CART_PD_QUANTITY + ?)", memId, pdId, quantity, MAX_QUANTITY, quantity);
		return cart(memId);
	}

	@Transactional
	public Map<String, Object> updateCart(Integer memId, Integer pdId, Integer quantity) {
		checkQuantity(quantity);
		jdbcTemplate.update("UPDATE holiday_dessert.cart SET CART_PD_QUANTITY = ? WHERE MEM_ID = ? AND PD_ID = ?", quantity, memId, pdId);
		return cart(memId);
	}

	@Transactional
	public Map<String, Object> removeFromCart(Integer memId, Integer pdId) {
		jdbcTemplate.update("DELETE FROM holiday_dessert.cart WHERE MEM_ID = ? AND PD_ID = ?", memId, pdId);
		return cart(memId);
	}

	private void checkQuantity(Integer quantity) {
		if (quantity == null || quantity < 1 || quantity > MAX_QUANTITY) {
			throw new ShopException(BAD_REQUEST, "數量必須是 1 到 " + MAX_QUANTITY);
		}
	}

	// =============================================
	// 優惠券、訂單
	// =============================================
	/** 目前可以使用的優惠券 */
	public List<Map<String, Object>> coupons(Integer memId) {
		return jdbcTemplate.queryForList(
				"SELECT mc.MEM_CP_ID, c.CP_NAME, c.CP_DISCOUNT, DATE_FORMAT(mc.MEM_CP_END, '%Y-%m-%d') MEM_CP_END " +
				"FROM holiday_dessert.member_coupon mc JOIN holiday_dessert.coupon c ON c.CP_ID = mc.CP_ID " +
				"WHERE mc.MEM_ID = ? AND mc.MEM_CP_STATUS = 1 AND " + NOW + " BETWEEN mc.MEM_CP_START AND mc.MEM_CP_END " +
				"ORDER BY mc.MEM_CP_END, mc.MEM_CP_ID", memId);
	}

	/** 訂單由新到舊，ITEMS 是訂單的商品 */
	public List<Map<String, Object>> orders(Integer memId) {
		List<Map<String, Object>> orders = jdbcTemplate.queryForList(
				"SELECT ORD_ID, ORD_SUBTOTAL, ORD_TOTAL, ORD_DELIVERY_FEE, ORD_STATUS, DATE_FORMAT(ORD_CREATE, '%Y-%m-%d %H:%i') ORD_CREATE, " +
				"       ORD_RECIPIENT, ORD_RECIPIENT_PHONE, ORD_PAYMENT, ORD_DELIVERY, ORD_ADDRESS, ORD_NOTE " +
				"FROM holiday_dessert.main_order WHERE MEM_ID = ? ORDER BY ORD_ID DESC", memId);
		List<Map<String, Object>> items = jdbcTemplate.queryForList(
				"SELECT od.ORD_ID, p.PD_NAME, od.ORDD_NUMBER, od.ORDD_DISCOUNT_PRICE " +
				"FROM holiday_dessert.order_detail od JOIN holiday_dessert.main_order o ON o.ORD_ID = od.ORD_ID " +
				"JOIN holiday_dessert.product p ON p.PD_ID = od.PD_ID WHERE o.MEM_ID = ? ORDER BY od.PD_ID", memId);
		for (Map<String, Object> order : orders) {
			order.put("ITEMS", items.stream().filter(item -> item.get("ORD_ID").equals(order.get("ORD_ID"))).toList());
		}
		return orders;
	}

	/**
	 * 以貨到付款成立訂單並清空購物車，回傳訂單編號。
	 * payable 是會員在畫面上看到的應付金額，和目前算出來的不同時不成立，請會員重新確認
	 */
	@Transactional
	public Integer checkout(Integer memId, CheckoutForm form) {
		CheckoutForm order = validated(form);
		lockMember(memId);
		Map<String, Object> cart = cart(memId);
		List<Map<String, Object>> items = items(cart);
		if (items.isEmpty()) {
			throw new ShopException(BAD_REQUEST, "購物車是空的");
		}
		int subtotal = number(cart, "subtotal");
		int total = subtotal - discount(memId, order.couponId(), subtotal);
		int deliveryFee = settingService.deliveryFee();
		if (order.payable() == null || order.payable() != total + deliveryFee) {
			throw new ShopException(CONFLICT, "商品或價格剛剛有變動，請重新確認金額");
		}
		Integer ordId = insertOrder(memId, order, subtotal, total, deliveryFee);
		moveCartToOrder(memId, ordId, items);
		useCoupon(order.couponId());
		return ordId;
	}

	/** 檢查結帳資料，回傳去除前後空白的內容 */
	private static CheckoutForm validated(CheckoutForm form) {
		String recipient = required(form.recipient(), "收件人", 20);
		String phone = required(form.phone(), "聯絡電話", 20);
		if (!phone.matches("09\\d{8}|0\\d{1,2}-?\\d{6,8}")) {
			throw new ShopException(BAD_REQUEST, "聯絡電話格式不正確");
		}
		if (form.delivery() == null || form.delivery() < 0 || form.delivery() > 1) {
			throw new ShopException(BAD_REQUEST, "請選擇取貨方式");
		}
		String address = required(form.address(), form.delivery() == 0 ? "取貨門市" : "收件地址", 100);
		String note = optional(form.note(), "備註", 100);
		return new CheckoutForm(recipient, phone, form.delivery(), address, note, form.couponId(), form.payable());
	}

	/** 連按兩次或開兩個分頁時，第二次會等第一次完成，看到的就是空的購物車 */
	private void lockMember(Integer memId) {
		jdbcTemplate.queryForList("SELECT MEM_ID FROM holiday_dessert.member WHERE MEM_ID = ? FOR UPDATE", memId);
	}

	@SuppressWarnings("unchecked")
	private static List<Map<String, Object>> items(Map<String, Object> cart) {
		return (List<Map<String, Object>>) cart.get("items");
	}

	/** 優惠券可以折抵的金額，最多折到 0 元；沒有使用優惠券時為 0 */
	private int discount(Integer memId, Integer couponId, int subtotal) {
		if (couponId == null) {
			return 0;
		}
		Map<String, Object> coupon = coupons(memId).stream()
				.filter(item -> number(item, "MEM_CP_ID") == couponId).findFirst()
				.orElseThrow(() -> new ShopException(CONFLICT, "這張優惠券已經不能使用，請重新選擇"));
		return Math.min(subtotal, number(coupon, "CP_DISCOUNT"));
	}

	private Integer insertOrder(Integer memId, CheckoutForm order, int subtotal, int total, int deliveryFee) {
		GeneratedKeyHolder key = new GeneratedKeyHolder();
		jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(
					"INSERT INTO holiday_dessert.main_order (MEM_ID, MEM_CP_ID, ORD_SUBTOTAL, ORD_TOTAL, ORD_STATUS, ORD_RECIPIENT, " +
					"ORD_RECIPIENT_PHONE, ORD_PAYMENT, ORD_DELIVERY, ORD_ADDRESS, ORD_NOTE, ORD_DELIVERY_FEE, ORD_CREATE) " +
					"VALUES (?, ?, ?, ?, 0, ?, ?, 0, ?, ?, ?, ?, " + NOW + ")", Statement.RETURN_GENERATED_KEYS);
			Object[] values = { memId, order.couponId(), subtotal, total, order.recipient(), order.phone(),
					order.delivery(), order.address(), order.note(), deliveryFee };
			for (int i = 0; i < values.length; i++) {
				statement.setObject(i + 1, values[i]);
			}
			return statement;
		}, key);
		return key.getKey().intValue();
	}

	private void moveCartToOrder(Integer memId, Integer ordId, List<Map<String, Object>> items) {
		for (Map<String, Object> item : items) {
			jdbcTemplate.update(
					"INSERT INTO holiday_dessert.order_detail (ORD_ID, PD_ID, ORDD_NUMBER, ORDD_PRICE, ORDD_DISCOUNT_PRICE) VALUES (?, ?, ?, ?, ?)",
					ordId, item.get("PD_ID"), item.get("QUANTITY"), item.get("PD_PRICE"), item.get("SALE_PRICE"));
			jdbcTemplate.update("DELETE FROM holiday_dessert.cart WHERE MEM_ID = ? AND PD_ID = ?", memId, item.get("PD_ID"));
		}
	}

	private void useCoupon(Integer couponId) {
		if (couponId != null) {
			jdbcTemplate.update("UPDATE holiday_dessert.member_coupon SET MEM_CP_STATUS = 0, MEM_CP_RECORD = " + NOW + " WHERE MEM_CP_ID = ?", couponId);
		}
	}

	// =============================================
	// 會員資料
	// =============================================
	/** 不含密碼與驗證碼；hasPassword 為 false 代表只用 Google 登入。帳號停用時為 null */
	public Map<String, Object> member(Integer memId) {
		List<Map<String, Object>> members = jdbcTemplate.queryForList(
				"SELECT MEM_ID memId, MEM_NAME memName, MEM_EMAIL memEmail, MEM_GENDER memGender, MEM_PHONE memPhone, MEM_ADDRESS memAddress, " +
				"       DATE_FORMAT(MEM_BIRTHDAY, '%Y-%m-%d') memBirthday, MEM_PASSWORD <> '' hasPassword " +
				"FROM holiday_dessert.member WHERE MEM_ID = ? AND MEM_STATUS = 1", memId);
		if (members.isEmpty()) {
			return null;
		}
		Map<String, Object> member = members.get(0);
		member.put("hasPassword", number(member, "hasPassword") == 1);
		return member;
	}

	@Transactional
	public Map<String, Object> updateProfile(Integer memId, MemberProfile form) {
		String name = required(form.memName(), "姓名", 45);
		String phone = optional(form.memPhone(), "電話", 20);
		if (phone != null && !phone.matches("09\\d{8}")) {
			throw new ShopException(BAD_REQUEST, "請輸入 09 開頭的 10 碼手機號碼");
		}
		String gender = optional(form.memGender(), "性別", 1);
		if (gender != null && !gender.matches("[fm]")) {
			throw new ShopException(BAD_REQUEST, "性別不正確");
		}
		String address = optional(form.memAddress(), "地址", 100);
		String birthday = optional(form.memBirthday(), "生日", 10);
		if (birthday != null && !isPastDate(birthday)) {
			throw new ShopException(BAD_REQUEST, "生日不正確");
		}
		jdbcTemplate.update(
				"UPDATE holiday_dessert.member SET MEM_NAME = ?, MEM_PHONE = ?, MEM_GENDER = ?, MEM_ADDRESS = ?, MEM_BIRTHDAY = ? WHERE MEM_ID = ?",
				name, phone, gender, address, birthday, memId);
		return member(memId);
	}

	@Transactional
	public void updatePassword(Integer memId, String current, String password) {
		String saved = jdbcTemplate.queryForObject("SELECT MEM_PASSWORD FROM holiday_dessert.member WHERE MEM_ID = ?", String.class, memId);
		if (saved != null && !saved.isEmpty() && !saved.equals(current)) {
			throw new ShopException(BAD_REQUEST, "目前的密碼不正確");
		}
		if (password == null || !password.matches("[\\x21-\\x7e]{6,20}")) {
			throw new ShopException(BAD_REQUEST, "新密碼請使用 6 到 20 個英文、數字或符號");
		}
		jdbcTemplate.update("UPDATE holiday_dessert.member SET MEM_PASSWORD = ? WHERE MEM_ID = ?", password, memId);
	}

	private static boolean isPastDate(String text) {
		try {
			LocalDate date = LocalDate.parse(text);
			return date.getYear() >= 1900 && !date.isAfter(LocalDate.now(ZoneId.of("Asia/Taipei")));
		} catch (DateTimeException e) {
			return false;
		}
	}

	private static String required(String value, String label, int max) {
		String text = optional(value, label, max);
		if (text == null) {
			throw new ShopException(BAD_REQUEST, "請填寫" + label);
		}
		return text;
	}

	private static String optional(String value, String label, int max) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String text = value.trim();
		if (text.length() > max) {
			throw new ShopException(BAD_REQUEST, label + "最多 " + max + " 個字");
		}
		return text;
	}

	private static int number(Map<String, Object> row, String key) {
		return ((Number) row.get(key)).intValue();
	}

}
