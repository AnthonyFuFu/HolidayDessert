package com.holidaydessert.dto;

import com.holidaydessert.model.EmpFunction;

/** 後台新增或修改後台功能 */
public record EmpFunctionForm(String funcId, String funcName, String funcLink, String funcStatus, String funcIcon) {

	public EmpFunction toEntity() {
		return EmpFunction.builder()
				.funcId(funcId)
				.funcName(funcName)
				.funcLink(funcLink)
				.funcStatus(funcStatus)
				.funcIcon(funcIcon)
				.build();
	}

}
