package com.holidaydessert.dao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class TokenDao {

	private final JdbcTemplate jdbcTemplate;

	public List<Map<String, Object>> getToken(String memEmail,String memPassword) {
		
		List<Object> args = new ArrayList<>();
		String sql = " SELECT * FROM holiday_dessert.member "
				   + " WHERE MEM_EMAIL = ? AND MEM_PASSWORD = ? AND MEM_STATUS = 1 ";
		
		args.add(memEmail);
		args.add(memPassword);

		List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, args.toArray());

		return list.isEmpty() ? null : list;
	}

}
