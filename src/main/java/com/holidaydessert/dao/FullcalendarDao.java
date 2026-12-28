package com.holidaydessert.dao;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.holidaydessert.model.Fullcalendar;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class FullcalendarDao {

	/** classNames 是 leave 的是假單；早期的資料沒有這個標記，標題就是員工姓名的是假單 */
	private static final String IS_LEAVE = "IFNULL(f.classNames, IF(f.title = e.EMP_NAME, 'leave', 'schedule')) = 'leave'";

	/** 早期不准假的假單沒有另外的狀態，只有顏色不同 */
	private static final String LEAVE_STATUS =
			"CASE WHEN f.isApproved = 1 THEN 'APPROVED' WHEN f.isApproved = 2 OR f.backgroundColor = '#f56954' THEN 'REJECTED' ELSE 'PENDING' END";

	private static final String SELECT =
			"SELECT f.id, f.title, DATE_FORMAT(f.start, '%Y-%m-%dT%H:%i:%s') START_TIME, " +
			"       DATE_FORMAT(IFNULL(f.end, f.start), '%Y-%m-%dT%H:%i:%s') END_TIME, (f.allDay = 1) ALL_DAY, f.backgroundColor COLOR, " +
			"       (" + IS_LEAVE + ") IS_LEAVE, " + LEAVE_STATUS + " LEAVE_STATUS, e.EMP_ID, e.EMP_NAME, e.EMP_MANAGER_ID " +
			"FROM holiday_dessert.fullcalendar f JOIN holiday_dessert.employee e ON e.EMP_ID = f.EMP_ID ";

	private final JdbcTemplate jdbcTemplate;

	// =============================================
	// back
	// =============================================
	/** 自己與部屬的行程；empId 為 null 時取得全部 */
	public List<Map<String, Object>> list(String empId) {
		return empId == null
				? jdbcTemplate.queryForList(SELECT + "ORDER BY f.start")
				: jdbcTemplate.queryForList(SELECT + "WHERE e.EMP_ID = ? OR e.EMP_MANAGER_ID = ? ORDER BY f.start", empId, empId);
	}

	public List<Map<String, Object>> findById(Integer id) {
		return jdbcTemplate.queryForList(SELECT + "WHERE f.id = ?", id);
	}

	/** 可以安排行程的在職員工：自己與部屬；empId 為 null 時取得全部 */
	public List<Map<String, Object>> employees(String empId) {
		String sql = "SELECT EMP_ID, EMP_NAME, EMP_MANAGER_ID FROM holiday_dessert.employee WHERE EMP_STATUS = 1 ";
		return empId == null
				? jdbcTemplate.queryForList(sql + "ORDER BY EMP_ID")
				: jdbcTemplate.queryForList(sql + "AND (EMP_ID = ? OR EMP_MANAGER_ID = ?) ORDER BY EMP_ID = ? DESC, EMP_ID", empId, empId, empId);
	}

	/** 還沒結束、等待審核的假單數量；managerId 為 null 時計算全部 */
	public int countPendingLeaves(String managerId) {
		String sql = "SELECT COUNT(*) FROM holiday_dessert.fullcalendar f JOIN holiday_dessert.employee e ON e.EMP_ID = f.EMP_ID " +
				"WHERE " + IS_LEAVE + " AND " + LEAVE_STATUS + " = 'PENDING' AND IFNULL(f.end, f.start) >= CURDATE()";
		return managerId == null
				? jdbcTemplate.queryForObject(sql, Integer.class)
				: jdbcTemplate.queryForObject(sql + " AND e.EMP_MANAGER_ID = ?", Integer.class, managerId);
	}

	public void add(Fullcalendar event) {
		jdbcTemplate.update(
				"INSERT INTO holiday_dessert.fullcalendar (title, start, end, allDay, classNames, backgroundColor, borderColor, EMP_ID) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
				event.getTitle(), event.getStart(), event.getEnd(), event.getAllDay(), event.getClassNames(),
				event.getBackgroundColor(), event.getBorderColor(), event.getEmployee().getEmpId());
	}

	public void update(Fullcalendar event) {
		jdbcTemplate.update(
				"UPDATE holiday_dessert.fullcalendar SET title = ?, start = ?, end = ?, allDay = ?, classNames = ?, backgroundColor = ?, borderColor = ?, EMP_ID = ? WHERE id = ?",
				event.getTitle(), event.getStart(), event.getEnd(), event.getAllDay(), event.getClassNames(),
				event.getBackgroundColor(), event.getBorderColor(), event.getEmployee().getEmpId(), event.getId());
	}

	public void delete(Integer id) {
		jdbcTemplate.update("DELETE FROM holiday_dessert.fullcalendar WHERE id = ?", id);
	}

	public void review(Integer id, int isApproved, String color) {
		jdbcTemplate.update("UPDATE holiday_dessert.fullcalendar SET isApproved = ?, backgroundColor = ?, borderColor = ? WHERE id = ?",
				isApproved, color, color, id);
	}

}
