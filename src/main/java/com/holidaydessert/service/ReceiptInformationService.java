package com.holidaydessert.service;

import static com.holidaydessert.model.ApiReturnObject.CONFLICT;
import static com.holidaydessert.model.ApiReturnObject.NOT_FOUND;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.holidaydessert.constant.SortFieldsConstant;
import com.holidaydessert.dto.Recipient;
import com.holidaydessert.dto.RecipientForm;
import com.holidaydessert.model.ReceiptInformation;
import com.holidaydessert.repository.ReceiptInformationRepository;
import com.holidaydessert.utils.PageableUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReceiptInformationService {

	private static final int MAX_PER_MEMBER = 10;

	private final ReceiptInformationRepository receiptInformationRepository;

	// =============================================
	// back
	// =============================================
	public Map<String, Object> list(Map<String, String> dataTableParams) {
		// 1. 取得 DataTables 參數
		String keyword = PageableUtil.getSearchValue(dataTableParams);
		String draw = PageableUtil.getDraw(dataTableParams);
		// 2. 建立分頁與排序（start / length / order）
		Pageable pageable = PageableUtil.buildDataTablePageable(
				dataTableParams,
				SortFieldsConstant.RECEIPT_TABLE,
				SortFieldsConstant.RECEIPT_DEFAULT,
				Sort.Direction.ASC
		);
		// 3. 查詢資料
		Page<Map<String, Object>> receiptInformationPage = receiptInformationRepository.backList(keyword, pageable);
		// 4. 封裝成 DataTables 回傳格式
		return PageableUtil.buildDataTable(receiptInformationPage, PageableUtil.toMutableList(receiptInformationPage), draw);
	}

	// =============================================
	// front：會員只能看到、修改自己的資料
	// =============================================
	public List<Recipient> recipients(Integer memId) {
		return receiptInformationRepository.findByMemIdOrderByRcpId(memId).stream().map(Recipient::from).toList();
	}

	@Transactional
	public Recipient create(Integer memId, RecipientForm form) {
		if (receiptInformationRepository.countByMemId(memId) >= MAX_PER_MEMBER) {
			throw new ShopException(CONFLICT, "常用收貨資訊最多 " + MAX_PER_MEMBER + " 筆");
		}
		ReceiptInformation recipient = new ReceiptInformation();
		recipient.setMemId(memId);
		apply(form, recipient);
		return Recipient.from(receiptInformationRepository.save(recipient));
	}

	@Transactional
	public Recipient update(Integer memId, Integer rcpId, RecipientForm form) {
		ReceiptInformation recipient = find(memId, rcpId);
		apply(form, recipient);
		return Recipient.from(receiptInformationRepository.save(recipient));
	}

	@Transactional
	public void delete(Integer memId, Integer rcpId) {
		receiptInformationRepository.delete(find(memId, rcpId));
	}

	private ReceiptInformation find(Integer memId, Integer rcpId) {
		return receiptInformationRepository.findByRcpIdAndMemId(rcpId, memId)
				.orElseThrow(() -> new ShopException(NOT_FOUND, "找不到這筆收貨資訊"));
	}

	private static void apply(RecipientForm form, ReceiptInformation recipient) {
		boolean homeDelivery = form.delivery() == Recipient.HOME_DELIVERY;
		String address = form.address().trim();
		recipient.setRcpName(form.name().trim());
		recipient.setRcpPhone(form.phone());
		recipient.setRcpAddress(homeDelivery ? address : null);
		recipient.setRcpCvs(homeDelivery ? null : address);
	}

}
