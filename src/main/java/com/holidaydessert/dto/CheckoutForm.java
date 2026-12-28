package com.holidaydessert.dto;

/** 結帳資料。delivery：0 超商取貨、1 宅配；payable：會員在畫面上看到的應付金額 */
public record CheckoutForm(String recipient, String phone, Integer delivery, String address, String note, Integer couponId, Integer payable) {
}
