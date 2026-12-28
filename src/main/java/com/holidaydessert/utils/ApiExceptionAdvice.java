package com.holidaydessert.utils;

import java.util.stream.Collectors;

import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.ShopException;

/** 把可以顯示給使用者看的錯誤轉成 JSON；排在處理所有例外的 ExceptionHandlerAdvice 之前 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionAdvice {

	@ExceptionHandler
	public ResponseEntity<ApiReturnObject> handle(ShopException e) {
		return error(e.getStatus(), e.getMessage());
	}

	/** 加了 @Valid 的資料檢查沒有通過 */
	@ExceptionHandler
	public ResponseEntity<ApiReturnObject> handle(MethodArgumentNotValidException e) {
		String message = e.getFieldErrors().stream()
				.map(DefaultMessageSourceResolvable::getDefaultMessage)
				.distinct()
				.collect(Collectors.joining("、"));
		return error(ApiReturnObject.BAD_REQUEST, message);
	}

	private static ResponseEntity<ApiReturnObject> error(int status, String message) {
		return ResponseEntity.status(status).body(new ApiReturnObject(status, message, null));
	}

}
