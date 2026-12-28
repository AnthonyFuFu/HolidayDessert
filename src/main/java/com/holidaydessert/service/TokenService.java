package com.holidaydessert.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.holidaydessert.dao.TokenDao;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenService {

	private final TokenDao tokenDao;
	
	public List<Map<String, Object>> getToken(String memEmail,String memPassword) {
		return tokenDao.getToken(memEmail, memPassword);
	}
	
}
