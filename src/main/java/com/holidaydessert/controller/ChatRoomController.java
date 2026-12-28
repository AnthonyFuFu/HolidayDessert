package com.holidaydessert.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.holidaydessert.constant.FrontSession;
import com.holidaydessert.dto.RoomQuery;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Message;
import com.holidaydessert.service.ChatRoomService;
import com.holidaydessert.service.CurrentMember;
import com.holidaydessert.service.MessageService;
import com.holidaydessert.service.ShopException;
import com.holidaydessert.service.ShopService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@Hidden
@RequiredArgsConstructor
public class ChatRoomController {
	
	private static final DateTimeFormatter MESSAGE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private final MessageService messageService;
	
	private final ChatRoomService chatRoomService;
	
	private final ShopService shopService;
	
	private final CurrentMember currentMember;

	@PostMapping("/claimChatRoom")
	@Operation(summary = "認領聊天室", description = "誰先點誰負責，將 NULL EMP_ID 更新為當前員工")
	public ApiReturnObject claimChatRoom(@RequestBody RoomQuery query, @SessionAttribute(required = false) Employee employeeSession) {
		requireLogin(employeeSession);
		return chatRoomService.claimChatRoom(query.roomId(), employeeSession.getEmpId());
	}

	@PostMapping("/getChatRoom")
	@Operation(summary = "獲取聊天室", description = "獲取聊天室，有則聊天，沒有則建立")
	public ApiReturnObject getChatRoom(HttpServletRequest request) {
		return chatRoomService.getChatRoom(currentMember.requireId(request));
	}

	@PostMapping("/getMessageByEmp")
	@Operation(summary = "取得客服對會員對話紀錄", description = "取得客服對會員對話紀錄，發送方向(0:客服對會員 1:會員對客服)")
	public ApiReturnObject getMessageByEmp(@RequestBody RoomQuery query, @SessionAttribute(required = false) Employee employeeSession) {
		requireLogin(employeeSession);
		return messageService.getMessageByEmp(Message.builder().roomId(query.roomId()).memId(query.memId()).empId(query.empId()).build());
	}

	@PostMapping("/getMessageByMem")
	@Operation(summary = "取得會員對客服對話紀錄", description = "取得會員對客服對話紀錄，發送方向(0:客服對會員 1:會員對客服)")
	public ApiReturnObject getMessageByMem(HttpServletRequest request) {
		return messageService.getMessageByMem(Message.builder().memId(currentMember.requireId(request)).build());
	}

	@MessageMapping("/chat/{roomUrl}")  // 前端 send 的路徑
	@SendTo("/topic/chat/{roomUrl}")    // 前端 subscribe 的路徑
	public Message send(@DestinationVariable String roomUrl, Message message, SimpMessageHeaderAccessor headers) {
		message.setMsgTime(LocalDateTime.now().format(MESSAGE_TIME));
		Map<String, Object> login = headers.getSessionAttributes(); // 連線時的登入狀態
		Integer memberId = (Integer) login.get(FrontSession.MEMBER_ID);
		boolean suspended = memberId != null && shopService.member(memberId) == null;
		return chatRoomService.send(roomUrl, message, suspended ? null : memberId, (Employee) login.get("employeeSession"));
	}

	private static void requireLogin(Employee employee) {
		if (employee == null) {
			throw new ShopException(ApiReturnObject.UNAUTHORIZED, "請先登入後台");
		}
	}

    // 處理 @MessageMapping 方法拋出的例外（例如存訊息失敗），只回傳給發送者本人，避免無聲失敗
    // 前端訂閱 /user/queue/errors 即可收到；未登入的連線 Spring 會用 WebSocket sessionId 對應
    @MessageExceptionHandler
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public Map<String, String> handleChatException(Exception e) {
        log.error("聊天室訊息處理失敗", e);
        return Map.of("message", "訊息傳送失敗，請稍後再試");
    }
	
}
