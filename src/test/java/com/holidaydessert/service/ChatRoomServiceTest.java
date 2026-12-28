package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.holidaydessert.dao.ChatRoomDao;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.ChatRoom;
import com.holidaydessert.model.Employee;
import com.holidaydessert.model.Message;
import com.holidaydessert.repository.ChatRoomRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("ChatRoomService：客服聊天室")
class ChatRoomServiceTest {

	private static final String ROOM_URL = "room-url";

	@Mock
	private ChatRoomDao chatRoomDao;

	@Mock
	private ChatRoomRepository chatRoomRepository;

	@Mock
	private MessageService messageService;

	@InjectMocks
	private ChatRoomService chatRoomService;

	private static ChatRoom room(Integer empId) {
		return ChatRoom.builder().roomId(9L).memId(1).empId(empId).roomUrl(ROOM_URL).build();
	}

	private static Message message(String direction, String content) {
		return Message.builder().msgId("999").msgDirection(direction).msgContent(content).msgTime("2026-12-28 10:00:00").build();
	}

	@Nested
	@DisplayName("傳送訊息")
	class Send {

		@Test
		@DisplayName("會員在自己的聊天室發言，客服未讀數增加")
		void send_fromMember_savesAndAddsUnread() {
			when(chatRoomRepository.findByRoomUrl(ROOM_URL)).thenReturn(Optional.of(room(5)));

			Message sent = chatRoomService.send(ROOM_URL, message("1", "請問還有可麗露嗎"), 1, null);

			assertThat(sent.getMsgId()).as("不接受前端指定的 ID").isNull();
			assertThat(sent.getRoomId()).isEqualTo("9");
			assertThat(sent.getMemId()).isEqualTo(1);
			assertThat(sent.getEmpId()).isEqualTo("5");
			verify(messageService).saveMessage(sent);
			verify(chatRoomRepository).addUnread(9L, "2026-12-28 10:00:00");
		}

		@Test
		@DisplayName("客服回覆後聊天室改為已讀")
		void send_fromEmployee_savesAndMarksRead() {
			when(chatRoomRepository.findByRoomUrl(ROOM_URL)).thenReturn(Optional.of(room(null)));

			Message sent = chatRoomService.send(ROOM_URL, message("0", "有喔"), null, Employee.builder().empId("3").build());

			assertThat(sent.getEmpId()).isEqualTo("3");
			verify(chatRoomRepository).markRead(9L);
			verify(chatRoomRepository, never()).addUnread(any(), anyString());
		}

		@Test
		@DisplayName("會員不能在別人的聊天室發言")
		void send_otherMembersRoom_throws() {
			when(chatRoomRepository.findByRoomUrl(ROOM_URL)).thenReturn(Optional.of(room(null)));

			assertThatThrownBy(() -> chatRoomService.send(ROOM_URL, message("1", "hi"), 2, null))
					.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("權限");
			verifyNoInteractions(messageService);
		}

		@Test
		@DisplayName("沒有登入後台不能以客服身分發言")
		void send_asEmployeeWithoutLogin_throws() {
			when(chatRoomRepository.findByRoomUrl(ROOM_URL)).thenReturn(Optional.of(room(null)));

			assertThatThrownBy(() -> chatRoomService.send(ROOM_URL, message("0", "hi"), 1, null))
					.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("權限");
			verifyNoInteractions(messageService);
		}

		@ParameterizedTest(name = "內容「{0}」")
		@NullSource
		@ValueSource(strings = { "", "  " })
		@DisplayName("空白訊息不儲存")
		void send_blankContent_throws(String content) {
			when(chatRoomRepository.findByRoomUrl(ROOM_URL)).thenReturn(Optional.of(room(null)));

			assertThatThrownBy(() -> chatRoomService.send(ROOM_URL, message("1", content), 1, null)).hasMessageContaining("空的");
			verifyNoInteractions(messageService);
		}

		@Test
		@DisplayName("聊天室不存在時拒絕")
		void send_unknownRoom_throws() {
			when(chatRoomRepository.findByRoomUrl(ROOM_URL)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> chatRoomService.send(ROOM_URL, message("1", "hi"), 1, null)).hasMessageContaining("不存在");
		}
	}

	@Nested
	@DisplayName("取得或建立聊天室")
	class GetOrCreate {

		@Test
		@DisplayName("沒有會員 ID 時回傳 400")
		void getChatRoom_withoutMember_returnsBadRequest() {
			assertThat(chatRoomService.getChatRoom(null).getCode()).isEqualTo(ApiReturnObject.BAD_REQUEST);
		}

		@Test
		@DisplayName("已有聊天室時不重複建立")
		void getChatRoom_existing_returnsIt() {
			when(chatRoomRepository.findByMemId(1)).thenReturn(Optional.of(room(null)));

			assertThat(chatRoomService.getChatRoom(1).getMessage()).isEqualTo("取得聊天室");
			verify(chatRoomRepository, never()).saveAndFlush(any());
		}

		@Test
		@DisplayName("第一次使用時建立聊天室")
		void getChatRoom_firstTime_createsRoom() {
			when(chatRoomRepository.findByMemId(1)).thenReturn(Optional.empty());
			when(chatRoomRepository.saveAndFlush(any())).thenReturn(room(null));

			assertThat(chatRoomService.getChatRoom(1).getMessage()).isEqualTo("建立新聊天室");
			verify(chatRoomRepository).getChatRoom(9L);
		}

		@Test
		@DisplayName("同時建立兩次時，取得另一次建好的聊天室")
		void getChatRoom_concurrentCreate_returnsOtherRoom() {
			when(chatRoomRepository.findByMemId(1)).thenReturn(Optional.empty(), Optional.of(room(null)));
			when(chatRoomRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

			assertThat(chatRoomService.getChatRoom(1).getCode()).isEqualTo(ApiReturnObject.OK);
			verify(chatRoomRepository).getChatRoom(9L);
		}
	}

	@ParameterizedTest(name = "更新 {0} 筆 → {1}")
	@CsvSource({ "1, 已認領聊天室", "0, 聊天室已有負責人" })
	@DisplayName("認領聊天室")
	void claimChatRoom_returnsResult(int claimed, String message) {
		when(chatRoomRepository.claimChatRoom("3", "9")).thenReturn(claimed);

		assertThat(chatRoomService.claimChatRoom("9", "3").getMessage()).isEqualTo(message);
	}

	@Test
	@DisplayName("後台清單、已讀與客服人員")
	void otherQueries_delegate() {
		when(chatRoomDao.getAllChatRoom()).thenReturn(List.of(Map.of("ROOM_ID", 9)));
		when(chatRoomRepository.getServiceStaff(1)).thenReturn(List.of(Map.of("EMP_ID", 3)));
		when(chatRoomRepository.getServiceStaff(2)).thenReturn(null);

		assertThat(chatRoomService.getAllChatRoom()).hasSize(1);
		assertThat(chatRoomService.getServiceStaff(1).getResult()).isNotNull();
		assertThat(chatRoomService.getServiceStaff(2).getResult()).isNull();
		chatRoomService.markRead(9);
		verify(chatRoomRepository).markRead(9L);
	}

}
