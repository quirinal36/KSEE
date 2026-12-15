package www.ksee.kr.security.config;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.BeanIds;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.builders.WebSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import www.ksee.kr.security.CustomAuthenticationFailureHandler;
import www.ksee.kr.security.CustomAuthenticationSuccessHandler;
import www.ksee.kr.security.CustomLogoutSuccessHandler;


/**
 * security 설정 클래스 
 * 
 * @author Lee
 *
 */
@ComponentScan("www")
@Configuration
@PropertySource(value = "classpath:ksee-hosting.properties", ignoreResourceNotFound = true)
@EnableWebSecurity // 웹 보안설정
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class WebSecurityConfig extends WebSecurityConfigurerAdapter {
	private static final String[] IGNORED_RESOURCE_LIST = new String[] {"/resources/**", "/robots.txt", "/sitemap.xml","/.well-known/**"};
	@Autowired
	private CustomAuthenticationSuccessHandler loginSuccessHandler;
	
	@Autowired
	private CustomAuthenticationFailureHandler loginFailureHandler;
	
	@Autowired
	private CustomLogoutSuccessHandler logoutSuccessHandler;
	
	@Autowired
	private CustomAuthenticationProvider authProvider;

	// KSEE hosting uses loopback for HTTP and a separate local interface for TLS termination.
	// Override this address when moving hosts. Never infer HTTPS from a client-supplied header.
	@Value("${ksee.httpsProxyAddress:}")
	private String httpsProxyAddress;

	static RequestMatcher registrationChannel(String proxyAddress) {
		RequestMatcher registration = new OrRequestMatcher(
				new AntPathRequestMatcher("/symposium/apply/**"),
				new AntPathRequestMatcher("/admin/apply/**"));
		return request -> {
			if (!registration.matches(request)) return false;
			boolean fromTlsProxy = proxyAddress != null && !proxyAddress.isEmpty()
					&& proxyAddress.equals(request.getRemoteAddr())
					&& proxyAddress.equals(request.getLocalAddr());
			return !fromTlsProxy;
		};
	}

	static LoginUrlAuthenticationEntryPoint registrationLogin() {
		// The TLS proxy forwards to Tomcat over HTTP, including the admin login redirect.
		LoginUrlAuthenticationEntryPoint login = new LoginUrlAuthenticationEntryPoint("/member/login");
		login.setForceHttps(true);
		return login;
	}

	/**
	 * security 를 지정하지 않을 경로
	 */
	@Override
	public void configure(WebSecurity web) throws Exception {
		web.ignoring().antMatchers(IGNORED_RESOURCE_LIST);
		
	}
	
	/**
	 * http 의 모든 요청에 인증절차를 받는것
	 * 로그인페이지를 별도로 설정 가능
	 * 로그인처리를 담당하는 경로와 실패를 처리하는 경로 정의 가능
	 * 로그아웃 후 쿠키 제거하는 기능도 들어가있음
	 * 
	 */
	@Override
	protected void configure(HttpSecurity http) throws Exception {
		http.requiresChannel().requestMatchers(registrationChannel(httpsProxyAddress)).requiresSecure();
		http.exceptionHandling().defaultAuthenticationEntryPointFor(
				registrationLogin(), new AntPathRequestMatcher("/admin/apply/**"));
//		http.sessionManagement().invalidSessionUrl("/login")
//			.sessionFixation().migrateSession()
//			.maximumSessions(1);
		http
			.formLogin()
			.loginPage("/member/login")
			.loginProcessingUrl("/member/loginProcess")
			.usernameParameter("loginid")
			.passwordParameter("loginpwd")
			.successHandler(loginSuccessHandler)
			.failureHandler(loginFailureHandler)
			.permitAll()
			.and()
			.exceptionHandling().accessDeniedPage("/403")
			.and()
			.headers().frameOptions().disable()
			.and()
			.logout().logoutUrl("/j_spring_security_logout")
			.deleteCookies("JSESSIONID")
			.logoutSuccessHandler(logoutSuccessHandler)
			.logoutSuccessUrl("/")
			.and()
			.authorizeRequests()
			.antMatchers("/admin/**").hasRole("ADMIN")
			.antMatchers("/member/login", "/**").permitAll()
			.anyRequest().authenticated()
			.and()
			.httpBasic()
			.and()
			.csrf().disable();
	}
	@Autowired
	public void configureGlobal(AuthenticationManagerBuilder auth) throws Exception{
		auth.authenticationProvider(authProvider);
	}
	
	@Bean
	@Override
	public AuthenticationManager authenticationManagerBean() throws Exception {
		return super.authenticationManagerBean();
	}
}
