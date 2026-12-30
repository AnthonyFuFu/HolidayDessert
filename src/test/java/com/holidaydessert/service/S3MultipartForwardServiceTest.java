package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.json.JsonMapper;

class S3MultipartForwardServiceTest {

	private static final String TARGET = "http://localhost:8081/api/s3/multipart";
	private static final int CHUNK_SIZE = 20 * 1024 * 1024;

	private MockRestServiceServer target;
	private S3MultipartForwardService service;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		target = MockRestServiceServer.bindTo(builder).build();
		service = new S3MultipartForwardService(builder.build(), JsonMapper.builder().build());
	}

	private void expectInit() {
		target.expect(requestTo(startsWith(TARGET + "/init"))).andExpect(method(HttpMethod.POST))
				.andRespond(withSuccess("{\"code\":200,\"result\":{\"uploadId\":\"u1\"}}", MediaType.APPLICATION_JSON));
	}

	private void expectPart(int number, byte[] body) {
		target.expect(requestTo(TARGET + "/part?uploadId=u1&partNumber=" + number)).andExpect(method(HttpMethod.POST))
				.andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM)).andExpect(content().bytes(body))
				.andRespond(withSuccess("{\"code\":200}", MediaType.APPLICATION_JSON));
	}

	@Test
	void 超過一片的檔案依序切片後組裝() throws Exception {
		byte[] data = new byte[CHUNK_SIZE + 3];
		Arrays.fill(data, CHUNK_SIZE, data.length, (byte) 7);
		expectInit();
		expectPart(1, Arrays.copyOf(data, CHUNK_SIZE));
		expectPart(2, new byte[] { 7, 7, 7 });
		target.expect(requestTo(TARGET + "/complete?uploadId=u1"))
				.andRespond(withSuccess("{\"code\":200,\"result\":{\"key\":\"uploads/done.bin\"}}", MediaType.APPLICATION_JSON));

		assertThat(service.forwardFile(new MockMultipartFile("file", "a.bin", null, data))).isEqualTo("uploads/done.bin");
		target.verify();
	}

	@Test
	void 中文與空白檔名只編碼一次() throws Exception {
		target.expect(queryParam("key", containsString("/%E7%94%9C%E9%BB%9E%20100%25.png"))).andExpect(queryParam("contentType", "image/png"))
				.andRespond(withSuccess("{\"code\":200,\"result\":{\"uploadId\":\"u1\"}}", MediaType.APPLICATION_JSON));
		expectPart(1, new byte[] { 1 });
		target.expect(requestTo(TARGET + "/complete?uploadId=u1")).andRespond(withSuccess("{\"code\":200}", MediaType.APPLICATION_JSON));

		assertThat(service.forwardFile(new MockMultipartFile("file", "甜點 100%.png", "image/png", new byte[] { 1 }))).endsWith("/甜點 100%.png");
		target.verify();
	}

	@Test
	void 分片失敗時通知目標服務中止() {
		expectInit();
		target.expect(requestTo(startsWith(TARGET + "/part"))).andRespond(withServerError());
		target.expect(requestTo(TARGET + "/abort?uploadId=u1")).andExpect(method(HttpMethod.POST))
				.andRespond(withSuccess("{\"code\":200}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> service.forwardFile(new MockMultipartFile("file", "a.bin", null, new byte[] { 1 })))
				.isInstanceOf(IllegalStateException.class).hasMessageContaining("檔案分片轉送失敗");
		target.verify();
	}

	@Test
	void 目標服務回報失敗時不繼續上傳() {
		target.expect(requestTo(startsWith(TARGET + "/init"))).andRespond(withSuccess("{\"code\":500}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> service.forwardFile(new MockMultipartFile("file", "a.bin", null, new byte[] { 1 })))
				.hasMessageContaining("初始化分片上傳失敗");
		target.verify();
	}

	@Test
	void 空檔案直接拒絕() {
		assertThatThrownBy(() -> service.forwardFile(new MockMultipartFile("file", new byte[0]))).isInstanceOf(IllegalArgumentException.class);
	}
}
