package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.holidaydessert.dao.MessageDao;
import com.holidaydessert.model.Message;
import com.holidaydessert.repository.MessageRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("MessageService：聊天紀錄")
class MessageServiceTest {

	@Mock
	private MessageDao messageDao;

	@Mock
	private MessageRepository messageRepository;

	@InjectMocks
	private MessageService messageService;

	private final Message message = Message.builder().msgId("5").memId(1).msgContent("您好").msgTime("2026-12-28 10:00:00").build();

	@Test
	@DisplayName("客服與會員各自取得對話紀錄")
	void getMessage_returnsRows() {
		List<Map<String, Object>> rows = List.of(Map.of("MSG_ID", 5));
		when(messageDao.getMessageByEmp(message)).thenReturn(rows);
		when(messageRepository.getMessageByMem(1)).thenReturn(rows);

		assertThat(messageService.getMessageByEmp(message).getResult()).isEqualTo(rows);
		assertThat(messageService.getMessageByMem(message).getResult()).isEqualTo(rows);
	}

	@Test
	@DisplayName("儲存、修改與刪除")
	void writes_delegateToRepository() {
		messageService.saveMessage(message);
		messageService.edit(message);
		messageService.delete(message);

		verify(messageRepository).save(message);
		verify(messageRepository).edit("5", "您好", "2026-12-28 10:00:00");
		verify(messageRepository).deleteByMsgId("5");
	}

}
