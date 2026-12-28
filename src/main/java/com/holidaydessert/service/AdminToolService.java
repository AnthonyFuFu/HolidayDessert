package com.holidaydessert.service;

import static com.holidaydessert.model.ApiReturnObject.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.holidaydessert.model.Authority;
import com.holidaydessert.model.Employee;

/** 後台每一頁共用的提醒、搜尋與個人設定，以及訂單、會員、留言的處理 */
@Service
public class AdminToolService {

	public static final String MEMBER = "/admin/member/list";
	public static final String ORDER = "/admin/order/list";
	public static final String PRODUCT = "/admin/product/list";

	private static final String FORM_SEEN = "shop.formSeenId";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private AuthorityService authorityService;

	@Autowired
	private SettingService settingService;

	// =============================================
	// 權限
	// =============================================
	private List<Map<String, Object>> functions(Employee employee) {
		Authority authority = new Authority();
		authority.setEmpId(employee.getEmpId());
		return Objects.requireNonNullElse(authorityService.list(authority), List.of());
	}

	private Set<String> links(Employee employee) {
		return functions(employee).stream().map(row -> String.valueOf(row.get("FUNC_LINK"))).collect(Collectors.toSet());
	}

	/** 沒有該功能的權限時不能執行 */
	public void require(Employee employee, String link) {
		if (!links(employee).contains(link)) {
			throw new ShopException(FORBIDDEN, "您沒有這項功能的權限");
		}
	}

	// =============================================
	// 提醒
	// =============================================
	/** 只包含有權限的項目 */
	public Map<String, Object> notifications(Employee employee) {
		Set<String> links = links(employee);
		boolean member = links.contains(MEMBER);
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("chats", member ? jdbcTemplate.queryForList(
				"SELECT r.ROOM_ID, m.MEM_NAME, r.ROOM_UPDATE_STATUS UNREAD, DATE_FORMAT(r.ROOM_LAST_UPDATE, '%m/%d %H:%i') LAST_TIME, " +
				"       (SELECT LEFT(msg.MSG_CONTENT, 60) FROM holiday_dessert.message msg WHERE msg.ROOM_ID = r.ROOM_ID " +
				"        AND msg.MSG_DIRECTION = 1 ORDER BY msg.MSG_ID DESC LIMIT 1) CONTENT " +
				"FROM holiday_dessert.chat_room r JOIN holiday_dessert.member m ON m.MEM_ID = r.MEM_ID " +
				"WHERE r.ROOM_UPDATE_STATUS > 0 ORDER BY r.ROOM_LAST_UPDATE DESC") : List.of());
		result.put("forms", member ? count("SELECT COUNT(*) FROM holiday_dessert.form WHERE FORM_ID > ?", formSeenId()) : 0);
		result.put("orders", links.contains(ORDER) ? count("SELECT COUNT(*) FROM holiday_dessert.main_order WHERE ORD_STATUS = 0") : 0);
		result.put("shipping", links.contains(ORDER) ? count("SELECT COUNT(*) FROM holiday_dessert.main_order WHERE ORD_STATUS = 2") : 0);
		result.put("schedules", employee.getEmpId() == null ? 0 : count(
				"SELECT COUNT(*) FROM holiday_dessert.fullcalendar f JOIN holiday_dessert.employee e ON e.EMP_ID = f.EMP_ID " +
				"WHERE f.isApproved = 0 AND IFNULL(f.end, f.start) >= CURDATE() AND e.EMP_MANAGER_ID = ?", employee.getEmpId()));
		return result;
	}

	private int count(String sql, Object... args) {
		return Objects.requireNonNullElse(jdbcTemplate.queryForObject(sql, Integer.class, args), 0);
	}

	// =============================================
	// 搜尋
	// =============================================
	public record SearchItem(String type, String title, String detail, String url) {
	}

