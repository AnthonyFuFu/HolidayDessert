package com.holidaydessert.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.dto.RecipientForm;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.CurrentMember;
import com.holidaydessert.service.ReceiptInformationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** 會員的常用收貨資訊，以 GET、POST、PUT、DELETE 對應查詢、新增、修改、刪除（RESTful） */
@RestController
@RequestMapping("/shop/recipients")
@Tag(name = "常用收貨資訊")
@RequiredArgsConstructor
public class RecipientController {

	private final ReceiptInformationService receiptInformationService;

	private final CurrentMember currentMember;

	@GetMapping
	@Operation(summary = "我的常用收貨資訊")
	public ResponseEntity<ApiReturnObject> list(HttpServletRequest request) {
		Integer memId = currentMember.requireId(request);
		return ResponseEntity.ok(ApiReturnObject.success("取得成功", receiptInformationService.recipients(memId)));
	}

	@PostMapping
	@Operation(summary = "新增常用收貨資訊")
	public ResponseEntity<ApiReturnObject> create(@Valid @RequestBody RecipientForm form, HttpServletRequest request) {
		Integer memId = currentMember.requireId(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiReturnObject.created("已新增", receiptInformationService.create(memId, form)));
	}

	@PutMapping("/{id}")
	@Operation(summary = "修改常用收貨資訊", description = "不是自己的資料時回傳 404")
	public ResponseEntity<ApiReturnObject> update(@PathVariable Integer id, @Valid @RequestBody RecipientForm form, HttpServletRequest request) {
		Integer memId = currentMember.requireId(request);
		return ResponseEntity.ok(ApiReturnObject.success("已更新", receiptInformationService.update(memId, id, form)));
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "刪除常用收貨資訊", description = "不是自己的資料時回傳 404")
	public ResponseEntity<ApiReturnObject> delete(@PathVariable Integer id, HttpServletRequest request) {
		Integer memId = currentMember.requireId(request);
		receiptInformationService.delete(memId, id);
		return ResponseEntity.ok(ApiReturnObject.success("已刪除", null));
	}

}
