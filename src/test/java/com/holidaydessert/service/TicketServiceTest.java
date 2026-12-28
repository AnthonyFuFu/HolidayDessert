package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holidaydessert.constant.TicketConstant;
import com.holidaydessert.constant.TicketVenue;
import com.holidaydessert.kafka.TicketOrderProducer;
import com.holidaydessert.model.Ticket;
import com.holidaydessert.model.TicketType;
import com.holidaydessert.repository.TicketOrderRepository;
import com.holidaydessert.repository.TicketRepository;
import com.holidaydessert.repository.TicketTypeRepository;
import com.holidaydessert.utils.RedisLockUtil;

/** 流程與分支以 Mock 測試；Redis Lua 腳本的併發行為由 TicketSeckillIntegrationTest 驗證 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TicketService：搶票")
class TicketServiceTest {

	private static final String TICKET_NAME = "五月天演唱會";
	private static final Integer TYPE_ID = 1;
	private static final Integer MEM_ID = 101;
	private static final String REMAINING_KEY = String.format(TicketConstant.TICKET_REMAINING_KEY, TYPE_ID);

	@Mock
	private StringRedisTemplate stringRedisTemplate;
	@Mock
	private RedisTemplate<String, Object> redisTemplate;
	@Mock
	private ValueOperations<String, String> values;
	@Mock
	private ValueOperations<String, Object> objectValues;
	@Mock
	private HashOperations<String, Object, Object> hashes;
	@Mock
	private ListOperations<String, String> lists;
	@Mock
	private RedisLockUtil redisLockUtil;
	@Mock
	private TicketTypeRepository ticketTypeRepository;
	@Mock
	private TicketOrderService ticketOrderService;
	@Mock
	private TicketTypeService ticketTypeService;
	@Mock
	private TicketRepository ticketRepository;
	@Mock
	private TicketOrderRepository ticketOrderRepository;

	private TicketService ticketService;
	private Ticket ticket;
	private TicketType type;

	@BeforeEach
	void setUp() {
		// 兩個 RedisTemplate 型別相近，明確指定欄位，避免 @InjectMocks 注入錯誤
		ticketService = new TicketService();
		Map.of("stringRedisTemplate", stringRedisTemplate, "redisTemplate", redisTemplate, "redisLockUtil", redisLockUtil,
				"ticketTypeRepository", ticketTypeRepository, "ticketOrderService", ticketOrderService, "ticketTypeService", ticketTypeService,
				"ticketRepository", ticketRepository, "ticketOrderRepository", ticketOrderRepository, "objectMapper", new ObjectMapper().findAndRegisterModules())
				.forEach((field, value) -> ReflectionTestUtils.setField(ticketService, field, value));
		lenient().when(stringRedisTemplate.opsForValue()).thenReturn(values);
		lenient().when(stringRedisTemplate.opsForHash()).thenReturn(hashes);
		lenient().when(stringRedisTemplate.opsForList()).thenReturn(lists);
		lenient().when(redisTemplate.opsForValue()).thenReturn(objectValues);

		ticket = new Ticket();
		ticket.setTicketId(1);
		ticket.setTicketName(TICKET_NAME);
		ticket.setTicketStatus(1);
		ticket.setTicketStart(LocalDateTime.of(2027, 1, 1, 19, 0));
		ticket.setTicketSaleStart(LocalDateTime.of(2026, 12, 1, 12, 0));
		ticket.setTicketSaleEnd(LocalDateTime.of(2026, 12, 31, 12, 0));
		type = new TicketType();
		type.setTypeId(TYPE_ID);
		type.setTicket(ticket);
		type.setTypeName("搖滾區");
		type.setTypePrice(3200);
		type.setTypeMaxPerPerson(4);
		type.setTypeRemaining(10);
	}

	/** 完成預熱，Redis 剩餘 10 張 */
	private void givenWarmedUp() {
		when(redisLockUtil.lock(anyString(), anyString(), anyLong())).thenReturn(true);
		when(ticketTypeRepository.findByTicketName(TICKET_NAME)).thenReturn(List.of(type));
		when(values.setIfAbsent(REMAINING_KEY, "10")).thenReturn(true);
		ticketService.initTickets(TICKET_NAME);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private void givenScriptResult(List result) {
		lenient().when(hashes.get(anyString(), eq(TicketConstant.FIELD_TYPE_MAX_PER_PERSON))).thenReturn("4");
		lenient().when(hashes.get(anyString(), eq(TicketConstant.FIELD_TYPE_PRICE))).thenReturn("3200");
		when(stringRedisTemplate.execute(eq(TicketConstant.PURCHASE_SCRIPT), anyList(), any(Object[].class))).thenReturn(result);
	}

	@Nested
	@DisplayName("售票前初始化")
	class InitTickets {

		@Test
		@DisplayName("寫入票種資訊與剩餘數，最後釋放鎖")
		void initTickets_success_warmsUpAndUnlocks() {
			givenWarmedUp();

			verify(hashes).putAll(anyString(), anyMap());
			verify(redisLockUtil).unlock(anyString(), anyString());
		}

		@Test
		@DisplayName("有座位圖的票種會建立座位池")
		void initTickets_withSeatMap_buildsSeatPool() {
			type.setTypeRows(1);
			type.setTypeSeatsPerRow(2);
			when(ticketTypeService.availableSeats(type)).thenReturn(List.of("1-1", "1-2"));

			givenWarmedUp();

			verify(lists).rightPushAll(anyString(), eq(List.of("1-1", "1-2")));
		}

		@Test
		@DisplayName("已經預熱過時不覆蓋 Redis 的剩餘數")
		void initTickets_alreadyWarmed_keepsRemaining() {
			when(redisLockUtil.lock(anyString(), anyString(), anyLong())).thenReturn(true);
			when(ticketTypeRepository.findByTicketName(TICKET_NAME)).thenReturn(List.of(type));
			when(values.setIfAbsent(REMAINING_KEY, "10")).thenReturn(false);
			when(values.get(REMAINING_KEY)).thenReturn("3");

			assertThat(ticketService.initTickets(TICKET_NAME)).contains("預熱完成");
			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 4)).as("本地計數器同步為 3").isEqualTo("票已售罄");
		}

		@Test
		@DisplayName("其他人正在初始化時拒絕")
		void initTickets_locked_rejects() {
			when(redisLockUtil.lock(anyString(), anyString(), anyLong())).thenReturn(false);

			assertThat(ticketService.initTickets(TICKET_NAME)).contains("進行中");
			verifyNoInteractions(ticketTypeRepository);
		}

		@Test
		@DisplayName("找不到活動時說明原因並釋放鎖")
		void initTickets_unknown_returnsMessage() {
			when(redisLockUtil.lock(anyString(), anyString(), anyLong())).thenReturn(true);
			when(ticketTypeRepository.findByTicketName("不存在")).thenReturn(List.of());

			assertThat(ticketService.initTickets("不存在")).contains("找不到活動");
			verify(redisLockUtil).unlock(anyString(), anyString());
		}
	}

	@Nested
	@DisplayName("購票")
	class Purchase {

		@Test
		@DisplayName("成功：回傳剩餘票數與座位，並以當下票價寫入訂單")
		void purchase_success_persistsOrder() {
			givenWarmedUp();
			givenScriptResult(List.of("8", "1-1", "1-2"));

			String message = ticketService.purchaseTicket(TYPE_ID, MEM_ID, 2);

			assertThat(message).contains("搶票成功", "剩餘票數：8", "1排1號、1排2號");
			verify(ticketOrderService).persistOrder(TYPE_ID, MEM_ID, 2, 3200, "1-1,1-2");
		}

		@Test
		@DisplayName("啟用 Kafka 時改由訊息佇列寫入訂單")
		void purchase_withKafka_sendsMessage() {
			TicketOrderProducer producer = mock(TicketOrderProducer.class);
			ReflectionTestUtils.setField(ticketService, "ticketOrderProducer", producer);
			givenWarmedUp();
			givenScriptResult(List.of("9"));

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).contains("搶票成功").doesNotContain("座位");
			verify(producer).sendOrder(eq(TYPE_ID), eq(MEM_ID), eq(1), eq(3200), isNull());
			verifyNoInteractions(ticketOrderService);
		}

		@ParameterizedTest
		@NullSource
		@ValueSource(ints = { 0, -1, -100 })
		@DisplayName("張數為 0、負數或空值時拒絕，不會動到 Redis")
		void purchase_invalidQuantity_rejects(Integer quantity) {
			givenWarmedUp();
			clearInvocations(stringRedisTemplate);

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, quantity)).isEqualTo("購買張數至少 1 張");
			verifyNoInteractions(stringRedisTemplate, ticketOrderService);
		}

		@Test
		@DisplayName("還沒預熱時不能購買")
		void purchase_notWarmed_rejects() {
			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).contains("停止售票");
		}

		@Test
		@DisplayName("本地計數器不足時直接回覆售罄，不查 Redis")
		void purchase_localSoldOut_failsFast() {
			givenWarmedUp();

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 11)).isEqualTo("票已售罄");
			verify(hashes, never()).get(anyString(), any());
		}

		@Test
		@DisplayName("Redis 確認售罄後，之後的請求在本地就擋下")
		void purchase_redisSoldOut_marksLocalSoldOut() {
			givenWarmedUp();
			givenScriptResult(List.of("-1"));

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).isEqualTo("票已售罄");
			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).isEqualTo("票已售罄");
			verify(stringRedisTemplate).execute(eq(TicketConstant.PURCHASE_SCRIPT), anyList(), any(Object[].class));
			verifyNoInteractions(ticketOrderService);
		}

		@Test
		@DisplayName("剩 2 張時想買 4 張的人被拒，之後只買 1 張的人仍買得到")
		void purchase_notEnoughForOne_keepsRestAvailable() {
			givenWarmedUp();
			givenScriptResult(List.of("-1"));
			when(values.get(REMAINING_KEY)).thenReturn("2");
			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 4)).isEqualTo("票已售罄");

			givenScriptResult(List.of("1"));
			assertThat(ticketService.purchaseTicket(TYPE_ID, 102, 1)).contains("搶票成功");
			assertThat(ticketService.purchaseTicket(TYPE_ID, 103, 4)).as("本地已知不夠 4 張，不再查 Redis").isEqualTo("票已售罄");
			verify(stringRedisTemplate, times(2)).execute(eq(TicketConstant.PURCHASE_SCRIPT), anyList(), any(Object[].class));
		}

		@Test
		@DisplayName("超過個人上限時拒絕，不建立訂單")
		void purchase_overLimit_rejects() {
			givenWarmedUp();
			givenScriptResult(List.of("-2"));

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 3)).contains("個人購買上限", "4 張");
			verifyNoInteractions(ticketOrderService);
		}

		@Test
		@DisplayName("票種資訊過期時請管理員重新初始化")
		void purchase_infoExpired_rejects() {
			givenWarmedUp();
			when(hashes.get(anyString(), eq(TicketConstant.FIELD_TYPE_MAX_PER_PERSON))).thenReturn(null);

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).contains("已過期");
		}

		@Test
		@DisplayName("剩餘票數：未預熱時為 0")
		void remainCount_returnsCountOrZero() {
			when(values.get(REMAINING_KEY)).thenReturn("7", (String) null);

			assertThat(ticketService.remainCount(TYPE_ID)).isEqualTo(7);
			assertThat(ticketService.remainCount(TYPE_ID)).isZero();
		}
	}

	@Nested
	@DisplayName("後台活動管理")
	class Manage {

		@Test
		@DisplayName("新增活動時依場地建立分區與票數")
		void add_valid_createsZones() {
			ticket.setTicketVenue("TAIPEI_DOME");
			when(ticketRepository.save(ticket)).thenReturn(ticket);

			assertThat(ticketService.add(ticket)).isNull();
			assertThat(ticket.getTicketQuantity()).isEqualTo(TicketVenue.of("TAIPEI_DOME").getCapacity());
			verify(ticketTypeService).saveAll(any());
		}

		@Test
		@DisplayName("活動名稱重複時不能新增")
		void add_duplicateName_rejects() {
			when(ticketRepository.existsByTicketName(TICKET_NAME)).thenReturn(true);

			assertThat(ticketService.add(ticket)).isEqualTo("活動名稱已存在");
			verify(ticketRepository, never()).save(any());
		}

		@Test
		@DisplayName("必填欄位與售票期間檢查")
		void add_invalid_returnsReason() {
			assertThat(addWith(t -> t.setTicketName(" "))).isEqualTo("請輸入活動名稱");
			ticket.setTicketName(TICKET_NAME);
			assertThat(addWith(t -> t.setTicketSaleEnd(t.getTicketSaleStart().minusDays(1)))).contains("不得大於");
			assertThat(addWith(t -> t.setTicketSaleEnd(null))).isEqualTo("請選擇售票期間");
			assertThat(addWith(t -> t.setTicketStart(null))).isEqualTo("請選擇活動時間");
			verifyNoInteractions(ticketRepository);
		}

		private String addWith(Consumer<Ticket> change) {
			change.accept(ticket);
			return ticketService.add(ticket);
		}

		@Test
		@DisplayName("修改活動")
		void update_valid_saves() {
			when(ticketRepository.findById(1)).thenReturn(Optional.of(new Ticket()));

			assertThat(ticketService.update(ticket)).isNull();
			verify(ticketRepository).save(any());
		}

		@Test
		@DisplayName("修改不存在的活動或改成重複的名稱時拒絕")
		void update_invalid_rejects() {
			when(ticketRepository.findById(1)).thenReturn(Optional.empty(), Optional.of(new Ticket()));
			when(ticketRepository.existsByTicketNameAndTicketIdNot(TICKET_NAME, 1)).thenReturn(true);

			assertThat(ticketService.update(ticket)).isEqualTo("查無此活動");
			assertThat(ticketService.update(ticket)).isEqualTo("活動名稱已存在");
			verify(ticketRepository, never()).save(any());
		}

		@Test
		@DisplayName("後台清單附上場地名稱與預熱數量")
		void list_addsVenueAndWarmedTypes() {
			when(ticketRepository.backList(eq(""), any())).thenReturn(new PageImpl<>(List.of(Map.of("TICKET_ID", 1, "TICKET_VENUE", "TAIPEI_DOME"))));
			when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(type));
			when(stringRedisTemplate.hasKey(REMAINING_KEY)).thenReturn(true);

			assertThat(ticketService.list(Map.of()).get("data")).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST).first()
					.asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
					.containsEntry("WARMED_TYPES", 1).containsEntry("VENUE_NAME", TicketVenue.of("TAIPEI_DOME").getVenueName());
		}

		@Test
		@DisplayName("重新加總活動票數")
		void refreshQuantity_delegates() {
			ticketService.refreshQuantity(1);

			verify(ticketRepository).refreshQuantity(1);
		}
	}

	@Nested
	@DisplayName("預熱狀態")
	class WarmUp {

		@Test
		@DisplayName("預熱票種的剩餘數加總；沒有預熱時為 -1")
		void warmedRemaining_sumsOrMinusOne() {
			when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(type));
			when(values.get(REMAINING_KEY)).thenReturn("6", (String) null);

			assertThat(ticketService.warmedRemaining(1)).isEqualTo(6);
			assertThat(ticketService.warmedRemaining(1)).isEqualTo(-1);
		}

		@Test
		@DisplayName("關閉預熱後停止售票")
		void closeWarmUp_stopsSelling() {
			givenWarmedUp();
			when(ticketRepository.findById(1)).thenReturn(Optional.of(ticket));
			when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(type));
			when(values.get(REMAINING_KEY)).thenReturn("5");

			assertThat(ticketService.closeWarmUp(1, "手動")).contains("共 1 個票種");
			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).contains("停止售票");
		}

		@Test
		@DisplayName("售罄後關閉預熱，仍回覆售罄")
		void closeWarmUp_soldOut_keepsSoldOut() {
			when(ticketRepository.findById(1)).thenReturn(Optional.of(ticket));
			when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(type));
			when(values.get(REMAINING_KEY)).thenReturn("0");

			ticketService.closeWarmUp(1, "售罄");

			assertThat(ticketService.purchaseTicket(TYPE_ID, MEM_ID, 1)).isEqualTo("票已售罄");
		}

		@Test
		@DisplayName("沒有預熱或活動不存在時說明原因")
		void closeWarmUp_nothingToClose_returnsReason() {
			when(ticketRepository.findById(1)).thenReturn(Optional.of(ticket), Optional.empty());

			assertThat(ticketService.closeWarmUp(1, "手動")).contains("未預熱");
			assertThat(ticketService.closeWarmUp(1, "手動")).isEqualTo("查無此活動");
		}

		@Test
		@DisplayName("重置：刪除訂單、清除快取後重新預熱")
		void resetTicket_deletesOrdersAndWarmsUp() {
			@SuppressWarnings("unchecked")
			Cursor<String> cursor = mock(Cursor.class);
			doAnswer(invocation -> {
				invocation.<Consumer<String>>getArgument(0).accept("ticket:user:count:1:101");
				return null;
			}).when(cursor).forEachRemaining(any());
			when(stringRedisTemplate.scan(any(ScanOptions.class))).thenReturn(cursor);
			when(ticketRepository.findById(1)).thenReturn(Optional.of(ticket));
			when(ticketOrderRepository.deleteByTicketId(1)).thenReturn(3);
			when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(type));
			when(redisLockUtil.lock(anyString(), anyString(), anyLong())).thenReturn(true);
			when(ticketTypeRepository.findByTicketName(TICKET_NAME)).thenReturn(List.of(type));

			assertThat(ticketService.resetTicket(1)).contains("刪除訂單 3 筆", "預熱完成");
			verify(ticketTypeRepository).resetRemainingByTicketId(1);
			verify(stringRedisTemplate).delete(List.of("ticket:user:count:1:101"));
		}

		@Test
		@DisplayName("重置不存在的活動")
		void resetTicket_unknown_returnsReason() {
			when(ticketRepository.findById(anyInt())).thenReturn(Optional.empty());

			assertThat(ticketService.resetTicket(99)).isEqualTo("查無此活動");
			verifyNoInteractions(ticketOrderRepository);
		}
	}

	@Nested
	@DisplayName("活動快取")
	class Cache {

		private final String key = String.format(TicketConstant.TICKET_ID_KEY, 1);

		@Test
		@DisplayName("存入、取出與刪除")
		void cache_roundTrip() {
			when(objectValues.get(key)).thenReturn(ticket);

			ticketService.saveToRedis(ticket);
			assertThat(ticketService.getFromRedis(1L).getTicketName()).isEqualTo(TICKET_NAME);
			ticketService.deleteFromRedis(1L);

			verify(objectValues).set(key, ticket);
			verify(redisTemplate).delete(key);
		}

		@Test
		@DisplayName("沒有快取或內容不能轉換時為 null")
		void getFromRedis_missingOrBroken_returnsNull() {
			when(objectValues.get(key)).thenReturn(null, "不是活動");

			assertThat(ticketService.getFromRedis(1L)).isNull();
			assertThat(ticketService.getFromRedis(1L)).isNull();
		}
	}

}
