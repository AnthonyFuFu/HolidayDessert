package com.holidaydessert.service;

import static com.holidaydessert.model.ApiReturnObject.BAD_REQUEST;
import static com.holidaydessert.model.ApiReturnObject.FORBIDDEN;
import static com.holidaydessert.model.ApiReturnObject.NOT_FOUND;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.holidaydessert.dao.FullcalendarDao;
import com.holidaydessert.dto.ScheduleEvent;
import com.holidaydessert.dto.ScheduleEvent.LeaveStatus;
import com.holidaydessert.dto.ScheduleForm;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Fullcalendar;
import lombok.RequiredArgsConstructor;

/**
 * 排班行事曆，內容分成「行程」與「排休」。
 * 行程由本人或主管安排；排休由本人申請，主管審核。內建的最高管理者沒有員工編號，視為所有人的主管。
 */
@Service
@RequiredArgsConstructor
public class FullcalendarService {

	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final Set<String> COLORS = Set.of("#0073b7", "#00a65a", "#f39c12", "#f56954");

	private static final String SCHEDULE = "schedule";
	private static final String LEAVE = "leave";
	private static final String LEAVE_TITLE = "排休";
	private static final String PENDING_COLOR = "#808080";
	private static final String APPROVED_COLOR = "#32CD32";
	private static final String REJECTED_COLOR = "#f56954";
	private static final int APPROVED = 1;
	private static final int REJECTED = 2;

	private final FullcalendarDao fullcalendarDao;

	// =============================================
	// back
	// =============================================
	public List<ScheduleEvent> events(Employee login) {
		return fullcalendarDao.list(login.getEmpId()).stream().map(row -> toEvent(login, row)).toList();
	}

	/** 可以安排行程的員工 */
	public List<Map<String, Object>> employees(Employee login) {
		return fullcalendarDao.employees(login.getEmpId());
	}

	/** 有部屬的人才需要審核假單 */
	public boolean isReviewer(Employee login) {
		return employees(login).stream().anyMatch(employee -> manages(login, employee));
	}

	public int countPendingLeaves(Employee login) {
		return fullcalendarDao.countPendingLeaves(login.getEmpId());
	}

	@Transactional
	public void create(Employee login, ScheduleForm form) {
		requireEmployee(login, form);
		Fullcalendar event = toEntity(form);
		if (form.leave()) {
			if (!isOwner(login, form.empId())) {
				throw new ShopException(FORBIDDEN, "排休只能由本人申請");
			}
			event.setTitle(isBlank(form.title()) ? LEAVE_TITLE : form.title().trim());
			event.setClassNames(LEAVE);
			setColor(event, PENDING_COLOR);
		}
		fullcalendarDao.add(event);
	}

	@Transactional
	public void update(Employee login, Integer id, ScheduleForm form) {
		ScheduleEvent saved = find(login, id);
		if (!saved.canEdit() || form.leave()) {
			throw new ShopException(FORBIDDEN, "您不能修改這筆資料");
		}
		requireEmployee(login, form);
		Fullcalendar event = toEntity(form);
		event.setId(String.valueOf(id));
		fullcalendarDao.update(event);
	}

	@Transactional
	public void delete(Employee login, Integer id) {
		if (!find(login, id).canDelete()) {
			throw new ShopException(FORBIDDEN, "您不能刪除這筆資料");
		}
		fullcalendarDao.delete(id);
	}

	@Transactional
	public void review(Employee login, Integer id, boolean approved) {
		if (!find(login, id).canReview()) {
			throw new ShopException(FORBIDDEN, "只有直屬主管可以審核假單");
		}
		fullcalendarDao.review(id, approved ? APPROVED : REJECTED, approved ? APPROVED_COLOR : REJECTED_COLOR);
	}

	// =============================================
	// 權限
	// =============================================
	private ScheduleEvent find(Employee login, Integer id) {
		return fullcalendarDao.findById(id).stream().findFirst().map(row -> toEvent(login, row))
				.orElseThrow(() -> new ShopException(NOT_FOUND, "找不到這筆資料，請重新整理"));
	}

	/** 只能替自己或部屬安排 */
	private void requireEmployee(Employee login, ScheduleForm form) {
		if (employees(login).stream().noneMatch(employee -> form.empId().equals(employee.get("EMP_ID")))) {
			throw new ShopException(FORBIDDEN, "只能安排自己或部屬的行程");
		}
	}

	private static boolean isOwner(Employee login, Object empId) {
		return String.valueOf(empId).equals(login.getEmpId());
	}

	private static boolean manages(Employee login, Map<String, Object> employee) {
		return login.getEmpId() == null || login.getEmpId().equals(String.valueOf(employee.get("EMP_MANAGER_ID")));
	}

	// =============================================
	// 轉換
	// =============================================
	private static ScheduleEvent toEvent(Employee login, Map<String, Object> row) {
		boolean owner = isOwner(login, row.get("EMP_ID"));
		boolean manager = manages(login, row);
		boolean leave = isTrue(row.get("IS_LEAVE"));
		LeaveStatus status = leave ? LeaveStatus.valueOf((String) row.get("LEAVE_STATUS")) : null;
		boolean canEdit = !leave && (owner || manager);
		// 還沒審核的假單可以由本人撤回
		boolean canDelete = canEdit || (owner && status == LeaveStatus.PENDING);
		return new ScheduleEvent((Integer) row.get("id"), (String) row.get("title"), (String) row.get("START_TIME"), (String) row.get("END_TIME"),
				isTrue(row.get("ALL_DAY")), (String) row.get("COLOR"), leave, status, (Integer) row.get("EMP_ID"), (String) row.get("EMP_NAME"),
				canEdit, canDelete, leave && manager);
	}

	private static Fullcalendar toEntity(ScheduleForm form) {
		if (!form.leave() && isBlank(form.title())) {
			throw new ShopException(BAD_REQUEST, "請填寫標題");
		}
		LocalDateTime start = form.allDay() ? form.start().with(LocalTime.MIN) : form.start();
		LocalDateTime end = form.allDay() ? form.end().with(LocalTime.of(23, 59, 59)) : form.end();
		if (!end.isAfter(start)) {
			throw new ShopException(BAD_REQUEST, "結束時間要晚於開始時間");
		}
		if (!form.leave() && (form.color() == null || !COLORS.contains(form.color()))) {
			throw new ShopException(BAD_REQUEST, "請選擇顏色");
		}
		Employee employee = new Employee();
		employee.setEmpId(String.valueOf(form.empId()));
		Fullcalendar event = new Fullcalendar();
		event.setTitle(form.title() == null ? null : form.title().trim());
		event.setStart(start.format(DATE_TIME));
		event.setEnd(end.format(DATE_TIME));
		event.setAllDay(form.allDay() ? "1" : "0");
		event.setClassNames(SCHEDULE);
		event.setEmployee(employee);
		setColor(event, form.color());
		return event;
	}

	private static void setColor(Fullcalendar event, String color) {
		event.setBackgroundColor(color);
		event.setBorderColor(color);
	}

	private static boolean isTrue(Object value) {
		return value instanceof Number number ? number.intValue() == 1 : Boolean.TRUE.equals(value);
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

}
