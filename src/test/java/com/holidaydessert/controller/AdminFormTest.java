package com.holidaydessert.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.constant.AdminSession;
import com.holidaydessert.controller.admin.ProductManagement;
import com.holidaydessert.controller.admin.TicketManagement;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Product;
import com.holidaydessert.model.Ticket;
import com.holidaydessert.model.TicketType;
import com.holidaydessert.service.CommonService;
import com.holidaydessert.service.ProductCollectionService;
import com.holidaydessert.service.ProductPicService;
import com.holidaydessert.service.ProductService;
import com.holidaydessert.service.TicketOrderService;
import com.holidaydessert.service.TicketService;
import com.holidaydessert.service.TicketSimulateService;
import com.holidaydessert.service.TicketTypeService;
import com.holidaydessert.utils.ApiExceptionAdvice;

@ExtendWith(MockitoExtension.class)
@DisplayName("後台表單：只接受表單上的欄位")
class AdminFormTest {

	private static final Employee EMPLOYEE = Employee.builder().empId("3").empName("店長").build();

	@Mock
	private ProductService productService;
	@Mock
	private ProductCollectionService productCollectionService;
	@Mock
	private ProductPicService productPicService;
	@Mock
	private CommonService commonService;
	@Mock
	private TicketService ticketService;
	@Mock
	private TicketTypeService ticketTypeService;
	@Mock
	private TicketOrderService ticketOrderService;
	@Mock
	private TicketSimulateService ticketSimulateService;

	@InjectMocks
	private ProductManagement productManagement;
	@InjectMocks
	private TicketManagement ticketManagement;

	private MockMvc mockMvc(Object controller) {
		return MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new ApiExceptionAdvice()).build();
	}

	@Test
	@DisplayName("新增商品：建立人是登入的員工，不採用表單夾帶的值")
	void productAddSubmit_ignoresForgedCreator() throws Exception {
		mockMvc(productManagement).perform(post("/admin/product/productAddSubmit").sessionAttr(AdminSession.EMPLOYEE, EMPLOYEE)
				.param("pdName", "可麗露").param("pdPrice", "80").param("pdCreateBy", "別人"))
				.andExpect(model().attribute("MESSAGE", "資料新增成功"));

		ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
		verify(productService).add(saved.capture());
		assertThat(saved.getValue()).extracting(Product::getPdName, Product::getPdPrice, Product::getPdCreateBy, Product::getPdUpdateBy)
				.containsExactly("可麗露", "80", "店長", "店長");
	}

	@Test
	@DisplayName("沒有登入時不能新增商品")
	void productAddSubmit_withoutLogin_returns401() throws Exception {
		mockMvc(productManagement).perform(post("/admin/product/productAddSubmit").param("pdName", "可麗露")).andExpect(status().isUnauthorized());

		verifyNoInteractions(productService);
	}

	@Test
	@DisplayName("編輯頁以編號查詢資料")
	void updateProduct_loadsById() throws Exception {
		Product product = new Product();
		when(productService.getData("7")).thenReturn(product);

		mockMvc(productManagement).perform(get("/admin/product/updateProduct").param("pdId", "7")).andExpect(model().attribute("product", product));
	}

	@Test
	@DisplayName("新增活動：時間格式正確轉換，票數不採用表單夾帶的值")
	void ticketAddSubmit_convertsForm() throws Exception {
		mockMvc(ticketManagement).perform(post("/admin/ticket/ticketAddSubmit").param("ticketId", "").param("ticketName", "演唱會")
				.param("ticketStart", "2027-01-02 19:30:00").param("ticketQuantity", "99999")).andExpect(status().isOk());

		ArgumentCaptor<Ticket> saved = ArgumentCaptor.forClass(Ticket.class);
		verify(ticketService).add(saved.capture());
		assertThat(saved.getValue()).extracting(Ticket::getTicketId, Ticket::getTicketName, Ticket::getTicketStart, Ticket::getTicketQuantity)
				.containsExactly(null, "演唱會", LocalDateTime.of(2027, 1, 2, 19, 30), null);
	}

	@Test
	@DisplayName("儲存分區：剩餘票數不採用表單夾帶的值，儲存後清除快取")
	void zoneSave_convertsForm() throws Exception {
		Ticket ticket = new Ticket();
		when(ticketService.getData(1)).thenReturn(ticket);

		mockMvc(ticketManagement).perform(post("/admin/ticket/zoneSave").param("ticketId", "1").param("typeId", "5").param("typeName", "A區")
				.param("typePrice", "1200").param("typeRemaining", "99999")).andExpect(status().isOk());

		ArgumentCaptor<TicketType> saved = ArgumentCaptor.forClass(TicketType.class);
		verify(ticketTypeService).saveZone(saved.capture(), same(ticket));
		assertThat(saved.getValue()).extracting(TicketType::getTypeId, TicketType::getTypeName, TicketType::getTypePrice, TicketType::getTypeRemaining)
				.containsExactly(5, "A區", 1200, null);
		verify(ticketService).evictType(any());
	}

}
