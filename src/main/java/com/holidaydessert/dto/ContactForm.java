package com.holidaydessert.dto;

/** 聯絡我們。不接受送單 ID，避免覆蓋別人的送單 */
public record ContactForm(String formPhone, String formEmail, String formContent, String formCreateBy) {
}
