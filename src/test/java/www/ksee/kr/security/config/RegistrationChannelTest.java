package www.ksee.kr.security.config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.web.util.matcher.RequestMatcher;

public class RegistrationChannelTest {
	private static final String PROXY = "192.0.2.42";
	private final RequestMatcher channel = WebSecurityConfig.registrationChannel(PROXY);

	private MockHttpServletRequest request(String path, String remote, String local) {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
		request.setServletPath(path);
		request.setRemoteAddr(remote);
		request.setLocalAddr(local);
		return request;
	}

	@Test
	public void plainHttpRequiresTlsForSubmissionLookupAndAdmin() {
		for (String path : new String[] {"/symposium/apply", "/symposium/apply/45",
				"/symposium/apply/search", "/admin/apply/list/45/excel"}) {
			MockHttpServletRequest http = request(path, "127.0.0.1", "127.0.0.1");
			http.addHeader("X-Forwarded-Proto", "https");
			assertTrue(path, channel.matches(http));
			assertFalse(path, channel.matches(request(path, PROXY, PROXY)));
		}
		assertFalse(channel.matches(request("/symposium/domestic", "127.0.0.1", "127.0.0.1")));
	}

	@Test
	public void adminLoginKeepsHttpsBehindTheHostingProxy() throws Exception {
		for (String name : new String[] {"ksee.kr", "www.ksee.kr"}) {
			MockHttpServletRequest req = request("/admin/apply/list/45", PROXY, PROXY);
			req.setServerName(name);
			req.setServerPort(80);
			MockHttpServletResponse response = new MockHttpServletResponse();
			WebSecurityConfig.registrationLogin().commence(req, response,
					new InsufficientAuthenticationException("Login required"));
			org.junit.Assert.assertEquals("https://" + name + "/member/login", response.getRedirectedUrl());
		}
	}

	@Test
	public void onlyTheConfiguredLocalTlsProxyCanSkipTheChannelCheck() {
		String path = "/symposium/apply/45";
		assertTrue(channel.matches(request(path, "192.0.2.1", PROXY)));
		assertTrue(channel.matches(request(path, PROXY, "127.0.0.1")));
		assertTrue(WebSecurityConfig.registrationChannel("").matches(request(path, PROXY, PROXY)));
	}
}
