package com.holidaydessert.dto;

import com.holidaydessert.model.CompanyInformation;

/** 後台新增或修改店鋪資料 */
public record CompanyForm(String comId, String comName, String comAddress, String comPhone, String comMemo) {

	public CompanyInformation toEntity() {
		return CompanyInformation.builder()
				.comId(comId)
				.comName(comName)
				.comAddress(comAddress)
				.comPhone(comPhone)
				.comMemo(comMemo)
				.build();
	}

}
