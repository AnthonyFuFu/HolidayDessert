package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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

import com.holidaydessert.dto.Recipient;
import com.holidaydessert.dto.RecipientForm;
import com.holidaydessert.model.ReceiptInformation;
import com.holidaydessert.repository.ReceiptInformationRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReceiptInformationService：常用收貨資訊")
class ReceiptInformationServiceTest {

	private static final Integer MEM_ID = 1;

	@Mock
	private ReceiptInformationRepository repository;

	@InjectMocks
	private ReceiptInformationService service;

	private static ReceiptInformation saved() {
		return ReceiptInformation.builder().rcpId(7).memId(MEM_ID).rcpName("林小晴").rcpPhone("0900000001").rcpAddress("桃園市").build();
	}

	@Test
	@DisplayName("有地址的是宅配，沒有地址的是超商取貨")
	void recipients_mapsDelivery() {
		ReceiptInformation store = ReceiptInformation.builder().rcpId(8).rcpName("林小晴").rcpPhone("0900000001").rcpCvs("楊梅門市").build();
		when(repository.findByMemIdOrderByRcpId(MEM_ID)).thenReturn(List.of(saved(), store));

		assertThat(service.recipients(MEM_ID)).containsExactly(
				new Recipient(7, "林小晴", "0900000001", Recipient.HOME_DELIVERY, "桃園市"),
				new Recipient(8, "林小晴", "0900000001", Recipient.STORE_PICKUP, "楊梅門市"));
	}

	@Test
	@DisplayName("新增時綁定登入的會員，並去除前後空白")
	void create_bindsMember() {
		when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		Recipient recipient = service.create(MEM_ID, new RecipientForm(" 林小晴 ", "0900000001", 0, " 楊梅門市 "));

		assertThat(recipient).isEqualTo(new Recipient(null, "林小晴", "0900000001", Recipient.STORE_PICKUP, "楊梅門市"));
		verify(repository).save(org.mockito.ArgumentMatchers.argThat(entity -> MEM_ID.equals(entity.getMemId()) && entity.getRcpAddress() == null));
	}

	@Test
	@DisplayName("超過 10 筆時不能再新增")
	void create_tooMany_isRejected() {
		when(repository.countByMemId(MEM_ID)).thenReturn(10L);

		assertThatThrownBy(() -> service.create(MEM_ID, new RecipientForm("林小晴", "0900000001", 1, "桃園市")))
				.isInstanceOf(ShopException.class).hasMessageContaining("最多 10 筆");
		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("改成超商取貨時清掉原本的地址")
	void update_toStorePickup_clearsAddress() {
		ReceiptInformation entity = saved();
		when(repository.findByRcpIdAndMemId(7, MEM_ID)).thenReturn(Optional.of(entity));
		when(repository.save(entity)).thenReturn(entity);

		service.update(MEM_ID, 7, new RecipientForm("陳柏宇", "0900000002", 0, "楊梅門市"));

		assertThat(entity.getRcpAddress()).isNull();
		assertThat(entity.getRcpCvs()).isEqualTo("楊梅門市");
		assertThat(entity.getRcpName()).isEqualTo("陳柏宇");
	}

	@Test
	@DisplayName("不能修改或刪除別人的資料")
	void notOwned_isNotFound() {
		when(repository.findByRcpIdAndMemId(7, 2)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.delete(2, 7)).isInstanceOf(ShopException.class).hasMessageContaining("找不到");
		verify(repository, never()).delete(any());
	}

	@Test
	@DisplayName("刪除自己的資料")
	void delete_owned_deletes() {
		ReceiptInformation entity = saved();
		when(repository.findByRcpIdAndMemId(7, MEM_ID)).thenReturn(Optional.of(entity));

		service.delete(MEM_ID, 7);

		verify(repository).delete(entity);
	}

	@Test
	@DisplayName("後台清單以 DataTables 格式回傳")
	void list_returnsDataTable() {
		when(repository.backList(eq("林"), any())).thenReturn(new PageImpl<>(List.of(Map.of("RCP_ID", 7))));

		assertThat(service.list(Map.of("draw", "1", "search[value]", "林"))).containsEntry("recordsTotal", 1L);
	}

}
