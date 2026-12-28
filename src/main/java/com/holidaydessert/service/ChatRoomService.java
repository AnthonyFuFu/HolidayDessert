package com.holidaydessert.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.holidaydessert.dao.ChatRoomDao;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.ChatRoom;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Message;
import com.holidaydessert.repository.ChatRoomRepository;

@Service
public class ChatRoomService {

	@Autowired
	private ChatRoomDao chatRoomDao;
	
    @Autowired
    private ChatRoomRepository chatRoomRepository;

	@Autowired
	private MessageService messageService;

	// =============================================
	// back
	// =============================================
	public List<Map<String, Object>> getAllChatRoom() {
		return chatRoomDao.getAllChatRoom();
	}

	@Transactional
	public ApiReturnObject claimChatRoom(String roomId, String empId) {
		int claimed = chatRoomRepository.claimChatRoom(empId, roomId);
		String msg = claimed > 0 ? "已認領聊天室" : "聊天室已有負責人";
		return ApiReturnObject.success(msg, claimed);
	}

	@Transactional
	public void markRead(Integer roomId) {
		chatRoomRepository.markRead(roomId.longValue());
	}

	/** 儲存訊息並更新客服的未讀數。會員只能在自己的聊天室發言，員工要在登入狀態 */
	@Transactional
	public Message send(String roomUrl, Message message, Integer memberId, Employee employee) {
		ChatRoom room = chatRoomRepository.findByRoomUrl(roomUrl).orElseThrow(() -> new IllegalArgumentException("聊天室不存在"));
		boolean fromMember = "1".equals(message.getMsgDirection());
		if (fromMember ? !room.getMemId().equals(memberId) : employee == null) {
			throw new IllegalArgumentException("沒有在這間聊天室發言的權限");
		}
		if (message.getMsgContent() == null || message.getMsgContent().isBlank()) {
			throw new IllegalArgumentException("訊息是空的");
		}
		message.setMsgId(null);
		message.setMsgDirection(fromMember ? "1" : "0");
		message.setRoomId(String.valueOf(room.getRoomId()));
		message.setMemId(room.getMemId());
		message.setEmpId(fromMember ? (room.getEmpId() == null ? null : String.valueOf(room.getEmpId())) : employee.getEmpId());
		messageService.saveMessage(message);
		if (fromMember) {
			chatRoomRepository.addUnread(room.getRoomId(), message.getMsgTime());
		} else {
			chatRoomRepository.markRead(room.getRoomId());
		}
		return message;
	}

	// =============================================
	// front
	// =============================================
	// get-or-create：有則取得，沒有則建立
	// 刻意不加 @Transactional：建立時若撞到 UNIQUE(MEM_ID)，需要在新的交易裡重新查詢
	public ApiReturnObject getChatRoom(Integer memId) {
		if (memId == null) {
			return ApiReturnObject.badRequest("缺少會員ID");
		}

		ChatRoom existing = chatRoomRepository.findByMemId(memId).orElse(null);
		if (existing != null) {
			return ApiReturnObject.success("取得聊天室", chatRoomRepository.getChatRoom(existing.getRoomId()));
		}

		Long roomId = createChatRoom(memId);
		return ApiReturnObject.success("建立新聊天室", chatRoomRepository.getChatRoom(roomId));
	}

	private Long createChatRoom(Integer memId) {
		// 用 UUID：只含 [0-9a-f-]，放進 STOMP 路徑 /app/chat/{roomUrl} 不會被 '/' 切斷
		String roomUrl = UUID.randomUUID().toString();
		try {
			return chatRoomRepository.saveAndFlush(ChatRoom.createNew(memId, roomUrl)).getRoomId();
		} catch (DataIntegrityViolationException e) {
			// 同一會員同時發出兩個建立請求（連點、多分頁），另一個請求已先建好：改為取得那一間
			return chatRoomRepository.findByMemId(memId)
					.map(ChatRoom::getRoomId)
					.orElseThrow(() -> e);
		}
	}
	
	public ApiReturnObject getServiceStaff(Integer memId) {
		List<Map<String, Object>> newArrivalList = chatRoomRepository.getServiceStaff(memId);
		
		if(newArrivalList == null) {
			return ApiReturnObject.success("建立新聊天室", null);
		}
		
		return ApiReturnObject.success("取得聊天室", newArrivalList);
	}
	
}
