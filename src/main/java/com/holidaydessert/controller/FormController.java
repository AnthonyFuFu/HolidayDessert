package com.holidaydessert.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.dto.ContactForm;
import com.holidaydessert.dto.StatusMessage;
import com.holidaydessert.model.Form;
import com.holidaydessert.service.FormService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/form")
@Tag(name = "送單")
@RequiredArgsConstructor
public class FormController {

	private final FormService formService;

	@PostMapping("/sendForm")
	@Operation(summary = "送單", description = "送單聯絡我們")
	public StatusMessage sendForm(@RequestBody ContactForm contact) {
		try {
			formService.add(Form.builder()
					.formPhone(contact.formPhone())
					.formEmail(contact.formEmail())
					.formContent(contact.formContent())
					.formCreateBy(contact.formCreateBy())
					.build());
			return new StatusMessage("T", "送出成功");
		} catch (Exception e) {
			log.error("聯絡表單儲存失敗", e);
			return new StatusMessage("F", "失敗");
		}
	}

}
