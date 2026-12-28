package com.holidaydessert.dto;

import com.holidaydessert.model.Department;

/** 後台新增或修改部門 */
public record DepartmentForm(String deptId, String deptName, String deptLoc) {

	public Department toEntity() {
		return Department.builder()
				.deptId(deptId)
				.deptName(deptName)
				.deptLoc(deptLoc)
				.build();
	}

}
