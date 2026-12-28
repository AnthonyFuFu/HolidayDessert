package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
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

import com.holidaydessert.dao.ProductDao;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Product;
import com.holidaydessert.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService：商品")
class ProductServiceTest {

	private static final List<Map<String, Object>> ROWS = List.of(Map.of("PD_ID", 1));

	@Mock
	private ProductDao productDao;

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private ProductService productService;

	private final Product product = Product.builder().pdId("1").pdcId("2").build();

	@Test
	@DisplayName("首頁主要產品與新品：有資料時回傳清單")
	void frontLists_withData_returnRows() {
		when(productRepository.getMainProductList()).thenReturn(ROWS);
		when(productRepository.getNewArrivalList()).thenReturn(ROWS);

		assertThat(productService.getMainProductList()).extracting(ApiReturnObject::getCode, ApiReturnObject::getResult).containsExactly(200, ROWS);
		assertThat(productService.getNewArrivalList()).extracting(ApiReturnObject::getCode, ApiReturnObject::getResult).containsExactly(200, ROWS);
	}

	@Test
	@DisplayName("首頁主要產品與新品：沒有資料時 result 為 null")
	void frontLists_empty_returnNullResult() {
		when(productRepository.getMainProductList()).thenReturn(List.of());
		when(productRepository.getNewArrivalList()).thenReturn(List.of());

		assertThat(productService.getMainProductList().getResult()).isNull();
		assertThat(productService.getNewArrivalList().getResult()).isNull();
	}

	@Test
	@DisplayName("同分類商品：沒有資料時為 null")
	void typeLists_returnRowsOrNull() {
		when(productRepository.frontTypeList("2")).thenReturn(ROWS);
		when(productRepository.frontRandTypeList("2")).thenReturn(List.of());

		assertThat(productService.frontTypeList(product)).isEqualTo(ROWS);
		assertThat(productService.frontRandTypeList(product)).isNull();
	}

	@Test
	@DisplayName("查無商品時回傳空的 Product，不是 null")
	void getData_notFound_returnsEmptyProduct() {
		when(productRepository.findDataById("1")).thenReturn(Optional.empty());

		assertThat(productService.getData(product)).isNotNull().extracting(Product::getPdId).isNull();
	}

	@Test
	@DisplayName("後台查詢")
	void backQueries_returnRows() {
		when(productDao.list(argThat(condition -> "可麗露".equals(condition.getSearchText()) && "10".equals(condition.getLength())))).thenReturn(ROWS);
		when(productDao.getCount(any())).thenReturn(1);
		when(productDao.getList()).thenReturn(ROWS);
		when(productDao.getPicList()).thenReturn(ROWS);
		when(productRepository.issuePromotionList(eq("可麗露"), any())).thenReturn(new PageImpl<>(ROWS));

		assertThat(productService.list(Map.of("search[value]", "可麗露", "draw", "2"))).containsEntry("data", ROWS).containsEntry("recordsTotal", 1L).containsEntry("draw", 2);
		assertThat(productService.getList()).isEqualTo(ROWS);
		assertThat(productService.getPicList()).isEqualTo(ROWS);
		assertThat(productService.issuePromotionList(Map.of("search[value]", "可麗露"))).containsEntry("recordsTotal", 1L);
	}

	@Test
	@DisplayName("後台新增、修改、刪除")
	void backWrites_delegateToDao() {
		productService.add(product);
		productService.update(product);
		productService.delete(product);

		verify(productDao).add(product);
		verify(productDao).update(product);
		verify(productDao).delete(product);
	}

}
