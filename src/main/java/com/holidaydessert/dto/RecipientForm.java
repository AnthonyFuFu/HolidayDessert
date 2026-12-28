package com.holidaydessert.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 新增或修改常用收貨資訊。欄位與結帳相同，delivery：0 超商取貨、1 宅配 */
public record RecipientForm(
		@NotBlank(message = "請填寫收件人") @Size(max = 20, message = "收件人最多 20 個字") String name,
		@NotBlank(message = "請填寫聯絡電話") @Pattern(regexp = "\\s*|09\\d{8}|0\\d{1,2}-?\\d{6,8}", message = "聯絡電話格式不正確") String phone,
		@NotNull(message = "請選擇取貨方式") @Min(value = 0, message = "請選擇取貨方式") @Max(value = 1, message = "請選擇取貨方式") Integer delivery,
		@NotBlank(message = "請填寫收件地址或取貨門市") @Size(max = 100, message = "收件地址或取貨門市最多 100 個字") String address) {
}
