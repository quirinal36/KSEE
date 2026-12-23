package www.ksee.kr.web;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import com.sendgrid.SendGridException;

import www.ksee.kr.vo.EmailToken;
import www.ksee.kr.service.RecaptchaService;
import www.ksee.kr.vo.UserVO;

@RequestMapping("/member")
@Controller
public class MemberController extends KseeController{
	
	@Autowired
	private RecaptchaService recaptchaService;
	
	@RequestMapping("/login")
	public ModelAndView getLoginView(ModelAndView mv,
			HttpServletRequest request,
			@RequestParam(value = "loginRedirect", required = false) String redirectUrl) {
		final String currentUrl = "/member/login";
		mv.addObject("curMenu", getCurMenus(currentUrl));
		
		String refererUrl = request.getHeader("Referer");
		if (redirectUrl != null) {
			mv.addObject("loginRedirect", redirectUrl);
		}else {
			mv.addObject("loginRedirect", refererUrl);
		}
		mv.setViewName("/member/login");
		return mv;
	}
	@RequestMapping(value= {"/signup", "/signup/{complete}"}, method = RequestMethod.GET)
	public ModelAndView getSignupView(ModelAndView mv,
			HttpServletRequest request, @PathVariable(value="complete")Optional<String> complete) {
		boolean loggedIn = isLoginedUser(request);
		boolean completed = loggedIn && "complete".equals(complete.orElse(""));
		if (loggedIn && !completed) return new ModelAndView("redirect:/");
		mv.addObject("curMenu", getCurMenus("/member/signup"));
		mv.addObject("title", "회원가입");
		if (completed) mv.addObject("afterSignup", "complete");
		else mv.addObject("recaptchaSiteKey", recaptchaService.getSiteKey());
		mv.setViewName("/member/signup");
		return mv;
	}
	