	public List<SearchItem> search(Employee employee, String text) {
		String keyword = text.trim();
		List<SearchItem> items = new ArrayList<>();
		if (keyword.isEmpty()) {
			return items;
		}
		List<Map<String, Object>> functions = functions(employee);
		Set<String> links = functions.stream().map(row -> String.valueOf(row.get("FUNC_LINK"))).collect(Collectors.toSet());
		functions.stream().filter(row -> String.valueOf(row.get("FUNC_NAME")).contains(keyword))
				.forEach(row -> items.add(new SearchItem("功能", String.valueOf(row.get("FUNC_NAME")), "", String.valueOf(row.get("FUNC_LINK")))));
		if (links.contains(ORDER)) {
			jdbcTemplate.query(
					"SELECT ORD_ID, ORD_RECIPIENT, ORD_RECIPIENT_PHONE, DATE_FORMAT(ORD_CREATE, '%Y-%m-%d') D FROM holiday_dessert.main_order " +
					"WHERE CAST(ORD_ID AS CHAR) = ? OR INSTR(ORD_RECIPIENT, ?) > 0 OR INSTR(ORD_RECIPIENT_PHONE, ?) > 0 ORDER BY ORD_ID DESC LIMIT 6",
					rs -> {
						items.add(new SearchItem("訂單", "訂單 " + rs.getInt("ORD_ID") + "　" + rs.getString("ORD_RECIPIENT"),
								rs.getString("D") + "　" + rs.getString("ORD_RECIPIENT_PHONE"), ORDER + "?ordId=" + rs.getInt("ORD_ID")));
					}, keyword, keyword, keyword);
		}
		if (links.contains(MEMBER)) {
			jdbcTemplate.query(
					"SELECT MEM_NAME, MEM_EMAIL FROM holiday_dessert.member " +
					"WHERE INSTR(MEM_NAME, ?) > 0 OR INSTR(MEM_EMAIL, ?) > 0 OR INSTR(MEM_PHONE, ?) > 0 ORDER BY MEM_ID LIMIT 6",
					rs -> {
						items.add(new SearchItem("會員", rs.getString("MEM_NAME"), rs.getString("MEM_EMAIL"),
								MEMBER + "?q=" + URLEncoder.encode(rs.getString("MEM_EMAIL"), StandardCharsets.UTF_8)));
					}, keyword, keyword, keyword);
		}
		if (links.contains(PRODUCT)) {
			jdbcTemplate.query(
					"SELECT PD_ID, PD_NAME, PD_PRICE FROM holiday_dessert.product WHERE PD_IS_DEL = 0 AND INSTR(PD_NAME, ?) > 0 ORDER BY PD_ID DESC LIMIT 6",
					rs -> {
						items.add(new SearchItem("商品", rs.getString("PD_NAME"), "$" + rs.getInt("PD_PRICE"),
								"/admin/product/updateProduct?pdId=" + rs.getInt("PD_ID")));
					}, keyword);
		}
		return items;
	}

	// =============================================
	// 設定
	// =============================================
	/** 個人的提醒設定；沒有設定過時全部開啟，桌面通知要瀏覽器同意所以預設關閉 */
	public Map<String, Object> settings(Employee employee) {
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("popup", personal(employee, "popup", "1"));
		result.put("sound", personal(employee, "sound", "1"));
		result.put("desktop", personal(employee, "desktop", "0"));
		result.put("chatOnline", settingService.chatOnline());
		result.put("deliveryFee", settingService.deliveryFee());
		result.put("manager", isManager(employee));
		return result;
	}

	private boolean personal(Employee employee, String name, String defaultValue) {
		return "1".equals(settingService.get("emp." + employee.getEmpId() + "." + name, defaultValue));
	}

	private boolean isManager(Employee employee) {
		return employee.getEmpId() != null && "0".equals(employee.getEmpLevel());
	}

