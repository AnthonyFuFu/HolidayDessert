package com.holidaydessert.dto;

import java.util.List;

import lombok.Data;

@Data
public class SearchConditionDto {
	private String condition;
	private String conditionValue;
	private String operator;
	private List<String> conditionValues;
}