	/**
	 * 회원가입 결과
	 * @param user
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/signup", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String saveUser(UserVO user,
			@RequestParam(value = "g-recaptcha-response", required = false) String recaptchaResponse,
			HttpServletRequest request, Locale locale) {
		final String inputPwd = user.getPassword();
		JSONObject json = new JSONObject();
		
		if (user.getUser_role() < UserVO.ROLE_STUDENT || user.getUser_role() > UserVO.ROLE_COMPANY) {
			return json.put("result", -1).toString();
		}
		// reCAPTCHA 검증
		String clientIp = recaptchaService.getClientIp(request);
		boolean isRecaptchaValid = recaptchaService.verifyRecaptcha(recaptchaResponse, clientIp);
		
		if (!isRecaptchaValid) {
			json.put("result", -2);
			json.put("message", messageSource.getMessage("member.signup.recaptcha.fail", null, locale));
			return json.toString();
		}
		
		try {
			int result = userService.insert(user);
			json.put("result", result);
			// 회원가입 직후 로그인
			login(user.getLogin(), inputPwd, request);
		} catch (org.springframework.dao.DuplicateKeyException e) {
			json.put("result", -1);
			json.put("message", messageSource.getMessage("member.signup.exist", null, locale));
		} catch (NullPointerException e) {
			json.put("result", -1);
		}
		
		return json.toString();
	}
	private void login(String login, String inputPwd, HttpServletRequest request) {
		UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(login, inputPwd);
		authToken.setDetails(new WebAuthenticationDetails(request));
		Authentication authentication = authenticationManager.authenticate(authToken);
		SecurityContextHolder.getContext().setAuthentication(authentication);
	}
	/**
	 * 중복 아이디가 존재하는지 
	 * @param user
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/get", method = RequestMethod.GET, produces = "application/json; charset=utf8")
	public String getUser(UserVO user, Locale locale) {
		List<UserVO> findUsers = userService.select(user);
		
		JSONObject json = new JSONObject();
		if(findUsers != null && findUsers.size()>0) {
			json.put("result", findUsers.size());
			json.put("message", messageSource.getMessage("member.signup.exist", null, locale));
		}else if(userService.isValid(user)==false) {
			json.put("result", -1);
			json.put("message", messageSource.getMessage("member.signup.login.length", null, locale));
		}else {
			json.put("result", 0);
			json.put("message", messageSource.getMessage("member.signup.login.enable", null, locale));
		}
		
		return json.toString();
	}
	
	@RequestMapping(value="/findId", method = RequestMethod.GET)
	public ModelAndView getFindIdView(ModelAndView mv) {
		mv.setViewName("/member/findId");
		return mv;
	}
	
	@ResponseBody
	@RequestMapping(value="/findId", method = RequestMethod.POST, produces = "application/json; charset=utf8;")
	public String postFindIdView(ModelAndView mv, UserVO user) {
		JSONObject json = new JSONObject();
		user = userService.selectFindId(user);
		if(user != null && user.getId()>0) {
			json.put("result", user.getId());
			json.put("login", user.getLogin());
		}else {
			json.put("result", 0);
		}
		return json.toString();
	}
	/**
	 * 비밀번호 찾기 화면
	 * @param mv
	 * @return
	 */
	@RequestMapping(value="/findPwd", method = RequestMethod.GET)
	public ModelAndView getFindPwdView(ModelAndView mv, HttpServletRequest request) {
		if(isLoginedUser(request)) {
			mv.setViewName("redirect:/");
			return mv;
		}
		final String currentUrl = "/member/findPwd";
		mv.addObject("curMenu", getCurMenus(currentUrl));
		mv.setViewName("/member/findPwd");
		return mv;
	}
	private String fullEmail(UserVO input) {
		return new StringBuilder().append(input.getEmail()).append("@").append(input.getDomain()).toString();
	}
	@ResponseBody
	@RequestMapping(value="/findPwd/submit", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String sendEmailForFindPwd(UserVO user, HttpServletRequest request,
			Locale locale) {
		
		JSONObject json = new JSONObject();
		UserVO selectedUser = userService.selectOne(user);
		if(selectedUser == null) {
			json.put("result", -1);
			json.put("msg", messageSource.getMessage("member.find_pwd.not_exist", null, locale));
		}else {
			if(fullEmail(selectedUser).equals(user.getEmail())) {
				EmailToken resetToken = EmailToken.newInstance(selectedUser.getId(), UUID.randomUUID().toString());
				resetToken.setIsPwd(EmailToken.IS_PWD);
				json.put("result", 0);
				json.put("msg", messageSource.getMessage("member.find.password.failed", null, locale));
				if (tokenService.insert(resetToken) > 0) {
					try {
						String subject = messageSource.getMessage("member.find.email_title", null, locale);
						sendResetLink(resetToken, getBaseUrl(request), subject, selectedUser, locale);
						String msg = messageSource.getMessage("member.find.password.submit", null, locale);
						json.put("msg", msg.replace("{email}", user.getEmail()));
						json.put("result", 1);
					} catch (IOException | SendGridException e) {
						tokenService.delete(resetToken);
						logger.warning("Password reset email could not be sent");
					}
				}
			}else {
				json.put("result", 0);
				json.put("msg", messageSource.getMessage("member.find_pwd.email_not_matched", null, locale));
			}
		}
		return json.toString();
	}
	void sendResetLink(EmailToken link, String url, String subject, UserVO user, Locale locale)
			throws IOException, SendGridException {
		link.sendEmail(url, subject, user, link, locale);
	}

	@RequestMapping(value="/validate/token")
	public ModelAndView getValidateTokenView(ModelAndView mv, 
			EmailToken emailToken, HttpServletRequest request) {
		final String currentUrl = "/member/newPwd";
		
		mv.addObject("curMenu", getCurMenus(currentUrl));
		mv.addObject("title", "비밀번호변경");
		
		if (tokenService.validResetLink(emailToken)) {
			mv.addObject("user", UserVO.newInstanse(emailToken.getUserId()));
			mv.addObject("resetToken", emailToken.getToken());
		}
		mv.setViewName("/member/validate/token");
		return mv;
	}
	/**
	 * 새 비밀번호 입력화면
	 * @param mv
	 * @return
	 */
	@RequestMapping("/newPwd")
	public ModelAndView getNewPwdView(ModelAndView mv, HttpServletRequest request) {
		final String currentUrl = "/member/newPwd";
		mv.addObject("curMenu", getCurMenus(currentUrl));
	
		UserVO user = getUser();
		mv.addObject("user", user);
		mv.setViewName("/member/newPwd");
		return mv;
	}
	
	/**
	 * 새 비밀번호 적용
	 * @param user
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value= {"/newPwd/send", "/newPwd/send/{userId}"}, method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String sendNewPwd(Locale locale, UserVO user, HttpServletRequest request,
			HttpServletResponse response, @PathVariable("userId")Optional<Integer>userId) {
		JSONObject json = new JSONObject();
		
		if (user.getPassword() == null || user.getPassword().length() < 6
				|| !user.getPassword().equals(user.getPassword_confirm())) {
			json.put("result", 0);
			json.put("message", messageSource.getMessage("member.password_not_match", null, locale));
		} else if (userId.isPresent()) {
			int result = tokenService.resetPassword(userId.get(), request.getParameter("resetToken"), user.getPassword());
			json.put("result", result);
			if (result == 0) {
				json.put("message", messageSource.getMessage("member.new_pwd.expired_token", null, locale));
			}
		} else if (isLoginedUser(request)) {
			UserVO current = UserVO.newInstanse(getUser().getId());
			current.setPassword(user.getPassword());
			json.put("result", userService.update(current));
		}else {
			json.put("result", 0);
			json.put("message", messageSource.getMessage("member.please_login", null, locale));
		}
		
		return json.toString();
	}
	
	@RequestMapping("/myinfo")
	public ModelAndView getMyinfoView(ModelAndView mv, 
			HttpServletRequest request) {
		if(!isLoginedUser(request)) {
			mv.setViewName("redirect:/member/login");
			return mv;
		}
		
		final String currentUrl = "/member/myinfo";
		mv.addObject("curMenu", getCurMenus(currentUrl));
		UserVO user = getUser();
		
		mv.addObject("user", user);
		mv.setViewName("/member/myinfo");
		return mv;
	}
	
	@ResponseBody
	@RequestMapping(value="/edit", method = RequestMethod.POST)
	public String postEditInfo(UserVO user) {
		JSONObject json = new JSONObject();
		UserVO current = getUser();
		if (current == null || current.getId() <= 0) return json.put("result", 0).toString();
		user.setId(current.getId());
		user.setPassword(null);
		if (current.getUser_role() == UserVO.ROLE_ADMIN || user.getUser_role() < UserVO.ROLE_STUDENT
				|| user.getUser_role() > UserVO.ROLE_COMPANY) {
			user.setUser_role(current.getUser_role());
		}
		int result = userService.update(user);
		json.put("result", result);
		return json.toString();
	}
	/**
	 * 회원정보 수정창
	 * @param mv
	 * @param request
	 * @return
	 */
	@RequestMapping(value="/edit", method = RequestMethod.GET)
	public ModelAndView getEditView(ModelAndView mv,
			HttpServletRequest request) {
		if(!isLoginedUser(request)) {
			mv.setViewName("redirect:/member/login");
			return mv;
		}
		
		final String currentUrl = "/member/myinfo";
		mv.addObject("curMenu", getCurMenus(currentUrl));
		UserVO user = getUser();
		
		mv.addObject("user", user);
		mv.setViewName("/member/edit");
		return mv;
	}
	/**
	 * 회원탈퇴
	 * @param mv
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/delete", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String deleteUser(Locale locale, @RequestParam(value="password")String password) {
		UserVO user = getUser();
		JSONObject json = new JSONObject();
		if(user != null) {
			boolean passwordMatches = userService.isPasswordValid(user, password);
			
			if(passwordMatches) {
				json.put("result", userService.delete(user));
				json.put("logout", "/j_spring_security_logout");
			}else {
				json.put("result", 0);
				json.put("msg", messageSource.getMessage("member.signup.not_matched_pwd", null, locale));
			}
		}
		return json.toString();
	}
	@RequestMapping(value="/delete", method = RequestMethod.GET)
	public ModelAndView getDeleteView(ModelAndView mv) {
		mv.setViewName("/member/delete");
		return mv;
	}
	
	@RequestMapping(value="/loginProcess", method= RequestMethod.POST)
	public ModelAndView getLoginProcessPostView(ModelAndView mv) {
		mv.setViewName("/member/login");
		return mv;
	}
	
	/**
	 * 로그인 한 유저인지 판별
	 * 
	 * @param request
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/isLogin")
	public String isLoginedUserView(HttpServletRequest request) {
		JSONObject json = new JSONObject();
		json.put("result", isLoginedUser(request));
		
		return json.toString();
	}
	
	/**
	 * 관리자 유저인지 판별
	 * 
	 * @param request
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/isAdmin")
	public String isAdminUser(HttpServletRequest request) {
		JSONObject json = new JSONObject();
		json.put("result", request.isUserInRole(UserVO.ADMIN));
		return json.toString();
	}
}
