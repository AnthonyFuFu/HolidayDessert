package com.holidaydessert.controller;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.holidaydessert.model.ApiReturnObject;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@Tag(name = "提取PDF文字")
@RequestMapping("/api")
public class PdfController {
	
	@PostMapping("/extractPDF")
	public ResponseEntity<?> extractPDF(@RequestParam MultipartFile file) {
		try {
			String pdfText = extractTextFromPDF(file.getInputStream());
			log.info(pdfText);
			ApiReturnObject apiReturnObject = ApiReturnObject.success("取得對話成功", pdfText);
			return ResponseEntity.ok(apiReturnObject);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
	
	public static String extractTextFromPDF(InputStream inputStream) {
		StringBuilder text = new StringBuilder();
		try {
			PdfReader reader = new PdfReader(inputStream);
			int numberOfPages = reader.getNumberOfPages();
			for (int i = 1; i <= numberOfPages; i++) {
				text.append(PdfTextExtractor.getTextFromPage(reader, i));
			}
			reader.close();
		} catch (IOException e) {
			log.error("處理失敗", e);
		}
		return text.toString();
	}
	
//	@RequestMapping(value = "/extractPDF", method = { RequestMethod.GET, RequestMethod.POST })
////	public ResponseEntity<?> extractPDF() {
//	public ResponseEntity<?> extractPDF(@RequestParam("file") MultipartFile file) {
//		try {
//			String pdfText = extractTextFromPDF("C:\\Users\\TKB0004757\\Downloads\\生物課程報告-分裂組探究實驗教學.pdf");
//			log.info(pdfText);
//			ApiReturnObject apiReturnObject =  ApiReturnObject.success("取得對話成功", pdfText);
//			return ResponseEntity.ok(apiReturnObject);
//		} catch (Exception e) {
//			return ResponseEntity.badRequest().body(e.getMessage());
//		}
//	}
//	public static String extractTextFromPDF(String filePath) {
//		StringBuilder text = new StringBuilder();
//		try {
//			PdfReader reader = new PdfReader(filePath);
//			int numberOfPages = reader.getNumberOfPages();
//			for (int i = 1; i <= numberOfPages; i++) {
//				text.append(PdfTextExtractor.getTextFromPage(reader, i));
//			}
//			reader.close();
//		} catch (IOException e) {
//			e.printStackTrace();
//		}
//		return text.toString();
//	}

}
