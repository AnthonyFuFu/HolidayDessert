package com.holidaydessert.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 新增或修改行事曆。leave 為 true 是排休，要由主管審核；全天時只使用日期 */
public record ScheduleForm(
		@Size(max = 50, message = "標題最多 50 個字") String title,
		@NotNull(message = "請選擇員工") Integer empId,
		@NotNull(message = "請選擇開始時間") LocalDateTime start,
		@NotNull(message = "請選擇結束時間") LocalDateTime end,
		boolean allDay,
		String color,
		boolean leave) {
}
