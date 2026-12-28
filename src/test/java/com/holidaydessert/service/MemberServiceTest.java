package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.holidaydessert.model.Member;
import com.holidaydessert.repository.MemberRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberService：會員")
class MemberServiceTest {

	@Mock
	private MemberRepository memberRepository;

	@Captor
	private ArgumentCaptor<Pageable> pageable;

	@InjectMocks
	private MemberService memberService;

	private final Member member = Member.builder().memId(1).memEmail("demo@example.com").memPassword("secret").memVerificationCode("code").build();

	@Test
	@DisplayName("帳號密碼正確時回傳會員")
	void login_correct_returnsMember() {
		when(memberRepository.findByMemEmailAndMemPassword("demo@example.com", "secret")).thenReturn(Optional.of(member));

		assertThat(memberService.login("demo@example.com", "secret")).containsSame(member);
	}

	@Test
	@DisplayName("帳號密碼錯誤時回傳空值")
	void login_wrong_returnsEmpty() {
		when(memberRepository.findByMemEmailAndMemPassword(any(), any())).thenReturn(Optional.empty());

		assertThat(memberService.login("demo@example.com", "wrong")).isEmpty();
	}

	@Test
	@DisplayName("以信箱與 Google 帳號查詢")
	void find_byEmailAndGoogleUid() {
		when(memberRepository.findByMemEmail("demo@example.com")).thenReturn(Optional.empty());
		when(memberRepository.findByMemGoogleUid("google-1")).thenReturn(Optional.of(member));

		assertThat(memberService.findByEmail("demo@example.com")).isEmpty();
		assertThat(memberService.getDataByGoogleUid("google-1")).containsSame(member);
	}

	@Test
	@DisplayName("註冊、修改與驗證都寫入資料庫")
	void writes_delegateToRepository() {
		memberService.register(member);
		memberService.verificationEmail(member);
		memberService.updateVerification(member);
		memberService.updatePassword(member);
		memberService.edit(member);

		verify(memberRepository).save(member);
		verify(memberRepository).verificationEmail(1);
		verify(memberRepository).updateVerification(1, "code");
		verify(memberRepository).updatePassword(1, "secret");
		verify(memberRepository).edit(eq(1), any(), any(), eq("secret"), any(), any(), eq("demo@example.com"), any(), any(), any(), any());
	}

	@Test
	@DisplayName("後台清單：依參數換頁並以 DataTables 格式回傳")
	void list_returnsDataTable() {
		when(memberRepository.backList(eq("小晴"), pageable.capture()))
				.thenReturn(new PageImpl<>(List.of(Map.of("MEM_ID", 1)), PageRequest.of(2, 10), 21));

		Map<String, Object> result = memberService.list(Map.of("draw", "3", "start", "20", "length", "10", "search[value]", " 小晴 "));

		assertThat(result).containsEntry("draw", 3).containsEntry("recordsTotal", 21L);
		assertThat(pageable.getValue().getPageNumber()).isEqualTo(2);
	}

	@Test
	@DisplayName("發放優惠券清單：輸入數字時視為消費金額")
	void issueCouponList_numericKeyword_filtersByExpense() {
		when(memberRepository.issueCouponList(eq("500"), eq(500L), any())).thenReturn(new PageImpl<>(List.of()));
		when(memberRepository.issueCouponList(eq("小晴"), eq(null), any())).thenReturn(new PageImpl<>(List.of(Map.of("MEM_ID", 1))));

		assertThat(memberService.issueCouponList(Map.of("search[value]", "500"))).containsEntry("recordsTotal", 0L);
		assertThat(memberService.issueCouponList(Map.of("search[value]", "小晴"))).containsEntry("recordsTotal", 1L);
	}

}
