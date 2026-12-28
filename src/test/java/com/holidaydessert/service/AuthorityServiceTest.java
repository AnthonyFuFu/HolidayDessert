package com.holidaydessert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.holidaydessert.dao.AuthorityDao;
import com.holidaydessert.model.Employee;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthorityService：後台功能權限")
class AuthorityServiceTest {

	private static final List<Map<String, Object>> MEMBER = List.of(Map.of("FUNC_LINK", "/admin/member/list"));

	@Mock
	private AuthorityDao authorityDao;

	@InjectMocks
	private AuthorityService authorityService;

	@Test
	@DisplayName("內建的最高管理者沒有員工編號，擁有全部功能")
	void functions_builtInAdmin_returnsAll() {
		when(authorityDao.listAllFunctions()).thenReturn(MEMBER);

		assertThat(authorityService.functions(new Employee())).isEqualTo(MEMBER);
		verify(authorityDao, never()).list(any());
	}

	@Test
	@DisplayName("員工只取得自己有權限的功能")
	void functions_employee_returnsOwn() {
		when(authorityDao.list(argThat(authority -> "2".equals(authority.getEmpId())))).thenReturn(MEMBER);

		assertThat(authorityService.functions(Employee.builder().empId("2").build())).isEqualTo(MEMBER);
		verify(authorityDao, never()).listAllFunctions();
	}

	@Test
	@DisplayName("沒有任何權限時回傳空清單")
	void functions_withoutAuthority_returnsEmpty() {
		when(authorityDao.list(any())).thenReturn(null);

		assertThat(authorityService.functions(Employee.builder().empId("2").build())).isEmpty();
	}

}
