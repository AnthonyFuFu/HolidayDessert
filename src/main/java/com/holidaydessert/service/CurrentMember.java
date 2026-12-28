package com.holidaydessert.service;

import org.springframework.stereotype.Component;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.model.ApiReturnObject;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** 目前登入的會員 */
@Component
@RequiredArgsConstructor
public class CurrentMember {

	private final ShopService shopService;

	/** 登入中的會員 ID；沒有登入，或登入後才被停權時丟出 401 */
	public Integer requireId(HttpServletRequest request) {
		Integer memId = FrontSession.memberId(request);
		if (memId == null || shopService.member(memId) == null) {
			throw new ShopException(ApiReturnObject.UNAUTHORIZED, "請先登入");
		}
		return memId;
	}

}
