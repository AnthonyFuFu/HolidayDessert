package com.holidaydessert.dto;

/** 註冊時只接受這些欄位；會員 ID、狀態、Google 帳號等不能由前端指定 */
public record RegisterForm(String memName, String memPhone, String memEmail, String memPassword) {
}
