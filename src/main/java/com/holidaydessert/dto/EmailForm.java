package com.holidaydessert.dto;

/** 只需要信箱的請求：檢查信箱、重寄驗證信、忘記密碼 */
public record EmailForm(String memEmail) {
}
