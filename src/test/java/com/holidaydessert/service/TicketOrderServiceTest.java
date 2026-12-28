package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.holidaydessert.model.TicketOrder;
import com.holidaydessert.repository.MemberRepository;
import com.holidaydessert.repository.TicketOrderRepository;
import com.holidaydessert.repository.TicketTypeRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketOrderService：票券訂單")
class TicketOrderServiceTest {

	@Mock
	private TicketTypeRepository ticketTypeRepository;
	@Mock
	private TicketOrderRepository ticketOrderRepository;
	@Mock
	private MemberRepository memberRepository;
	@Captor
	private ArgumentCaptor<TicketOrder> order;

	@InjectMocks
	private TicketOrderService ticketOrderService;

	@Test
	@DisplayName("扣減庫存後建立待付款訂單，金額為單價乘張數")
	void persistOrder_success_savesPendingOrder() {
		when(ticketTypeRepository.decrementRemaining(1, 2)).thenReturn(1);

		ticketOrderService.persistOrder(1, 101, 2, 3200, "1-1,1-2");

		verify(ticketOrderRepository).save(order.capture());
		assertThat(order.getValue().getTicketOrdAmount()).isEqualTo(6400);
		assertThat(order.getValue().getTicketOrdStatus()).isZero();
		assertThat(order.getValue().getTicketOrdSeats()).isEqualTo("1-1,1-2");
		assertThat(order.getValue().getTicketOrdExpire()).isAfter(LocalDateTime.now());
	}

	@Test
	@DisplayName("資料庫庫存不足時不建立訂單，避免超賣")
	void persistOrder_outOfStock_doesNotSave() {
		when(ticketTypeRepository.decrementRemaining(1, 2)).thenReturn(0);

		ticketOrderService.persistOrder(1, 101, 2, 3200, null);

		verifyNoInteractions(ticketOrderRepository);
	}

	@Test
	@DisplayName("寫入失敗時記錄補償，不往外拋出例外")
	void persistOrder_saveFails_isHandled() {
		when(ticketTypeRepository.decrementRemaining(1, 1)).thenReturn(1);
		when(ticketOrderRepository.save(any())).thenThrow(new IllegalStateException("db down"));

		assertThatCode(() -> ticketOrderService.persistOrder(1, 101, 1, 3200, null)).doesNotThrowAnyException();
	}

	@ParameterizedTest(name = "ticketId「{0}」→ {1}")
	@CsvSource({ "3, 3", "abc, 0" })
	@DisplayName("後台清單：活動 ID 不是數字時查全部")
	void list_parsesTicketId(String ticketId, int expected) {
		when(ticketOrderRepository.backList(eq(expected), eq(""), any())).thenReturn(new PageImpl<>(List.of(Map.of("TICKET_ORD_ID", 1))));

		assertThat(ticketOrderService.list(Map.of("ticketId", ticketId))).containsEntry("recordsTotal", 1L);
	}

}
