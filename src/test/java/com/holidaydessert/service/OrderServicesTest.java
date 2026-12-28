package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.holidaydessert.dao.MainOrderDao;
import com.holidaydessert.model.Cart;
import com.holidaydessert.model.MainOrder;
import com.holidaydessert.model.OrderDetail;
import com.holidaydessert.repository.CartRepository;
import com.holidaydessert.repository.MainOrderRepository;
import com.holidaydessert.repository.OrderDetailRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("訂單主檔、訂單明細與購物車資料")
class OrderServicesTest {

	private static final List<Map<String, Object>> ROWS = List.of(Map.of("ORD_ID", 1));

	@Nested
	@DisplayName("MainOrderService")
	class MainOrders {

		@Mock
		private MainOrderDao mainOrderDao;

		@Mock
		private MainOrderRepository mainOrderRepository;

		@InjectMocks
		private MainOrderService mainOrderService;

		@Test
		@DisplayName("會員的訂單：沒有時為 null")
		void getMemOrderList_returnsRowsOrNull() {
			when(mainOrderRepository.getMemOrderList(1)).thenReturn(ROWS);
			when(mainOrderRepository.getMemOrderList(2)).thenReturn(List.of());

			assertThat(mainOrderService.getMemOrderList(1)).isEqualTo(ROWS);
			assertThat(mainOrderService.getMemOrderList(2)).isNull();
		}

		@Test
		@DisplayName("後台清單、新增與修改")
		void back_delegates() {
			MainOrder order = new MainOrder();
			when(mainOrderRepository.backList(eq("王小明"), any())).thenReturn(new PageImpl<>(ROWS));

			assertThat(mainOrderService.list(Map.of("search[value]", "王小明"))).containsEntry("data", ROWS);
			mainOrderService.add(order);
			mainOrderService.update(order);
			verify(mainOrderRepository).save(order);
			verify(mainOrderDao).update(order);
		}
	}

	@Nested
	@DisplayName("OrderDetailService")
	class OrderDetails {

		@Mock
		private OrderDetailRepository orderDetailRepository;

		@InjectMocks
		private OrderDetailService orderDetailService;

		private final OrderDetail detail = OrderDetail.builder().ordId("1").build();

		@Test
		@DisplayName("訂單明細：沒有時為 null")
		void frontOrderDetails_returnsRowsOrNull() {
			when(orderDetailRepository.frontOrderDetails("1")).thenReturn(ROWS, List.of());

			assertThat(orderDetailService.frontOrderDetails(detail)).isEqualTo(ROWS);
			assertThat(orderDetailService.frontOrderDetails(detail)).isNull();
		}

		@Test
		@DisplayName("後台清單與新增")
		void back_delegates() {
			when(orderDetailRepository.backList(eq(""), any())).thenReturn(new PageImpl<>(ROWS));

			assertThat(orderDetailService.list(Map.of())).containsEntry("recordsTotal", 1L);
			orderDetailService.add(detail);
			verify(orderDetailRepository).save(detail);
		}
	}

	@Nested
	@DisplayName("CartService")
	class Carts {

		@Mock
		private CartRepository cartRepository;

		@InjectMocks
		private CartService cartService;

		private final Cart cart = Cart.builder().memId("1").pdId("10").cartPdQuantity(2).build();

		@Test
		@DisplayName("新增時補上複合主鍵")
		void insert_setsCompositeId() {
			cartService.insert(cart);

			assertThat(cart.getId()).isEqualTo(new Cart.CartId("1", "10"));
			verify(cartRepository).insert("1", "10", 2);
		}

		@Test
		@DisplayName("修改、刪除與查詢")
		void others_delegate() {
			when(cartRepository.frontList("1")).thenReturn(List.of(cart), List.of());
			when(cartRepository.backList(eq(""), any())).thenReturn(new PageImpl<>(List.of()));

			assertThat(cartService.frontList("1")).containsExactly(cart);
			assertThat(cartService.frontList("1")).isNull();
			assertThat(cartService.list(Map.of())).containsEntry("recordsTotal", 0L);
			cartService.update(cart);
			cartService.delete(cart);
			verify(cartRepository).update("1", "10", 2);
			verify(cartRepository).delete("1", "10");
		}
	}

}
