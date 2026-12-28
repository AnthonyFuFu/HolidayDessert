package com.holidaydessert.constant;

import com.holidaydessert.model.Member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** 前台會員的登入狀態。只存會員 ID，資料每次從資料庫取得，才不會拿到過期或被竄改的內容 */
public final class FrontSession {

	public static final String MEMBER_ID = "frontMemberId";
	private static final int TIMEOUT_SECONDS = 12 * 60 * 60;

	private FrontSession() {
	}

	public static void login(HttpServletRequest request, Member member) {
		HttpSession session = request.getSession();
		request.changeSessionId(); // 登入後換新的 session ID，避免登入前的 ID 被沿用
		session.setAttribute(MEMBER_ID, member.getMemId());
		session.setMaxInactiveInterval(Math.max(session.getMaxInactiveInterval(), TIMEOUT_SECONDS));
	}

	/** 登入中的會員 ID，未登入時為 null */
	public static Integer memberId(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session == null ? null : (Integer) session.getAttribute(MEMBER_ID);
	}

}
