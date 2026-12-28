package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.holidaydessert.dao.FullcalendarDao;
import com.holidaydessert.dto.ScheduleEvent;
import com.holidaydessert.dto.ScheduleForm;
import com.holidaydessert.model.Employee;

/** 員工 1 是員工 2 的主管，員工 3 和他們無關 */
@ExtendWith(MockitoExtension.class)
@DisplayName("FullcalendarService：排班行事曆")
class FullcalendarServiceTest {

	private static final LocalDateTime NINE = LocalDateTime.of(2026, 12, 29, 9, 0);
	private static final Employee MANAGER = employee("1");
	private static final Employee STAFF = employee("2");
	private static final Employee OTHER = employee("3");
	private static final Employee BUILT_IN_ADMIN = employee(null);

	@Mock
	private FullcalendarDao fullcalendarDao;

	@InjectMocks
	private FullcalendarService fullcalendarService;

	@BeforeEach
	void setUp() {
		Map<String, Object> manager = person(1, null);
		Map<String, Object> staff = person(2, 1);
		lenient().when(fullcalendarDao.employees("1")).thenReturn(List.of(manager, staff));
		lenient().when(fullcalendarDao.employees("2")).thenReturn(List.of(staff));
		lenient().when(fullcalendarDao.employees(null)).thenReturn(List.of(manager, staff));
	}

	private static Employee employee(String empId) {
		return Employee.builder().empId(empId).build();
	}

	private static Map<String, Object> person(Integer empId, Integer managerId) {
		Map<String, Object> row = new HashMap<>();
		row.put("EMP_ID", empId);
		row.put("EMP_NAME", "員工" + empId);
		row.put("EMP_MANAGER_ID", managerId);
		return row;
	}

	/** 員工 2 的行程或假單 */
	private void saved(boolean leave, String status) {
		Map<String, Object> row = person(2, 1);
		row.putAll(Map.of("id", 9, "title", "標題", "START_TIME", "2026-12-29T09:00:00", "END_TIME", "2026-12-29T10:00:00",
				"ALL_DAY", 0L, "COLOR", "#808080", "IS_LEAVE", leave ? 1L : 0L, "LEAVE_STATUS", status));
		when(fullcalendarDao.findById(9)).thenReturn(List.of(row));
	}

	private static ScheduleForm form(int empId, boolean leave) {
		return new ScheduleForm("開店", empId, NINE, NINE.plusHours(1), false, "#0073b7", leave);
	}

	private static void assertForbidden(Runnable action) {
		assertThatThrownBy(action::run).isInstanceOfSatisfying(ShopException.class, e -> assertThat(e.getStatus()).isEqualTo(403));
	}

	@Test
	@DisplayName("主管可以替部屬安排行程")
	void create_forStaff_saves() {
		fullcalendarService.create(MANAGER, form(2, false));

		verify(fullcalendarDao).add(argThat(event -> "開店".equals(event.getTitle()) && "2026-12-29 09:00:00".equals(event.getStart())
				&& "schedule".equals(event.getClassNames()) && "2".equals(event.getEmployee().getEmpId())));
	}

	@Test
	@DisplayName("不能替主管或其他人安排行程")
	void create_forOthers_isForbidden() {
		assertForbidden(() -> fullcalendarService.create(STAFF, form(1, false)));
		verify(fullcalendarDao, never()).add(any());
	}

	@Test
	@DisplayName("全天行程從當天零點到最後一天結束")
	void create_allDay_coversWholeDays() {
		fullcalendarService.create(STAFF, new ScheduleForm("盤點", 2, NINE, NINE, true, "#0073b7", false));

		verify(fullcalendarDao).add(argThat(event -> "2026-12-29 00:00:00".equals(event.getStart())
				&& "2026-12-29 23:59:59".equals(event.getEnd()) && "1".equals(event.getAllDay())));
	}

	@Test
	@DisplayName("申請排休：沒有填事由時標題為排休，等待審核")
	void create_leave_isPending() {
		fullcalendarService.create(STAFF, new ScheduleForm(" ", 2, NINE, NINE.plusHours(1), false, null, true));

		verify(fullcalendarDao).add(argThat(event -> "排休".equals(event.getTitle()) && "leave".equals(event.getClassNames())
				&& "#808080".equals(event.getBackgroundColor())));
	}

