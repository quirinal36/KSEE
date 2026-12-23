package www.ksee.kr.vo;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.io.FileUtils;
import org.springframework.util.ResourceUtils;

import com.sendgrid.SendGridException;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import www.ksee.kr.Config;
import www.ksee.kr.util.EmailUtil;

@Getter
@Setter
@ToString
public class EmailToken extends PasswordResetToken {
	public static final int IS_EMAIL = 0;
	public static final int IS_PWD = 1;
	
	int used;
	int isPwd;
	
	public EmailToken() {
		
	}
	public static EmailToken newInstance(Integer userId) {
		EmailToken result = new EmailToken();
		result.setUserId(userId);
		return result;
	}
	public static EmailToken newInstance(Integer userId, String token) {
		EmailToken result = new EmailToken();
		result.setUserId(userId);
		result.setToken(token);
		return result;
	}
	public boolean isValidToken(String input) {
		if (input == null || input.isEmpty() || registDate == null || isPwd != IS_PWD) return false;
		return used == 0 && input.equals(token) && registDate.toLocalDate().plusDays(1).isAfter(LocalDate.now());
	}
	public void sendEmail(String appUrl, final String subject,
			UserVO user,
			EmailToken usertoken, Locale locale)
			throws IOException, SendGridException {
		final String senderEmail = Config.NO_REPLY_EMAIL;
		EmailVO emailVO = new EmailVO(assembleEmail(user), senderEmail);
		
		final String template = new StringBuilder()
				.append("classpath:txt/email_newpassword_")
				.append(locale.getLanguage())
				.append(".html").toString();
		File fileMsg = ResourceUtils.getFile(template);
		String data = FileUtils.readFileToString(fileMsg, Config.ENCODING);

		// 패턴에 맞는 ${ } 기호가 나오는지 판별한다.
		final String regex = "[\\$][\\{]\\w+[\\}]";
		Pattern pattern = Pattern.compile(regex);
		Matcher matcher = pattern.matcher(data);
		if (matcher.find()) {
			// 사용자이름
			data = data.replace(matcher.group(0), user.getUsername());
		}
		if (matcher.find()) {
			// 이메일인증 링크
			String returnUrl = new StringBuilder()
					.append(appUrl)
					.append("/member/validate/token")
					.append("?token=").append(usertoken.getToken())
					.append("&userId=").append(user.getId())
					.append("&lang=").append(locale)
					.toString();

			data = data.replace(matcher.group(0), returnUrl);
		}

		emailVO.setSubject(subject);
		emailVO.setMessage(data);

		File file = ResourceUtils.getFile("classpath:sendgrid.env");
		String apiKey = FileUtils.readFileToString(file, Config.ENCODING);
		
		EmailUtil emailUtil = new EmailUtil(apiKey);
		if (!emailUtil.sendGridEmailHtml(emailVO)) throw new IOException("Reset email was not accepted");
	}
	private String assembleEmail(UserVO user) {
		return new StringBuilder().append(user.getEmail()).append("@").append(user.getDomain()).toString();
	}
}
