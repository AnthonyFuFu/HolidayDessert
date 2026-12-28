package com.holidaydessert.interceptors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holidaydessert.model.Employee;
import com.holidaydessert.service.AuthorityService;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminAuthInterceptor：後台登入與權限")
class AdminAuthInterceptorTest {

	@Mock
	private AuthorityService authorityService;

	private final MockHttpServletRequest request = new MockHttpServletRequest();
	private final MockHttpServletResponse response = new MockHttpServletResponse();
	private AdminAuthInterceptor interceptor;
	private HandlerMethod handler;

	@BeforeEach
	void setUp() throws Exception {
		interceptor = new AdminAuthInterceptor(authorityService, new ObjectMapper());
		handler = new HandlerMethod(this, "toString");
	}

	private boolean visit(String path) throws Exception {
		request.setServletPath(path);
		return interceptor.preHandle(request, response, handler);
	}

	private void login(String empId) {
		request.getSession().setAttribute("employeeSession", Employee.builder().empId(empId).build());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/admin/employee/authUpdateSubmit", "/admin/ticket/orderTables", "/admin/settings", "/admin/index" })
	@DisplayName("沒登入時所有後台 API 都回 401")
	void anonymous_isRejected(String path) throws Exception {
		assertThat(visit(path)).isFalse();
		assertThat(response.getStatus()).isEqualTo(401);
		verifyNoInteractions(authorityService);
	}

	@Test
	@DisplayName("沒登入時用瀏覽器開啟頁面會導向登入頁")
	void anonymous_page_redirectsToLogin() throws Exception {
		request.addHeader("Accept", "text/html,application/xhtml+xml");

		assertThat(visit("/admin/order/list")).isFalse();
		assertThat(response.getRedirectedUrl()).isEqualTo("/admin/login");
	}

	@ParameterizedTest
	@ValueSource(strings = { "/admin/login", "/admin/doLogin", "/admin/logout" })
	@DisplayName("登入與登出頁不需要登入")
	void loginPages_arePublic(String path) throws Exception {
		assertThat(visit(path)).isTrue();
	}

	@Test
	@DisplayName("靜態檔案不需要登入")
	void staticFiles_arePublic() throws Exception {
		request.setServletPath("/admin/js/load/theme.js");

		assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
	}

	@Test
	@DisplayName("員工只能使用有權限的功能")
	void employee_needsAuthority() throws Exception {
		login("2");
		when(authorityService.list(argThat(authority -> "2".equals(authority.getEmpId())))).thenReturn(List.of(Map.of("FUNC_LINK", "/admin/order/list")));

		assertThat(visit("/admin/order/status")).isTrue();
		assertThat(visit("/admin/employee/authUpdateSubmit")).isFalse();
		assertThat(response.getStatus()).isEqualTo(403);
	}

	@Test
	@DisplayName("沒有任何權限的員工只能使用共用功能")
	void employeeWithoutAuthority_onlyCommonPages() throws Exception {
		login("2");
		when(authorityService.list(argThat(authority -> true))).thenReturn(null);

		assertThat(visit("/admin/company/list")).isFalse();
		assertThat(visit("/admin/index")).isTrue();
	}

	@Test
	@DisplayName("內建的最高管理者可以使用全部功能")
	void builtInAdmin_hasEverything() throws Exception {
		login(null);

		assertThat(visit("/admin/employee/list")).isTrue();
		verifyNoInteractions(authorityService);
	}

}
