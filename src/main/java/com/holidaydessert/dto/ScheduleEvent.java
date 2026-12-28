package com.holidaydessert.dto;

/** 行事曆上的一筆行程或假單，can 開頭的欄位是登入的人可以做的事 */
public record ScheduleEvent(Integer id, String title, String start, String end, boolean allDay, String color,
		boolean leave, LeaveStatus status, Integer empId, String empName,
		boolean canEdit, boolean canDelete, boolean canReview) {

	/** 假單的審核狀態，行程沒有狀態 */
	public enum LeaveStatus {
		PENDING, APPROVED, REJECTED
	}

}
