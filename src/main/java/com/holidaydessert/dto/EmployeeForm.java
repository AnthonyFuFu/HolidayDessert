package com.holidaydessert.dto;

import org.springframework.util.StringUtils;

import com.holidaydessert.model.Employee;

/** 後台新增或修改員工資料，照片另外上傳 */
public record EmployeeForm(String empId, String empAccount, String empPassword, String deptId, String empName, String empPhone, String empEmail, String empJob, String empLevel, String empSalary, String empManagerId) {

	public Employee toEntity() {
		return Employee.builder()
				.empId(empId)
				.empAccount(empAccount)
				.empPassword(empPassword)
				.deptId(deptId)
				.empName(empName)
				.empPhone(empPhone)
				.empEmail(empEmail)
				.empJob(empJob)
				.empLevel(empLevel)
				.empSalary(empSalary)
				.empManagerId(StringUtils.hasText(empManagerId) ? empManagerId : null)
				.build();
	}

}
