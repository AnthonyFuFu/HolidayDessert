package com.holidaydessert.kafka;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.dto.MemberMessage;
import com.holidaydessert.model.Member;

import lombok.extern.slf4j.Slf4j;

/** Kafka 發送範例（用法見 kafka.txt），只有啟用 kafka profile 時才會載入 */
@Slf4j
@RestController
@Profile("kafka")
@RequestMapping("kafka")
public class ProducerController {

	@Autowired(required = false) //如果有 KafkaTemplate 就幫我注入，沒有的話就塞 null，不要炸
	private KafkaTemplate<String, Member> kafkaTemplate;

	@PostMapping("/publish")
	public String publish(@RequestBody MemberMessage message) {
	    Member member = message.toEntity();
	    try {
	    	if (kafkaTemplate == null) {
	    	    return "Kafka is disabled";
	    	}
	    	// Spring Kafka 3.x：send() 回傳 CompletableFuture
	        CompletableFuture<SendResult<String, Member>> future = kafkaTemplate.send(KafkaProducerConfig.JSON_TOPIC, member);
	        future.whenComplete((result, ex) -> {
	            if (ex == null) {
	                log.info("success send message:{} with offset:{} ", member, result.getRecordMetadata().offset());
	            } else {
	            	log.error("fail send message! Do somthing....");
	            }
	        });
	        return "Published done";
	    } catch (Exception e) {
	        e.printStackTrace();
	        return "Publish failed: " + e.getMessage();
	    }
	}

	@GetMapping("/publish/{memName}/{account}/{password}/{gender}/{phone}/{email}/{address}/{birthday}/{picture}/{image}")
	public String post(@PathVariable String memName, @PathVariable String account, @PathVariable String password,
			@PathVariable String gender, @PathVariable String phone, @PathVariable String email,
			@PathVariable String address, @PathVariable String birthday, @PathVariable String picture,
			@PathVariable String image) {
		Member member = new Member();
		member.setMemName(memName);
		member.setMemAccount(account);
		member.setMemPassword(password);
		member.setMemGender(gender);
		member.setMemPhone(phone);
		member.setMemEmail(email);
		member.setMemAddress(address);
		member.setMemBirthday(birthday);
		member.setMemPicture(picture);
		member.setMemImage(image);

		kafkaTemplate.send(KafkaProducerConfig.JSON_TOPIC, member);

		return "Published done";
	}
}
