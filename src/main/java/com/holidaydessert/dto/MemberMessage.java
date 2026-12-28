package com.holidaydessert.dto;

import com.holidaydessert.model.Member;

/** Kafka 發送範例收到的會員資料 */
public record MemberMessage(String memName, String memAccount, String memPassword, String memGender, String memPhone, String memEmail, String memAddress, String memBirthday, String memPicture, String memImage) {

	public Member toEntity() {
		Member member = new Member();
		member.setMemName(memName);
		member.setMemAccount(memAccount);
		member.setMemPassword(memPassword);
		member.setMemGender(memGender);
		member.setMemPhone(memPhone);
		member.setMemEmail(memEmail);
		member.setMemAddress(memAddress);
		member.setMemBirthday(memBirthday);
		member.setMemPicture(memPicture);
		member.setMemImage(memImage);
		return member;
	}

}
