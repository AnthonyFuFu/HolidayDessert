package com.holidaydessert.kafka;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.holidaydessert.model.Member;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@Profile("kafka")
@RequestMapping("/api/kafka")
public class ProducerController {

	@Autowired
	private KafkaTemplate<String, Member> kafkaTemplate;

	public record MemberMessage(String memName, String memEmail) {
	}

	@PostMapping("/publish")
	public String publish(@RequestBody MemberMessage message) {
		Member member = Member.builder().memName(message.memName()).memEmail(message.memEmail()).build();
	    try {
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
	        log.error("處理失敗", e);
	        return "Publish failed";
	    }
	}

}
