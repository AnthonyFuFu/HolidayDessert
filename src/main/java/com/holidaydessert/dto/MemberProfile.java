package com.holidaydessert.dto;

/** 會員可以自己修改的個人資料 */
public record MemberProfile(String memName, String memPhone, String memGender, String memAddress, String memBirthday) {
}
