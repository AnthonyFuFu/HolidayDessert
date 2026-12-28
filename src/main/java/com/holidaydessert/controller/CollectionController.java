package com.holidaydessert.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.ProductCollectionService;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/collection")
@Tag(name = "商品分類")
@RequiredArgsConstructor
public class CollectionController {

	private final ProductCollectionService productCollectionService;
	
	@PostMapping("/getAllPdcList")
	@Operation(summary = "全部商品分類", description = "列出全部商品分類")
	public ResponseEntity<?> getAllPdcList() {
		
		ApiReturnObject apiReturnObject = productCollectionService.getAllPdcList();
		return ResponseEntity.ok(apiReturnObject);
		
	}
	
	@GetMapping("/{pdcName}")
	@Operation(summary = "商品分類", description = "在商品分類路徑下查詢商品")
	public ResponseEntity<?> getPdByPdcName(@PathVariable String pdcName) {
		
		ApiReturnObject apiReturnObject = productCollectionService.getPdByPdcName(pdcName);
		return ResponseEntity.ok(apiReturnObject);
		
	}
	
}
