package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import com.holidaydessert.model.Ticket;
import com.holidaydessert.model.TicketType;
import com.holidaydessert.repository.MemberRepository;
import com.holidaydessert.repository.TicketTypeRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketSimulateService：後台搶票測試")
class TicketSimulateServiceTest {

	@Mock
	private TicketService ticketService;
	@Mock
	private TicketTypeRepository ticketTypeRepository;
	@Mock
	private MemberRepository memberRepository;
	@Mock
	private JdbcTemplate jdbcTemplate;

	@InjectMocks
	private TicketSimulateService simulateService;

	private void givenTicketWithOneZone() {
		Ticket ticket = new Ticket();
		ticket.setTicketName("演唱會");
		TicketType type = new TicketType();
		type.setTypeId(1);
		type.setTypeName("搖滾區");
		type.setTypeMaxPerPerson(4);
		when(ticketService.getData(1)).thenReturn(ticket);
		when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(type));
	}

	private List<Integer> members(int count) {
		return IntStream.rangeClosed(1, count).boxed().toList();
	}

	@Test
	@DisplayName("依結果分類統計人數與售出張數")
	void simulate_countsEachResult() throws Exception {
		givenTicketWithOneZone();
		when(memberRepository.findIdsByAccountPrefix(anyString())).thenReturn(members(6));
		String[] messages = { "搶票成功！", "搶票成功！", "票已售罄", "已超過個人購買上限", "系統繁忙請稍後再試", "其他狀況" };
		when(ticketService.purchaseTicket(eq(1), anyInt(), eq(2))).thenAnswer(call -> messages[call.<Integer>getArgument(1) - 1]);

		Map<String, Object> result = simulateService.simulate(1, 0, 6, 2);

		assertThat(result).containsEntry("users", 6).containsEntry("success", 2).containsEntry("ticketsSold", 4).containsEntry("soldOut", 1)
				.containsEntry("limitExceeded", 1).containsEntry("busy", 1).containsEntry("failed", 1).containsEntry("finished", true);
		verify(jdbcTemplate, never()).update(anyString(), any(Object[].class));
	}

	@Test
	@DisplayName("人數最多 50,000，不足的測試會員分批建立")
	void simulate_overMax_capsAndCreatesMembersInBatches() throws Exception {
		givenTicketWithOneZone();
		when(memberRepository.findIdsByAccountPrefix(anyString())).thenReturn(members(47_500), members(50_000));
		when(ticketService.purchaseTicket(anyInt(), anyInt(), anyInt())).thenReturn("票已售罄");

		Map<String, Object> result = simulateService.simulate(1, 0, 60_000, 1);

		assertThat(result).containsEntry("users", 50_000).containsEntry("soldOut", 50_000);
		// 缺 2,500 位，每批 1,000 位
		verify(jdbcTemplate, times(3)).update(startsWith("INSERT INTO holiday_dessert.member"), any(Object[].class));
	}

	@Test
	@DisplayName("查無活動或沒有分區時回報原因")
	void simulate_nothingToBuy_returnsError() throws Exception {
		assertThat(simulateService.simulate(9, 0, 10, 1)).containsEntry("error", "查無此活動");

		when(ticketService.getData(1)).thenReturn(new Ticket());
		assertThat(simulateService.simulate(1, 0, 10, 1)).containsEntry("error", "此活動尚無可搶的分區");
	}

	@Test
	@DisplayName("一次只能跑一場，結束後可以再跑")
	void simulate_alreadyRunning_rejects() throws Exception {
		CountDownLatch entered = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		when(ticketService.getData(1)).thenAnswer(call -> {
			entered.countDown();
			release.await(5, TimeUnit.SECONDS);
			return null;
		});
		CompletableFuture<Map<String, Object>> first = CompletableFuture.supplyAsync(() -> {
			try {
				return simulateService.simulate(1, 0, 10, 1);
			} catch (InterruptedException e) {
				throw new IllegalStateException(e);
			}
		});
		assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();

		assertThat(simulateService.simulate(1, 0, 10, 1).get("error").toString()).contains("進行中");

		release.countDown();
		assertThat(first.get(5, TimeUnit.SECONDS)).containsEntry("error", "查無此活動");
		assertThat(simulateService.simulate(1, 0, 10, 1)).containsEntry("error", "查無此活動");
	}

}
