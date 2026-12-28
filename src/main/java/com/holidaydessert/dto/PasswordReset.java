package com.holidaydessert.dto;

/** 用信件中的驗證碼設定新密碼 */
public record PasswordReset(String code, String password) {
}
