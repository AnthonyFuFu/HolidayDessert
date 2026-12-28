package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.holidaydessert.repository.EmployeeRepository;

/** 主管關係：1 ← 2 ← 3；4 已離職，是 5 的主管 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EmployeeService：直屬主管")
class EmployeeServiceTest {

	@Mock
	private EmployeeRepository employeeRepository;

	@InjectMocks
	private EmployeeService employeeService;

	private void givenEmployees() {
		when(employeeRepository.findReportingLines()).thenReturn(List.of(
				person("1", null, 1), person("2", "1", 1), person("3", "2", 1), person("4", null, 0), person("5", "4", 1)));
	}

	private static Map<String, Object> person(String empId, String managerId, int status) {
		Map<String, Object> person = new HashMap<>();
		person.put("EMP_ID", empId);
		person.put("EMP_MANAGER_ID", managerId);
		person.put("EMP_STATUS", status);
		return person;
	}

	@ParameterizedTest(name = "員工 {0} 可以選 {1}")
	@CsvSource(value = { "null;1,2,3,5", "1;5", "2;1,5", "3;1,2,5", "5;1,2,3,4" }, delimiter = ';', nullValues = "null")
	@DisplayName("主管名單：排除自己、下屬與離職員工，保留目前的主管")
	void managerOptions_excludesSelfAndSubordinates(String empId, String expected) {
		givenEmployees();

		assertThat(employeeService.managerOptions(empId)).extracting(option -> option.get("EMP_ID"))
				.containsExactly((Object[]) expected.split(","));
	}

	@ParameterizedTest(name = "員工 {0} 的主管設為 {1}：{2}")
	@CsvSource({ "3,1,true", "1,1,false", "1,3,false", "1,4,false", "5,4,true", "1,99,false" })
	@DisplayName("不能選自己、下屬、離職或不存在的員工")
	void canReportTo_checksManager(String empId, String managerId, boolean expected) {
		givenEmployees();

		assertThat(employeeService.canReportTo(empId, managerId)).isEqualTo(expected);
	}

	@Test
	@DisplayName("可以沒有主管")
	void canReportTo_withoutManager_returnsTrue() {
		assertThat(employeeService.canReportTo("1", null)).isTrue();
	}

	@Test
	@DisplayName("資料庫已經有互為主管的資料時不會無限迴圈")
	void managerOptions_withCycle_finishes() {
		when(employeeRepository.findReportingLines()).thenReturn(List.of(person("1", "2", 1), person("2", "1", 1), person("3", null, 1)));

		assertThat(employeeService.managerOptions("3")).extracting(option -> option.get("EMP_ID")).containsExactly("1", "2");
	}

}