	public void updateSetting(Employee employee, String name, String value) {
		switch (name == null ? "" : name) {
			case "popup", "sound", "desktop" -> settingService.put("emp." + employee.getEmpId() + "." + name, "1".equals(value) ? "1" : "0");
			case "chatOnline" -> {
				require(employee, MEMBER);
				settingService.setChatOnline("1".equals(value));
			}
			case "deliveryFee" -> {
				if (!isManager(employee)) {
					throw new ShopException(FORBIDDEN, "只有最高管理員可以修改運費");
				}
				if (value == null || !value.matches("\\d{1,4}")) {
					throw new ShopException(BAD_REQUEST, "運費請輸入 0 到 9999 的整數");
				}
				settingService.setDeliveryFee(Integer.parseInt(value));
			}
			default -> throw new ShopException(BAD_REQUEST, "沒有這項設定");
		}
	}

	// =============================================
	// 個人資料
	// =============================================
	@Transactional
	public void updateProfile(Employee employee, String name, String phone, String email) {
		String newName = text(name, "姓名", 20);
		String newPhone = text(phone, "電話", 20);
		String newEmail = text(email, "信箱", 40);
		if (!newEmail.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
			throw new ShopException(BAD_REQUEST, "信箱格式不正確");
		}
		jdbcTemplate.update("UPDATE holiday_dessert.employee SET EMP_NAME = ?, EMP_PHONE = ?, EMP_EMAIL = ? WHERE EMP_ID = ?",
				newName, newPhone, newEmail, employee.getEmpId());
		employee.setEmpName(newName);
		employee.setEmpPhone(newPhone);
		employee.setEmpEmail(newEmail);
	}

	@Transactional
	public void updatePassword(Employee employee, String current, String password) {
		if (password == null || !password.matches("[\\x21-\\x7e]{8,20}")) {
			throw new ShopException(BAD_REQUEST, "新密碼請使用 8 到 20 個英文、數字或符號");
		}
		int updated = jdbcTemplate.update(
				"UPDATE holiday_dessert.employee SET EMP_PASSWORD = ? WHERE EMP_ID = ? AND BINARY EMP_PASSWORD = ?", password, employee.getEmpId(), current);
		if (updated == 0) {
			throw new ShopException(BAD_REQUEST, "目前的密碼不正確");
		}
	}

	private static String text(String value, String label, int max) {
		if (value == null || value.isBlank()) {
			throw new ShopException(BAD_REQUEST, "請填寫" + label);
		}
		if (value.trim().length() > max) {
			throw new ShopException(BAD_REQUEST, label + "最多 " + max + " 個字");
		}
		return value.trim();
	}

	// =============================================
	// 訂單
	// =============================================
	public Map<String, Object> order(Integer ordId) {
		List<Map<String, Object>> orders = jdbcTemplate.queryForList(
				"SELECT o.ORD_ID, o.ORD_STATUS, o.ORD_SUBTOTAL, o.ORD_TOTAL, o.ORD_DELIVERY_FEE, o.ORD_RECIPIENT, o.ORD_RECIPIENT_PHONE, o.ORD_PAYMENT, " +
				"       o.ORD_DELIVERY, o.ORD_ADDRESS, o.ORD_NOTE, DATE_FORMAT(o.ORD_CREATE, '%Y-%m-%d %H:%i') ORD_CREATE, m.MEM_NAME, m.MEM_EMAIL " +
				"FROM holiday_dessert.main_order o JOIN holiday_dessert.member m ON m.MEM_ID = o.MEM_ID WHERE o.ORD_ID = ?", ordId);
		if (orders.isEmpty()) {
			throw new ShopException(NOT_FOUND, "找不到這筆訂單");
		}
		Map<String, Object> order = orders.get(0);
		order.put("ITEMS", jdbcTemplate.queryForList(
				"SELECT p.PD_NAME, d.ORDD_NUMBER, d.ORDD_DISCOUNT_PRICE FROM holiday_dessert.order_detail d " +
				"JOIN holiday_dessert.product p ON p.PD_ID = d.PD_ID WHERE d.ORD_ID = ? ORDER BY d.PD_ID", ordId));
		return order;
	}

