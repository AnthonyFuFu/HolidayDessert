package com.holidaydessert.dto;

/** 修改密碼，會員與員工共用 */
public record PasswordChange(String current, String password) {
}
