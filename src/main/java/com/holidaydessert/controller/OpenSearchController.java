package com.holidaydessert.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.dto.SearchConditionDto;
import com.holidaydessert.service.OpenSearchService;

import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("api/openSearch")
@Tag(name = "api/openSearch")
@Timed(value = "greeting.time", description = "Time taken to return greeting")
@RequiredArgsConstructor
public class OpenSearchController {

    private final OpenSearchService openSearchService;

    @Operation(summary = "advance search")
    @PostMapping("/openSearch")
    public ResponseEntity<?> memberSearch(@RequestBody List<SearchConditionDto> list) throws Exception {

		ApiReturnObject apiReturnObject = openSearchService.OpenSearch(list);
		return ResponseEntity.ok(apiReturnObject);

    }
}
