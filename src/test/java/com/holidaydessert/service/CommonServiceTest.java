package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Base64;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

@DisplayName("CommonService：驗證碼與圖片上傳")
class CommonServiceTest {

	private static final String EMAIL = "demo@example.com";

	@TempDir
	private Path folder;

	private final CommonService commonService = new CommonService();

	@Test
	@DisplayName("驗證碼可以解回信箱，而且每次都不同")
	void token_roundTrip() throws Exception {
		String token = commonService.generateEncryptedToken(EMAIL);

		assertThat(commonService.decryptToken(token)).isEqualTo(EMAIL);
		assertThat(commonService.generateEncryptedToken(EMAIL)).isNotEqualTo(token);
		assertThat(token).as("可以直接放進網址").matches("[A-Za-z0-9_-]+");
	}

	@Test
	@DisplayName("竄改任何一個位元組都會被拒絕")
	void token_tampered_isRejected() throws Exception {
		byte[] token = Base64.getUrlDecoder().decode(commonService.generateEncryptedToken(EMAIL));
		token[14] ^= 1;

		assertThatThrownBy(() -> commonService.decryptToken(Base64.getUrlEncoder().encodeToString(token))).isInstanceOf(GeneralSecurityException.class);
		assertThatThrownBy(() -> commonService.decryptToken("AAAA")).isInstanceOf(GeneralSecurityException.class);
	}

	@Test
	@DisplayName("超過 24 小時的驗證碼失效")
	void token_expired_isRejected() throws Exception {
		Instant yesterday = Instant.now().minusSeconds(25 * 60 * 60);
		String token;
		try (var clock = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS)) {
			clock.when(Instant::now).thenReturn(yesterday);
			token = commonService.generateEncryptedToken(EMAIL);
		}

		assertThatThrownBy(() -> commonService.decryptToken(token)).hasMessageContaining("過期");
	}

	@ParameterizedTest
	@CsvSource({ "cake.JPG, .jpg", "cake.jpeg, .jpeg", "../../evil.png, .png" })
	@DisplayName("圖片改用日期檔名存進指定資料夾")
	void upload_image_isRenamed(String original, String suffix) throws Exception {
		String saved = commonService.saveByDateNameUploadedFiles(new MockMultipartFile("imageFile", original, null, new byte[] { 1 }), folder + "/new/");

		assertThat(saved).matches("\\d{14}\\.\\w+").endsWith(suffix);
		assertThat(folder.resolve("new").resolve(saved)).exists();
	}

	@ParameterizedTest
	@ValueSource(strings = { "shell.jsp", "page.html", "logo.svg", "noextension", "cake.png.html" })
	@DisplayName("不是圖片的檔案一律拒絕")
	void upload_notImage_isRejected(String original) {
		var file = new MockMultipartFile("imageFile", original, null, new byte[] { 1 });

		assertThatThrownBy(() -> commonService.saveByDateNameUploadedFiles(file, folder + "/")).isInstanceOf(IllegalArgumentException.class);
		assertThat(folder).isEmptyDirectory();
	}

	@Test
	@DisplayName("只能刪除圖片資料夾內的檔案")
	void delete_onlyInsideFolder() throws Exception {
		Path outside = Files.createFile(folder.resolve("secret.txt"));
		Path images = Files.createDirectory(folder.resolve("images"));
		Path image = Files.createFile(images.resolve("a.jpg"));

		assertThatThrownBy(() -> commonService.deleteUploadedFiles("../secret.txt", images + "/")).isInstanceOf(IllegalArgumentException.class);
		commonService.deleteUploadedFiles("a.jpg", images + "/");
		commonService.deleteUploadedFiles(null, images + "/");

		assertThat(outside).exists();
		assertThat(image).doesNotExist();
	}

}
