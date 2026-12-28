package com.holidaydessert.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Message;
import com.holidaydessert.service.ChatRoomService;
import com.holidaydessert.service.CurrentMember;
import com.holidaydessert.service.MessageService;
import com.holidaydessert.service.ShopService;
import com.holidaydessert.utils.ApiExceptionAdvice;

@ExtendWith(MockitoExtension.class)
@DisplayName("ChatRoomController：聊天室 API")
class ChatRoomControllerTest {

	private static final Employee EMPLOYEE = Employee.builder().empId("3").build();

	@Mock
	private MessageService messageService;
	@Mock
	private ChatRoomService chatRoomService;
	@Mock
	private ShopService shopService;

	private ChatRoomController chatRoomController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		chatRoomController = new ChatRoomController(messageService, chatRoomService, shopService, new CurrentMember(shopService));
		mockMvc = MockMvcBuilders.standaloneSetup(chatRoomController).setControllerAdvice(new ApiExceptionAdvice()).build();
	}

	@ParameterizedTest(name = "POST {0}")
	@ValueSource(strings = { "/claimChatRoom", "/getChatRoom", "/getMessageByEmp", "/getMessageByMem" })
	@DisplayName("未登入時回 401")
	void anonymous_returnsUnauthorized(String path) throws Exception {
		mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
		verifyNoInteractions(chatRoomService, messageService);
	}

	@Test
	@DisplayName("會員只能取得自己的聊天室與對話")
	void member_getsOwnRoom() throws Exception {
		when(shopService.member(1)).thenReturn(Map.of("memId", 1));
		when(chatRoomService.getChatRoom(1)).thenReturn(ApiReturnObject.success("room", null));
		when(messageService.getMessageByMem(argThat(message -> message.getMemId() == 1))).thenReturn(ApiReturnObject.success("messages", null));

		mockMvc.perform(post("/getChatRoom").sessionAttr(FrontSession.MEMBER_ID, 1)).andExpect(jsonPath("$.message").value("room"));
		mockMvc.perform(post("/getMessageByMem").sessionAttr(FrontSession.MEMBER_ID, 1)).andExpect(jsonPath("$.message").value("messages"));
	}

	@Test
	@DisplayName("員工認領聊天室與查看對話")
	void employee_claimsAndReads() throws Exception {
		when(chatRoomService.claimChatRoom("9", "3")).thenReturn(ApiReturnObject.success("claimed", 1));
		when(messageService.getMessageByEmp(any())).thenReturn(ApiReturnObject.success("messages", null));

		mockMvc.perform(post("/claimChatRoom").sessionAttr("employeeSession", EMPLOYEE).contentType(MediaType.APPLICATION_JSON).content("{\"roomId\":\"9\"}"))
				.andExpect(jsonPath("$.message").value("claimed"));
		mockMvc.perform(post("/getMessageByEmp").sessionAttr("employeeSession", EMPLOYEE).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(jsonPath("$.message").value("messages"));
	}

	@Test
	@DisplayName("WebSocket：身分取自連線時的登入狀態，時間由伺服器決定")
	void send_usesSessionIdentity() {
		when(shopService.member(1)).thenReturn(Map.of("memId", 1));
		Message message = Message.builder().msgContent("您好").msgTime("1999-01-01 00:00:00").build();

		chatRoomController.send("room", message, headers(1));

		assertThat(message.getMsgTime()).doesNotStartWith("1999");
		verify(chatRoomService).send(eq("room"), eq(message), eq(1), isNull());
	}

	@Test
	@DisplayName("WebSocket：連線後被停權的會員視為未登入")
	void send_suspendedMember_isAnonymous() {
		when(shopService.member(1)).thenReturn(null);

		chatRoomController.send("room", new Message(), headers(1));

		verify(chatRoomService).send(eq("room"), any(), isNull(), isNull());
	}

	@Test
	@DisplayName("WebSocket：錯誤訊息不包含內部細節")
	void handleChatException_returnsGenericMessage() {
		assertThat(chatRoomController.handleChatException(new IllegalStateException("db down")).get("message")).doesNotContain("db");
	}

	private static SimpMessageHeaderAccessor headers(Integer memberId) {
		SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create();
		headers.setSessionAttributes(new HashMap<>(Map.of(FrontSession.MEMBER_ID, memberId)));
		return headers;
	}

}
