package com.holidaydessert.controller;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Message;
import com.holidaydessert.service.ChatRoomService;
import com.holidaydessert.service.MessageService;
import com.holidaydessert.service.ShopService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@Hidden
public class ChatRoomController {
	
	@Autowired
	private MessageService messageService;
	
	@Autowired
	private ChatRoomService chatRoomService;
	
	@Autowired
	private ShopService shopService;
	
	public record RoomQuery(String roomId, Integer memId, String empId) {
	}

    @PostMapping(value = "/claimChatRoom")
	@Operation(summary = "認領聊天室", description = "誰先點誰負責，將 NULL EMP_ID 更新為當前員工")
	public ResponseEntity<?> claimChatRoom(
			@RequestBody RoomQuery query, @SessionAttribute(required = false) Employee employeeSession) {

		if (employeeSession == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiReturnObject.unauthorized("請先登入後台"));
		}
		ApiReturnObject apiReturnObject = chatRoomService.claimChatRoom(query.roomId(), employeeSession.getEmpId());
		return new ResponseEntity<>(apiReturnObject, HttpStatus.OK);
	}

    @PostMapping(value = "/getChatRoom")
	@Operation(summary = "獲取聊天室", description = "獲取聊天室，有則聊天，沒有則建立")
	public ResponseEntity<?> getChatRoom(HttpServletRequest request) {
    	
    	Integer memId = FrontSession.memberId(request);
    	if (memId == null) {
    		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiReturnObject.unauthorized("請先登入"));
    	}
		ApiReturnObject apiReturnObject = chatRoomService.getChatRoom(memId);
		return new ResponseEntity<ApiReturnObject>(apiReturnObject,HttpStatus.OK);
	}
    
    @PostMapping(value = "/getMessageByEmp")
	@Operation(summary = "取得客服對會員對話紀錄", description = "取得客服對會員對話紀錄，發送方向(0:客服對會員 1:會員對客服)")
	public ResponseEntity<?> getMessageByEmp(
			@RequestBody RoomQuery query, @SessionAttribute(required = false) Employee employeeSession) {
    	
		if (employeeSession == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiReturnObject.unauthorized("請先登入後台"));
		}
		ApiReturnObject apiReturnObject = messageService.getMessageByEmp(Message.builder().roomId(query.roomId()).memId(query.memId()).empId(query.empId()).build());
		return new ResponseEntity<ApiReturnObject>(apiReturnObject,HttpStatus.OK);
	}

    @PostMapping(value = "/getMessageByMem")
	@Operation(summary = "取得會員對客服對話紀錄", description = "取得會員對客服對話紀錄，發送方向(0:客服對會員 1:會員對客服)")
	public ResponseEntity<?> getMessageByMem(HttpServletRequest request) {
    	
    	Integer memId = FrontSession.memberId(request);
    	if (memId == null) {
    		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiReturnObject.unauthorized("請先登入"));
    	}
    	Message message = new Message();
    	message.setMemId(memId);
		ApiReturnObject apiReturnObject = messageService.getMessageByMem(message);
		return new ResponseEntity<ApiReturnObject>(apiReturnObject,HttpStatus.OK);
	}
    
    @MessageMapping("/chat/{roomUrl}")  // 前端 send 的路徑
    @SendTo("/topic/chat/{roomUrl}")    // 前端 subscribe 的路徑
    public Message send(@DestinationVariable String roomUrl, Message message, SimpMessageHeaderAccessor headers) {
		String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
		message.setMsgTime(time);
		Map<String, Object> login = headers.getSessionAttributes(); // 連線時的登入狀態
		Integer memberId = (Integer) login.get(FrontSession.MEMBER_ID);
		if (memberId != null && shopService.member(memberId) == null) {
			memberId = null; // 已被停權
		}
		return chatRoomService.send(roomUrl, message, memberId, (Employee) login.get("employeeSession"));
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
