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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.holidaydessert.dao.CouponDao;
import com.holidaydessert.model.Coupon;
import com.holidaydessert.repository.CouponRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("CouponService：優惠券種類")
class CouponServiceTest {

	@Mock
	private CouponRepository couponRepository;

	@Mock
	private CouponDao couponDao;

	@InjectMocks
	private CouponService couponService;

	private final Coupon coupon = Coupon.builder().cpId("1").cpName("50元購物金").build();

	@Test
	@DisplayName("查得到時回傳優惠券，查不到時回傳空的 Coupon")
	void getData_returnsCouponOrEmpty() {
		when(couponRepository.findDataById("1")).thenReturn(Optional.of(coupon), Optional.empty());

		assertThat(couponService.getData(coupon)).isSameAs(coupon);
		assertThat(couponService.getData(coupon).getCpId()).isNull();
	}

	@Test
	@DisplayName("後台清單以 DataTables 格式回傳")
	void list_returnsDataTable() {
		when(couponRepository.backList(eq("50"), any())).thenReturn(new PageImpl<>(List.of(Map.of("CP_ID", 1))));
		when(couponDao.getList()).thenReturn(List.of());

		assertThat(couponService.list(Map.of("search[value]", "50"))).containsEntry("recordsFiltered", 1L);
		assertThat(couponService.getList()).isEmpty();
	}

	@Test
	@DisplayName("新增、修改與下架")
	void writes_delegateToDao() {
		couponService.add(coupon);
		couponService.update(coupon);
		couponService.takeDown(coupon);

		verify(couponDao).add(coupon);
		verify(couponDao).update(coupon);
		verify(couponDao).takeDown(coupon);
	}

}
