package com.holidaydessert.service;

import lombok.Getter;

/** 可以直接顯示給會員看的錯誤；status 是 ApiReturnObject 的代碼，也是 HTTP 狀態碼 */
@Getter
public class ShopException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final int status;

	public ShopException(int status, String message) {
		super(message);
		this.status = status;
	}

}
