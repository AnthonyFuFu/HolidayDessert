package com.holidaydessert.utils;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分頁工具類，統一處理分頁參數轉換與結果封裝
 */
public final class PageableUtil {

	private static final int DEFAULT_PAGE_SIZE = 10;
	private static final String DEFAULT_ORDER = "DESC";

	private PageableUtil() {
	}

	/**
	 * 從 Map 參數建立 Pageable（含排序）
	 *
	 * @param params       請求參數 Map（需含 rows / pageIndex / sort / order）
	 * @param fieldMapping 前端欄位與 Entity 欄位的對應（對應 SortFieldsConstant 的 Map）
	 * @param defaultField 預設排序欄位
	 * @param defaultDir   預設排序方向
	 * @return Pageable
	 */
	public static Pageable buildPageable(Map<String, ?> params, Map<String, String> fieldMapping, String defaultField, Sort.Direction defaultDir) {
		
		int pageSize = parseIntParam(params, "rows", DEFAULT_PAGE_SIZE);
		int offset = parseIntParam(params, "pageIndex", 0);
		int pageNumber = pageSize > 0 ? offset / pageSize : 0;
		String sortParam = getStringParam(params, "sort", "");
		String orderParam = getStringParam(params, "order", DEFAULT_ORDER);

		Sort sort = SortUtil.buildSort(sortParam, orderParam, fieldMapping, defaultField, defaultDir);

		return PageRequest.of(pageNumber, pageSize, sort);
	}

	/**
	 * 從 Map 參數建立 Pageable（不帶排序）
	 *
	 * @param params 請求參數 Map（需含 rows / pageIndex）
	 * @return Pageable
	 */
	public static Pageable buildPageable(Map<String, ?> params) {
		int pageSize = parseIntParam(params, "rows", DEFAULT_PAGE_SIZE);
		int offset = parseIntParam(params, "pageIndex", 0);
		int pageNumber = pageSize > 0 ? offset / pageSize : 0;

		return PageRequest.of(pageNumber, pageSize);
	}

	/**
	 * 將 Page 結果封裝成統一回傳格式
	 *
	 * @param page    Spring Data 的 Page 物件（用於取得 totalElements）
	 * @param dtoList 已轉換完成的 DTO List
	 * @return Map 含 list 與 totalRecords
	 */
	public static <T> Map<String, Object> buildResult(Page<?> page, List<T> dtoList) {
		Map<String, Object> resultMap = new HashMap<>();
		resultMap.put("list", dtoList);
		resultMap.put("totalRecords", page.getTotalElements());
		return resultMap;
	}

	/**
	 * 從 DataTables 參數建立 Pageable（不帶排序）
	 *
	 * @param params DataTables 請求參數 Map（start / length）
	 * @return Pageable；length <= 0（DataTables 的「全部」）時回傳 unpaged
	 */
	public static Pageable buildDataTablePageable(Map<String, ?> params) {
		int length = parseIntParam(params, "length", DEFAULT_PAGE_SIZE);
		int start = parseIntParam(params, "start", 0);
		if (length <= 0) {
			return Pageable.unpaged();
		}
		return PageRequest.of(start / length, length);
	}

	/**
	 * 從 DataTables 參數建立 Pageable（含排序）
	 *
	 * @param params       DataTables 請求參數 Map（start / length / order / columns）
	 * @param fieldMapping DataTables 欄位 data 名稱與 DB / Entity 欄位的對應（對應 SortFieldsConstant 的 Map）
	 * @param defaultField 預設排序欄位
	 * @param defaultDir   預設排序方向
	 * @return Pageable；length <= 0（DataTables 的「全部」）時回傳 unpaged（仍保留排序）
	 */
	public static Pageable buildDataTablePageable(Map<String, ?> params, Map<String, String> fieldMapping, String defaultField, Sort.Direction defaultDir) {
		int length = parseIntParam(params, "length", DEFAULT_PAGE_SIZE);
		int start = parseIntParam(params, "start", 0);
		Sort sort = SortUtil.buildDataTableSort(params, fieldMapping, defaultField, defaultDir);
		if (length <= 0) {
			return Pageable.unpaged(sort);
		}
		return PageRequest.of(start / length, length, sort);
	}

	/**
	 * 將 Page 結果封裝成 DataTables 回傳格式
	 *
	 * @param page    Spring Data 的 Page 物件（用於取得 totalElements）
	 * @param dtoList 已轉換完成的 DTO List
	 * @param draw    DataTables 傳入的 draw，原樣回傳
	 * @return Map 含 draw / recordsTotal / recordsFiltered / data
	 */
	public static <T> Map<String, Object> buildDataTable(Page<?> page, List<T> dtoList, String draw) {
		return buildDataTable(dtoList, page.getTotalElements(), draw);
	}

	/** 同上，給不是用 Page 查詢的 DAO 使用；total 為符合條件的總筆數 */
	public static <T> Map<String, Object> buildDataTable(List<T> dtoList, long total, String draw) {
		Map<String, Object> resultMap = new HashMap<>();
		resultMap.put("draw", parseInt(draw, 0));
		resultMap.put("recordsTotal", total);
		resultMap.put("recordsFiltered", total);
		resultMap.put("data", dtoList);
		return resultMap;
	}

	// 取得 DataTables 搜尋框輸入（search[value]，已去除前後空白）
	public static String getSearchValue(Map<String, ?> params) {
		return getStringParam(params, "search[value]", "").trim();
	}

	// 取得 DataTables 的 draw（需原樣回傳給前端）
	public static String getDraw(Map<String, ?> params) {
		return getStringParam(params, "draw", "0");
	}

	// 將原生查詢結果轉成可修改的 Map（Tuple 包裝的 Map 為唯讀，之後要 put 欄位時需先轉換）
	public static List<Map<String, Object>> toMutableList(Page<Map<String, Object>> page) {
		return page.getContent().stream()
				.map(row -> (Map<String, Object>) new LinkedHashMap<>(row))
				.toList();
	}

	// 從 params 取得字串參數，若不存在則回傳預設值
	public static String getStringParam(Map<String, ?> params, String key, String defaultValue) {
		return params.get(key) != null ? params.get(key).toString() : defaultValue;
	}
	
	private static int parseIntParam(Map<String, ?> params, String key, int defaultValue) {
		return params.get(key) != null ? parseInt(params.get(key).toString(), defaultValue) : defaultValue;
	}

	private static int parseInt(String value, int defaultValue) {
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException e) {
			return defaultValue;
		}
	}
}
