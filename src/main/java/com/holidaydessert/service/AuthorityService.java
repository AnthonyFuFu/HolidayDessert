package com.holidaydessert.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.holidaydessert.dao.AuthorityDao;
import com.holidaydessert.model.Authority;
import com.holidaydessert.model.Employee;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthorityService {
	
	private final AuthorityDao authorityDao;

	// =============================================
	// back
	// =============================================
	/** 員工可以使用的功能；內建的最高管理者不在員工資料裡，沒有權限紀錄，擁有全部功能 */
	public List<Map<String, Object>> functions(Employee employee) {
		if (employee.getEmpId() == null) {
			return authorityDao.listAllFunctions();
		}
		Authority authority = new Authority();
		authority.setEmpId(employee.getEmpId());
		return Objects.requireNonNullElse(authorityDao.list(authority), List.of());
	}

	public List<Map<String, Object>> getAuthorityList(Authority authority) {
		return authorityDao.getAuthorityList(authority);
	}
	
	public int getCount() {
		return authorityDao.getCount();
	}

	public void addAdminAuthority(Employee employee, List<Map<String, Object>> empFunction) {
		authorityDao.addAdminAuthority(employee, empFunction);
	}
	
	public void addStaffAuthority(Employee employee, List<Map<String, Object>> empFunction) {
		authorityDao.addStaffAuthority(employee, empFunction);
	}
	
	public void update(Authority authority) {
		authorityDao.update(authority);
	}
	
}
