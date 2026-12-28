package com.holidaydessert.service;

import static com.holidaydessert.constant.BuildPath.WEB_PATH;
import static com.holidaydessert.constant.CommonConstant.AUTH;
import static com.holidaydessert.constant.CommonConstant.FROMNAME;
import static com.holidaydessert.constant.CommonConstant.HOST;
import static com.holidaydessert.constant.CommonConstant.PORT;
import static com.holidaydessert.constant.CommonConstant.STARTTLE_ENABLE;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.holidaydessert.utils.JWTUtil;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeUtility;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class CommonService {

	/** 只接受圖片；網頁、程式等檔案存進公開目錄後會被瀏覽器執行 */
	private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

	private static final DateTimeFormatter FILE_NAME_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	/** 驗證信連結的有效時間 */
	private static final Duration TOKEN_LIFETIME = Duration.ofHours(24);
	private static final String MAIL_VERIFICATION = "mail-verification";
	private static final int GCM_IV_BYTES = 12;
	private static final int GCM_TAG_BITS = 128;
	private static final SecureRandom RANDOM = new SecureRandom();

	/** 寄件帳號與應用程式密碼，由環境變數 APP_MAIL_USERNAME、APP_MAIL_PASSWORD 提供 */
	@Value("${app.mail.username:}")
	private String mailUsername;

	@Value("${app.mail.password:}")
	private String mailPassword;

	// 將檔案儲存,檔名用日期後的方式存檔
	public String saveByDateNameUploadedFiles(MultipartFile files, String uploadedFolder) throws IOException {

		// 若上傳檔案為空則回傳原本檔名
		if (files == null || files.isEmpty()) {
			return files == null ? "" : files.getOriginalFilename();
		}
		String extension = extension(files.getOriginalFilename());
		if (!IMAGE_EXTENSIONS.contains(extension)) {
			throw new IllegalArgumentException("只能上傳圖片（jpg、png、gif、webp）");
		}
		Path folder = Paths.get(uploadedFolder);
		Files.createDirectories(folder);
		// 以"年月日時分秒.副檔名"來重新命名檔案，不使用上傳者提供的檔名
		String fileName = LocalDateTime.now().format(FILE_NAME_TIME) + "." + extension;
		Files.write(folder.resolve(fileName), files.getBytes());
		return fileName;

	}

	private static String extension(String fileName) {
		int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
		return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
	}
	
	/** 刪除舊圖片。檔名來自表單，只允許刪除該資料夾內的檔案 */
	public void deleteUploadedFiles(String fileName, String uploadedFolder) throws IOException {
		if (fileName == null || fileName.isBlank()) {
			return;
		}
		Path folder = Paths.get(uploadedFolder).toAbsolutePath().normalize();
		Path path = folder.resolve(fileName).normalize();
		if (!folder.equals(path.getParent())) {
			throw new IllegalArgumentException("檔名不正確");
		}
		try {
			Files.deleteIfExists(path);
		} catch (IOException e) {
			log.error("刪除舊圖片失敗 {}", path.getFileName(), e);
		}
	}
	
	public boolean checkImageWidth(MultipartFile filePath, int maxWidth) throws IOException {

		BufferedImage buff = ImageIO.read(filePath.getInputStream());

		return buff.getWidth() == maxWidth;

	}

	public boolean checkImageHeight(MultipartFile filePath, int maxHeight) throws IOException {

		BufferedImage buff = ImageIO.read(filePath.getInputStream());

		return buff.getHeight() == maxHeight;

	}

	/** 寄送信件，成功時回傳 true */
	public boolean sendGmail(String email, String title, String content) throws IOException {
		try {
			
			if (mailUsername.isBlank() || mailPassword.isBlank()) {
				return logMail(email, content);
			}
			Properties properties = new Properties();

			properties.put("mail.smtp.starttls.enable", STARTTLE_ENABLE);
			properties.put("mail.smtp.starttls.required", STARTTLE_ENABLE);
			properties.put("mail.smtp.host", HOST);// 設置郵件服務器
			properties.put("mail.smtp.auth", AUTH);// 打開認證
			properties.put("mail.smtp.port", PORT);

			Session mailSession = Session.getInstance(properties);

			InternetAddress from = new InternetAddress(mailUsername, MimeUtility.encodeText(FROMNAME, "UTF-8", "b"));
			// 產生整封 email 的主體 message
			MimeMessage msg = new MimeMessage(mailSession);
			msg.setHeader("Content-Type", "text/html; charset=UTF-8");
			msg.setSubject(title, "UTF-8");
			msg.setFrom(from);
			msg.setRecipients(Message.RecipientType.TO, email);
			msg.setContent(content, "text/html; charset=UTF-8");

			try (Transport transport = mailSession.getTransport("smtp")) {
				transport.connect(HOST, mailUsername, mailPassword);
				transport.sendMessage(msg, msg.getRecipients(Message.RecipientType.TO));
			}
			return true;

		} catch (Exception e) {
			log.error("寄信失敗", e);
			return false;
		}
		
	}

	/** 沒有設定寄件帳號時，本機開發把信件內容印出來，不用真的寄信就能點連結測試；其他環境只記錄沒有寄出 */
	private static boolean logMail(String email, String content) {
		boolean local = WEB_PATH != null && WEB_PATH.startsWith("http://localhost");
		if (local) {
			log.warn("未設定 APP_MAIL_USERNAME / APP_MAIL_PASSWORD，信件沒有寄出。收件人：{}，內容：{}", email, content);
		} else {
			log.warn("未設定 APP_MAIL_USERNAME / APP_MAIL_PASSWORD，信件沒有寄出");
		}
		return local;
	}

	/** 產生信箱驗證碼：AES-GCM 加密並防竄改，每次使用隨機 IV，24 小時內有效 */
	public String generateEncryptedToken(String identifier) throws GeneralSecurityException {
		return generateEncryptedToken(identifier, MAIL_VERIFICATION, TOKEN_LIFETIME);
	}

	/** 不同用途使用不同金鑰，例如信箱驗證的連結不能拿來重設密碼 */
	public String generateEncryptedToken(String identifier, String purpose, Duration lifetime) throws GeneralSecurityException {
		byte[] iv = new byte[GCM_IV_BYTES];
		RANDOM.nextBytes(iv);
		String raw = identifier + "," + Instant.now().plus(lifetime).getEpochSecond();
		byte[] encrypted = cipher(Cipher.ENCRYPT_MODE, iv, purpose).doFinal(raw.getBytes(StandardCharsets.UTF_8));
		byte[] token = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
		return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
	}

	/** 解出驗證碼中的信箱；被竄改、不是本站產生或過期時丟出例外 */
	public String decryptToken(String code) throws GeneralSecurityException {
		return decryptToken(code, MAIL_VERIFICATION);
	}

	public String decryptToken(String code, String purpose) throws GeneralSecurityException {
		byte[] token = Base64.getUrlDecoder().decode(code);
		if (token.length <= GCM_IV_BYTES) {
			throw new GeneralSecurityException("驗證碼不正確");
		}
		byte[] iv = Arrays.copyOf(token, GCM_IV_BYTES);
		String raw = new String(cipher(Cipher.DECRYPT_MODE, iv, purpose).doFinal(token, GCM_IV_BYTES, token.length - GCM_IV_BYTES), StandardCharsets.UTF_8);
		int comma = raw.lastIndexOf(',');
		if (Instant.now().getEpochSecond() > Long.parseLong(raw.substring(comma + 1))) {
			throw new GeneralSecurityException("驗證碼已過期");
		}
		return raw.substring(0, comma);
	}

	private static Cipher cipher(int mode, byte[] iv, String purpose) throws GeneralSecurityException {
		// 由 JWT_SECRET 衍生出各用途專用的金鑰，不直接共用同一把
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(JWTUtil.getSigningKey());
		SecretKeySpec key = new SecretKeySpec(mac.doFinal(purpose.getBytes(StandardCharsets.UTF_8)), "AES");
		Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
		cipher.init(mode, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
		return cipher;
	}
	
}
