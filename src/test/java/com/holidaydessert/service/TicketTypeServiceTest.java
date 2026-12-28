package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.holidaydessert.constant.TicketVenue;
import com.holidaydessert.model.Ticket;
import com.holidaydessert.model.TicketType;
import com.holidaydessert.repository.TicketOrderRepository;
import com.holidaydessert.repository.TicketTypeRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketTypeService：分區與座位")
class TicketTypeServiceTest {

	@Mock
	private TicketTypeRepository ticketTypeRepository;
	@Mock
	private TicketOrderRepository ticketOrderRepository;
	@Mock
	private StringRedisTemplate stringRedisTemplate;
	@Mock
	private ValueOperations<String, String> values;
	@Mock
	private ListOperations<String, String> lists;

	@InjectMocks
	private TicketTypeService ticketTypeService;

	private Ticket ticket;

	@BeforeEach
	void setUp() {
		ticket = new Ticket();
		ticket.setTicketId(1);
		lenient().when(stringRedisTemplate.opsForValue()).thenReturn(values);
		lenient().when(stringRedisTemplate.opsForList()).thenReturn(lists);
	}

	/** 2 排、每排 3 位，已售出 sold 張 */
	private TicketType seatZone(int sold) {
		TicketType type = form(2, 3, null);
		type.setTypeId(5);
		type.setTicket(ticket);
		type.setTypeQuantity(6);
		type.setTypeRemaining(6 - sold);
		return type;
	}

	private static TicketType form(Integer rows, Integer seatsPerRow, Integer quantity) {
		TicketType form = new TicketType();
		form.setTypeName("搖滾區");
		form.setTypePrice(3200);
		form.setTypeMaxPerPerson(4);
		form.setTypeRows(rows);
		form.setTypeSeatsPerRow(seatsPerRow);
		form.setTypeQuantity(quantity);
		return form;
	}

	@Test
	@DisplayName("依場地模板建立分區，剩餘票數等於座位數")
	void buildZones_createsOneTypePerZone() {
		TicketVenue venue = TicketVenue.of("TAIPEI_DOME");

		List<TicketType> types = ticketTypeService.buildZones(ticket, venue);

		assertThat(types).hasSameSizeAs(venue.getZones())
				.allSatisfy(type -> assertThat(type.getTypeRemaining()).isEqualTo(type.getTypeQuantity()));
		assertThat(types).extracting(TicketType::getTypeSort).startsWith(1, 2, 3);
	}

	@Nested
	@DisplayName("儲存分區")
	class SaveZone {

		@Test
		@DisplayName("新增有座位圖的分區：票數為排數乘每排座位")
		void saveZone_newSeatMap_calculatesQuantity() {
			when(ticketTypeRepository.findMaxSort(1)).thenReturn(2);

			assertThat(ticketTypeService.saveZone(form(2, 3, null), ticket)).isNull();
			verify(ticketTypeRepository).save(org.mockito.ArgumentMatchers.argThat(type -> type.getTypeQuantity() == 6
					&& type.getTypeRemaining() == 6 && type.getTypeSort() == 3 && "一般區".equals(type.getTypeArea())));
		}

		@Test
		@DisplayName("新增自由座：使用輸入的張數，不合法的顏色改用預設")
		void saveZone_freeSeating_usesQuantity() {
			TicketType form = form(null, null, 50);
			form.setTypeColor("red;}");

			assertThat(ticketTypeService.saveZone(form, ticket)).isNull();
			verify(ticketTypeRepository).save(org.mockito.ArgumentMatchers.argThat(type -> type.getTypeQuantity() == 50
					&& type.getTypeRows() == null && "#9e9e9e".equals(type.getTypeColor())));
		}

		@Test
		@DisplayName("修改時保留已售出的張數")
		void saveZone_update_keepsSold() {
			TicketType saved = seatZone(2);
			TicketType form = form(3, 3, null);
			form.setTypeId(5);
			form.setTypeColor("#1A237E");
			when(ticketTypeRepository.findById(5)).thenReturn(Optional.of(saved));

			assertThat(ticketTypeService.saveZone(form, ticket)).isNull();
			assertThat(saved.getTypeQuantity()).isEqualTo(9);
			assertThat(saved.getTypeRemaining()).isEqualTo(7);
			assertThat(saved.getTypeColor()).isEqualTo("#1A237E");
		}

		@Test
		@DisplayName("座位數少於已售出，或縮小已售出的座位圖時拒絕")
		void saveZone_shrinkBelowSold_rejects() {
			when(ticketTypeRepository.findById(5)).thenReturn(Optional.of(seatZone(4)));
			TicketType tooFew = form(1, 3, null);
			tooFew.setTypeId(5);
			TicketType fewerRows = form(1, 6, null);
			fewerRows.setTypeId(5);

			assertThat(ticketTypeService.saveZone(tooFew, ticket)).contains("不可少於已售出張數（4）");
			assertThat(ticketTypeService.saveZone(fewerRows, ticket)).contains("只能增加");
			verify(ticketTypeRepository, never()).save(any());
		}

		@Test
		@DisplayName("分區不屬於這個活動時拒絕")
		void saveZone_otherTicket_rejects() {
			Ticket other = new Ticket();
			other.setTicketId(2);
			TicketType form = form(2, 3, null);
			form.setTypeId(5);
			when(ticketTypeRepository.findById(5)).thenReturn(Optional.of(seatZone(0)));

			assertThat(ticketTypeService.saveZone(form, other)).isEqualTo("查無此分區");
		}

