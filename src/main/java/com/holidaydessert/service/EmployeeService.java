package com.holidaydessert.service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.holidaydessert.constant.SortFieldsConstant;
import com.holidaydessert.dao.EmployeeDao;
import com.holidaydessert.model.Authority;
import com.holidaydessert.model.Employee;
import com.holidaydessert.repository.EmployeeRepository;
import com.holidaydessert.utils.PageableUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeService {

	private final AuthorityService authorityService;

	private final EmployeeDao employeeDao;
	
	private final EmployeeRepository employeeRepository;

	// =============================================
	// back
	// =============================================
	public Map<String, Object> list(Map<String, String> dataTableParams) {
		// 1. 取得 DataTables 參數
		String keyword = PageableUtil.getSearchValue(dataTableParams);
		String draw = PageableUtil.getDraw(dataTableParams);
		// 2. 建立分頁與排序（start / length / order）
		Pageable pageable = PageableUtil.buildDataTablePageable(
				dataTableParams,
				SortFieldsConstant.EMPLOYEE_TABLE,
				SortFieldsConstant.EMPLOYEE_DEFAULT,
				Sort.Direction.ASC
		);
		// 3. 查詢資料
		Page<Map<String, Object>> employeePage = employeeRepository.backList(keyword, pageable);
		// 4. 封裝成 DataTables 回傳格式
		return PageableUtil.buildDataTable(employeePage, PageableUtil.toMutableList(employeePage), draw);
	}

	// 權限設定：員工列表 + 每位員工的權限清單（AUTH_LIST）
	public Map<String, Object> authorityList(Map<String, String> dataTableParams) {
		// 1. 取得 DataTables 參數
		String keyword = PageableUtil.getSearchValue(dataTableParams);
		String draw = PageableUtil.getDraw(dataTableParams);
		// 2. 建立分頁與排序（start / length / order）
		Pageable pageable = PageableUtil.buildDataTablePageable(
				dataTableParams,
				SortFieldsConstant.EMPLOYEE_TABLE,
				SortFieldsConstant.EMPLOYEE_DEFAULT,
				Sort.Direction.ASC
		);
		// 3. 查詢資料
		Page<Map<String, Object>> employeePage = employeeRepository.backList(keyword, pageable);
		// 4. 附上每位員工的權限清單
		List<Map<String, Object>> employeeList = PageableUtil.toMutableList(employeePage);
		for (Map<String, Object> employee : employeeList) {
			Authority authority = new Authority();
			authority.setEmpId(String.valueOf(employee.get("EMP_ID")));
			employee.put("AUTH_LIST", authorityService.getAuthorityList(authority));
		}
		// 5. 封裝成 DataTables 回傳格式
		return PageableUtil.buildDataTable(employeePage, employeeList, draw);
	}

	public String getNextId() {
		return employeeDao.getNextId();
	}

	public void add(Employee employee) {
		employeeDao.add(employee);
	}

	public void update(Employee employee) {
		employeeDao.update(employee);
	}

	public void resign(Employee employee) {
		employeeDao.resign(employee);
	}

	public Employee getData(String empId) {
		// 查無資料時回傳空的 Employee（Controller 會直接取用欄位）
		return employeeRepository.findDataById(empId).orElseGet(Employee::new);
	}
	
	/** 可以選為直屬主管的員工：在職，且不是自己或自己的下屬；目前的主管即使已離職也保留 */
	public List<Map<String, Object>> managerOptions(String empId) {
		List<Map<String, Object>> employees = employeeRepository.findReportingLines();
		Map<Object, Object> managers = new HashMap<>();
		employees.forEach(employee -> managers.put(employee.get("EMP_ID"), employee.get("EMP_MANAGER_ID")));
		Object currentManager = managers.get(empId);
		return employees.stream()
				.filter(employee -> isActive(employee) || employee.get("EMP_ID").equals(currentManager))
				.filter(employee -> !reportsTo(employee.get("EMP_ID"), empId, managers))
				.toList();
	}

	/** 沒有主管，或主管在可以選的名單內 */
	public boolean canReportTo(String empId, String managerId) {
		return managerId == null || managerOptions(empId).stream().anyMatch(option -> managerId.equals(option.get("EMP_ID")));
	}

	private static boolean isActive(Map<String, Object> employee) {
		return "1".equals(String.valueOf(employee.get("EMP_STATUS")));
	}

	/** 從 employeeId 一路往上找主管，途中有沒有遇到 empId（自己也算） */
	private static boolean reportsTo(Object employeeId, String empId, Map<Object, Object> managers) {
		Set<Object> visited = new HashSet<>();
		for (Object id = employeeId; id != null && visited.add(id); id = managers.get(id)) {
			if (id.equals(empId)) {
				return true;
			}
		}
		return false;
	}

	public Employee login(Employee employee) {
		return employeeDao.login(employee);
	}

	public void updateTheme(Employee employee) {
		employeeDao.updateTheme(employee);
	}

	public List<Employee> findAllWithDepartment() {
		return employeeRepository.findAllWithDepartment();
	}
	
}