	@Test
	@DisplayName("排休只能由本人申請")
	void create_leaveForStaff_isForbidden() {
		assertForbidden(() -> fullcalendarService.create(MANAGER, form(2, true)));
		assertForbidden(() -> fullcalendarService.create(BUILT_IN_ADMIN, form(2, true)));
	}

	@Test
	@DisplayName("標題、時間、顏色不正確時不儲存")
	void create_invalid_isRejected() {
		List.of(new ScheduleForm("", 2, NINE, NINE.plusHours(1), false, "#0073b7", false),
				new ScheduleForm("開店", 2, NINE, NINE, false, "#0073b7", false),
				new ScheduleForm("開店", 2, NINE, NINE.minusDays(1), true, "#0073b7", false),
				new ScheduleForm("開店", 2, NINE, NINE.plusHours(1), false, "red", false))
				.forEach(form -> assertThatThrownBy(() -> fullcalendarService.create(STAFF, form))
						.isInstanceOfSatisfying(ShopException.class, e -> assertThat(e.getStatus()).isEqualTo(400)));
		verify(fullcalendarDao, never()).add(any());
	}

	@Test
	@DisplayName("行程可以由本人、主管與最高管理者修改和刪除，其他人不行")
	void schedule_editableByOwnerAndManager() {
		saved(false, "PENDING");

		List.of(STAFF, MANAGER, BUILT_IN_ADMIN).forEach(login -> fullcalendarService.update(login, 9, form(2, false)));
		fullcalendarService.delete(STAFF, 9);

		assertForbidden(() -> fullcalendarService.update(OTHER, 9, form(2, false)));
		assertForbidden(() -> fullcalendarService.delete(OTHER, 9));
		verify(fullcalendarDao).delete(9);
	}

	@Test
	@DisplayName("行程不能審核")
	void schedule_cannotBeReviewed() {
		saved(false, "PENDING");

		assertForbidden(() -> fullcalendarService.review(MANAGER, 9, true));
	}

	@Test
	@DisplayName("假單只有主管與最高管理者可以審核，本人不行")
	void leave_reviewedByManager() {
		saved(true, "PENDING");

		fullcalendarService.review(MANAGER, 9, true);
		fullcalendarService.review(BUILT_IN_ADMIN, 9, false);

		verify(fullcalendarDao).review(9, 1, "#32CD32");
		verify(fullcalendarDao).review(9, 2, "#f56954");
		assertForbidden(() -> fullcalendarService.review(STAFF, 9, true));
		assertForbidden(() -> fullcalendarService.review(OTHER, 9, true));
	}

	@ParameterizedTest(name = "{0} 時可以撤回：{1}")
	@CsvSource({ "PENDING, true", "APPROVED, false", "REJECTED, false" })
	@DisplayName("假單在審核前可以由本人撤回")
	void leave_withdrawnBeforeReview(String status, boolean allowed) {
		saved(true, status);

		if (allowed) {
			fullcalendarService.delete(STAFF, 9);
			verify(fullcalendarDao).delete(9);
		} else {
			assertForbidden(() -> fullcalendarService.delete(STAFF, 9));
			verify(fullcalendarDao, never()).delete(anyInt());
		}
	}

	@Test
	@DisplayName("找不到資料時回傳 404")
	void unknownEvent_isNotFound() {
		when(fullcalendarDao.findById(8)).thenReturn(List.of());

		assertThatThrownBy(() -> fullcalendarService.delete(STAFF, 8))
				.isInstanceOfSatisfying(ShopException.class, e -> assertThat(e.getStatus()).isEqualTo(404));
	}

	@Test
	@DisplayName("有部屬的人與最高管理者才需要審核假單")
	void isReviewer_onlyWithStaff() {
		assertThat(fullcalendarService.isReviewer(MANAGER)).isTrue();
		assertThat(fullcalendarService.isReviewer(BUILT_IN_ADMIN)).isTrue();
		assertThat(fullcalendarService.isReviewer(STAFF)).isFalse();
	}

	@Test
	@DisplayName("行事曆依登入的人標示可以做的事")
	void events_markPermissions() {
		saved(true, "PENDING");
		List<Map<String, Object>> rows = fullcalendarDao.findById(9);
		when(fullcalendarDao.list("1")).thenReturn(rows);

		ScheduleEvent event = fullcalendarService.events(MANAGER).get(0);

		assertThat(event.canReview()).isTrue();
		assertThat(event.canEdit()).isFalse();
		assertThat(event.canDelete()).isFalse();
		assertThat(event.empName()).isEqualTo("員工2");
	}

}
