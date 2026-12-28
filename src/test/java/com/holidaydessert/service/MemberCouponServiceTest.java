package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.holidaydessert.dao.MemberCouponDao;
import com.holidaydessert.model.Coupon;
import com.holidaydessert.model.Member;
import com.holidaydessert.model.MemberCoupon;
import com.holidaydessert.repository.MemberCouponRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("MemberCouponService：會員優惠券")
class MemberCouponServiceTest {

	@Mock
	private MemberCouponDao memberCouponDao;

	@Mock
	private MemberCouponRepository memberCouponRepository;

	@InjectMocks
	private MemberCouponService memberCouponService;

	private final Coupon coupon = Coupon.builder().cpId("2").build();
	private final Member member = Member.builder().memId(1).build();

	@Test
	@DisplayName("會員領取一天、一週與一個月的優惠券")
	void receive_savesForMember() {
		memberCouponService.receiveOneDayCoupon(coupon, member);
		memberCouponService.receiveOneWeekCoupon(coupon, member);
		memberCouponService.receiveOneMonthCoupon(coupon, member);

		verify(memberCouponRepository).receiveOneDayCoupon(1, "2");
		verify(memberCouponRepository).receiveOneWeekCoupon(1, "2");
		verify(memberCouponRepository).receiveOneMonthCoupon(1, "2");
	}

	@Test
	@DisplayName("使用優惠券")
	void useCoupon_updatesStatus() {
		memberCouponService.useCoupon(MemberCoupon.builder().memCpId("7").build());

		verify(memberCouponRepository).useCoupon("7");
	}

	@Test
	@DisplayName("會員的優惠券：沒有時為 null")
	void listMemberCoupon_returnsRowsOrNull() {
		when(memberCouponRepository.listMemberCoupon("1")).thenReturn(List.of(Map.of("MEM_CP_ID", 7)), List.of());

		assertThat(memberCouponService.listMemberCoupon("1")).hasSize(1);
		assertThat(memberCouponService.listMemberCoupon("1")).isNull();
	}

	@Test
	@DisplayName("後台清單與批次發放")
	void back_delegates() {
		String[] members = { "1", "2" };
		when(memberCouponRepository.backList(eq(""), any())).thenReturn(new PageImpl<>(List.of()));

		assertThat(memberCouponService.list(Map.of())).containsEntry("recordsTotal", 0L);
		memberCouponService.batchAddOneDayCoupon(coupon, members);
		memberCouponService.batchAddOneWeekCoupon(coupon, members);
		verify(memberCouponDao).batchAddOneDayCoupon(coupon, members);
		verify(memberCouponDao).batchAddOneWeekCoupon(coupon, members);
	}

}