		@ParameterizedTest(name = "{6}")
		@CsvSource(nullValues = "null", value = {
				"null,   3200, 4, 2,    3,    null, 請輸入分區名稱",
				"搖滾區, -1,   4, 2,    3,    null, 票價不可小於 0",
				"搖滾區, 3200, 0, 2,    3,    null, 每人購買上限至少 1 張",
				"搖滾區, 3200, 4, 2,    null, null, 請輸入每排座位數",
				"搖滾區, 3200, 4, null, null, 0,    請輸入可售張數" })
		@DisplayName("欄位不正確時說明原因")
		void saveZone_invalid_returnsReason(String name, Integer price, Integer max, Integer rows, Integer seats, Integer quantity, String reason) {
			TicketType form = form(rows, seats, quantity);
			form.setTypeName(name);
			form.setTypePrice(price);
			form.setTypeMaxPerPerson(max);

			assertThat(ticketTypeService.saveZone(form, ticket)).isEqualTo(reason);
			verify(ticketTypeRepository, never()).save(any());
		}
	}

	@Test
	@DisplayName("已有訂單的分區不能刪除")
	void deleteZone_withOrders_rejects() {
		when(ticketOrderRepository.existsByTicketType_TypeId(5)).thenReturn(true, false);

		assertThat(ticketTypeService.deleteZone(5)).contains("無法刪除");
		verify(ticketTypeRepository, never()).deleteById(any());
		assertThat(ticketTypeService.deleteZone(5)).isNull();
		verify(ticketTypeRepository).deleteById(5);
	}

	@Test
	@DisplayName("座位圖清單：預熱時用 Redis 的剩餘數，否則用資料庫的")
	void listZones_prefersRedisRemaining() {
		when(ticketTypeRepository.findByTicketId(1)).thenReturn(List.of(seatZone(1)));
		when(values.get(anyString())).thenReturn("2", (String) null);

		assertThat(ticketTypeService.listZones(1).get(0)).containsEntry("typeRemaining", 2).containsEntry("typeSold", 4).containsEntry("initialized", true);
		assertThat(ticketTypeService.listZones(1).get(0)).containsEntry("typeRemaining", 5).containsEntry("initialized", false);
	}

	@Nested
	@DisplayName("座位明細")
	class Seats {

		@Test
		@DisplayName("可售座位排除已售出的，前排優先")
		void availableSeats_excludesSold() {
			when(ticketOrderRepository.findSoldSeats(5)).thenReturn(List.of("1-1,1-2", "2-3"));

			assertThat(ticketTypeService.availableSeats(seatZone(3))).containsExactly("1-3", "2-1", "2-2");
		}

		@Test
		@DisplayName("已預熱：不在座位池裡的都是已售出")
		void zoneSeats_warmed_usesPool() {
			when(ticketTypeRepository.findById(5)).thenReturn(Optional.of(seatZone(0)));
			when(stringRedisTemplate.hasKey(anyString())).thenReturn(true);
			when(lists.range(anyString(), anyLong(), anyLong())).thenReturn(List.of("1-1", "1-2", "1-3", "2-1"));

			assertThat(ticketTypeService.zoneSeats(5)).containsEntry("soldSeats", Set.of("2-2", "2-3"));
		}

		@Test
		@DisplayName("未預熱：以資料庫訂單為準")
		void zoneSeats_notWarmed_usesOrders() {
			when(ticketTypeRepository.findById(5)).thenReturn(Optional.of(seatZone(0)));
			when(ticketOrderRepository.findSoldSeats(5)).thenReturn(List.of("1-1"));

			assertThat(ticketTypeService.zoneSeats(5)).containsEntry("soldSeats", Set.of("1-1")).containsEntry("initialized", false);
		}

		@Test
		@DisplayName("分區不存在時為空，自由座沒有座位")
		void zoneSeats_missingOrFree_hasNoSeats() {
			when(ticketTypeRepository.findById(5)).thenReturn(Optional.empty(), Optional.of(form(null, null, 50)));

			assertThat(ticketTypeService.zoneSeats(5)).isEmpty();
			assertThat(ticketTypeService.zoneSeats(5)).containsEntry("seatMap", false).doesNotContainKey("soldSeats");
		}
	}

	@ParameterizedTest(name = "{0} → {1}")
	@CsvSource(nullValues = "null", value = { "'3-5,3-6', 3排5號、3排6號", "VIP, VIP", "null, ''" })
	@DisplayName("座位的顯示文字")
	void formatSeats_returnsReadableText(String seats, String expected) {
		assertThat(TicketTypeService.formatSeats(seats)).isEqualTo(expected);
	}

	@Test
	@DisplayName("儲存全部分區")
	void saveAll_delegates() {
		List<TicketType> types = List.of(seatZone(0));
		when(ticketTypeRepository.saveAll(types)).thenReturn(types);

		assertThat(ticketTypeService.saveAll(types)).isEqualTo(types);
	}

	@Test
	@DisplayName("查詢不存在的分區時為 null")
	void getData_missing_returnsNull() {
		assertThat(ticketTypeService.getData(5)).isNull();
	}

}
