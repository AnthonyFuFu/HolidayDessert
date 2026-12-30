package com.holidaydessert.utils;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;

class UserAgentUtilsTest {

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"Mozilla/5.0 (iPhone; CPU iPhone OS 12_4 like Mac OS X) Safari/604.1 | true",
			"Mozilla/5.0 (iPad; CPU OS 12_2 like Mac OS X) Safari/604.1 | true",
			"Mozilla/5.0 (iPhone; CPU iPhone OS 17_4 like Mac OS X) Version/17.4 Safari/604.1 | false",
			"Mozilla/5.0 (Macintosh; Intel Mac OS X 10_14_6) Version/12.1 Safari/605.1 | true",
			"Mozilla/5.0 (Windows NT 10.0) Chrome/60.0 Safari/537.36 | true",
			"Mozilla/5.0 (Windows NT 10.0) Chrome/99.0 Safari/537.36 | false",
			"Mozilla/5.0 (X11) Chromium/51.0 | true",
			"Mozilla/5.0 (Linux; Android 9) UCBrowser/12.13.1.0 | true",
			"Mozilla/5.0 (Linux; Android 9) UCBrowser/12.13.2.0 | false",
	})
	void 判斷不支援SameSiteNone的瀏覽器(String userAgent, boolean incompatible) {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("user-agent", userAgent);
		assertThat(UserAgentUtils.isSameSiteInCompatibleClient(request)).isEqualTo(incompatible);
	}
}
