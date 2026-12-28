package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.holidaydessert.repository.CommentRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentService：首頁留言")
class CommentServiceTest {

	@Mock
	private CommentRepository commentRepository;

	@InjectMocks
	private CommentService commentService;

	@Test
	@DisplayName("有留言時回傳清單，沒有時 result 為 null")
	void getCommentList_returnsRowsOrNull() {
		List<Map<String, Object>> rows = List.of(Map.of("CMT_ID", 1));
		when(commentRepository.getCommentList()).thenReturn(rows, (List<Map<String, Object>>) null);

		assertThat(commentService.getCommentList().getResult()).isEqualTo(rows);
		assertThat(commentService.getCommentList().getResult()).isNull();
	}

}
