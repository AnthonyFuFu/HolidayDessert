package com.holidaydessert.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.service.CommentService;
import com.holidaydessert.service.ProductService;
import com.holidaydessert.utils.JWTUtil;

@ExtendWith(MockitoExtension.class)
@DisplayName("IndexController：首頁 API")
class IndexControllerTest {

	@Mock
	private ProductService productService;
	@Mock
	private CommentService commentService;

	@InjectMocks
	private IndexController indexController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(indexController).build();
	}

	@Test
	@DisplayName("根目錄顯示首頁")
	void home_forwardsToIndex() throws Exception {
		mockMvc.perform(get("/")).andExpect(forwardedUrl("/index.html"));
		mockMvc.perform(post("/index")).andExpect(redirectedUrl("/index.html"));
	}

	@Test
	@DisplayName("主要產品、熱門推薦、新品與留言")
	void lists_returnData() throws Exception {
		when(productService.getMainProductList()).thenReturn(ApiReturnObject.success("main", null));
		when(productService.getNewArrivalList()).thenReturn(ApiReturnObject.success("new", null));
		when(commentService.getCommentList()).thenReturn(ApiReturnObject.success("comment", null));

		mockMvc.perform(post("/getMainProductList")).andExpect(jsonPath("$.message").value("main"));
		mockMvc.perform(post("/getPopularList")).andExpect(status().isOk());
		mockMvc.perform(post("/getNewArrivalList")).andExpect(jsonPath("$.message").value("new"));
		mockMvc.perform(post("/getCommentList")).andExpect(jsonPath("$.message").value("comment"));
	}

	@ParameterizedTest(name = "POST {0}")
	@ValueSource(strings = { "/getNewList", "/api/getApiNewList" })
	@DisplayName("需要 Token 的 API：有效時回傳資料，無效時 403")
	void tokenApis_checkToken(String path) throws Exception {
		mockMvc.perform(post(path).header("Authorization", "Bearer invalid")).andExpect(status().isForbidden());
		verifyNoInteractions(productService);

		when(productService.getNewArrivalList()).thenReturn(ApiReturnObject.success("new", null));
		String token = JWTUtil.createJWT("subject", "issuer", 60_000);
		mockMvc.perform(post(path).header("Authorization", "Bearer " + token)).andExpect(status().isOk()).andExpect(jsonPath("$.message").value("new"));
	}

}