	/** 0 未完成可以改為配送中、已完成或取消；2 配送中可以改為已完成或取消；1 已完成與 3 取消不能再改 */
	@Transactional
	public void updateOrderStatus(Integer ordId, Integer status) {
		List<Map<String, Object>> orders = jdbcTemplate.queryForList(
				"SELECT ORD_STATUS, MEM_CP_ID FROM holiday_dessert.main_order WHERE ORD_ID = ? FOR UPDATE", ordId);
		if (orders.isEmpty()) {
			throw new ShopException(NOT_FOUND, "找不到這筆訂單");
		}
		int now = ((Number) orders.get(0).get("ORD_STATUS")).intValue();
		Set<Integer> allowed = now == 0 ? Set.of(1, 2, 3) : now == 2 ? Set.of(1, 3) : Set.of();
		if (status == null || !allowed.contains(status)) {
			throw new ShopException(CONFLICT, "這筆訂單目前不能改成這個狀態，請重新整理");
		}
		jdbcTemplate.update("UPDATE holiday_dessert.main_order SET ORD_STATUS = ? WHERE ORD_ID = ?", status, ordId);
		// 取消訂單時退回用掉的優惠券
		if (status == 3 && orders.get(0).get("MEM_CP_ID") != null) {
			jdbcTemplate.update("UPDATE holiday_dessert.member_coupon SET MEM_CP_STATUS = 1, MEM_CP_RECORD = NULL WHERE MEM_CP_ID = ?",
					orders.get(0).get("MEM_CP_ID"));
		}
	}

	// =============================================
	// 會員、留言
	// =============================================
	@Transactional
	public void updateMemberStatus(Integer memId, boolean active) {
		if (jdbcTemplate.update("UPDATE holiday_dessert.member SET MEM_STATUS = ? WHERE MEM_ID = ?", active ? 1 : 0, memId) == 0) {
			throw new ShopException(NOT_FOUND, "找不到這位會員");
		}
	}

	/** 聯絡表單，最新的 500 筆；NEW_FORM 是上次查看之後才收到的 */
	public List<Map<String, Object>> forms() {
		return jdbcTemplate.queryForList(
				"SELECT FORM_ID, FORM_CREATE_BY, FORM_PHONE, FORM_EMAIL, FORM_CONTENT, " +
				"       DATE_FORMAT(FORM_CREATE_TIME, '%Y-%m-%d %H:%i') FORM_CREATE_TIME, FORM_ID > ? NEW_FORM " +
				"FROM holiday_dessert.form ORDER BY FORM_ID DESC LIMIT 500", formSeenId());
	}

	private int formSeenId() {
		return Integer.parseInt(settingService.get(FORM_SEEN, "0"));
	}

	public void markFormsSeen(Integer formId) {
		if (formId != null && formId > formSeenId()) {
			settingService.put(FORM_SEEN, String.valueOf(formId));
		}
	}

	/** 首頁的顧客評論 */
	public List<Map<String, Object>> comments() {
		return jdbcTemplate.queryForList(
				"SELECT CMT_ID, CMT_CREATE_BY, CMT_CONTENT, DATE_FORMAT(CMT_CREATE_TIME, '%Y-%m-%d %H:%i') CMT_CREATE_TIME, " +
				"       CMT_STATUS = 1 AND CMT_CHECK = 1 VISIBLE FROM holiday_dessert.comment ORDER BY CMT_ID DESC LIMIT 500");
	}

	@Transactional
	public void updateComment(Integer cmtId, boolean visible) {
		int updated = visible
				? jdbcTemplate.update("UPDATE holiday_dessert.comment SET CMT_STATUS = 1, CMT_CHECK = 1 WHERE CMT_ID = ?", cmtId)
				: jdbcTemplate.update("UPDATE holiday_dessert.comment SET CMT_STATUS = 0 WHERE CMT_ID = ?", cmtId);
		if (updated == 0) {
			throw new ShopException(NOT_FOUND, "找不到這則評論");
		}
	}

}
