package com.holidaydessert.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** 登入、註冊、聯絡我們的結果，前端以大寫的 STATUS、MSG 讀取 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StatusMessage(@JsonProperty("STATUS") String status, @JsonProperty("MSG") String message) {
}
