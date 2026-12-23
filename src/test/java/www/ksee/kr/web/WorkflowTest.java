package www.ksee.kr.web;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;

import org.h2.jdbcx.JdbcDataSource;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.AppConfig;
import www.ksee.kr.dao.EmailResultDAO;
import www.ksee.kr.dao.PopupDAO;
import www.ksee.kr.dao.ReplyDAO;
import www.ksee.kr.dao.SymposiumDetailDAO;
import www.ksee.kr.dao.TokenDAO;
import www.ksee.kr.dao.UserDAO;
import www.ksee.kr.service.EmailResultService;
import www.ksee.kr.service.PopupService;
import www.ksee.kr.service.ReplyService;
import www.ksee.kr.service.SymposiumDetailService;
import www.ksee.kr.service.TokenService;
import www.ksee.kr.service.UserService;
import www.ksee.kr.vo.EmailResult;
import www.ksee.kr.vo.EmailToken;
import www.ksee.kr.vo.MemberMail;
import www.ksee.kr.vo.Menus;
import www.ksee.kr.vo.Popup;
import www.ksee.kr.vo.Reply;
import www.ksee.kr.vo.SymposiumDetail;
import www.ksee.kr.vo.UserVO;

public class WorkflowTest {
	@EnableTransactionManagement(proxyTargetClass = true)
	static class Transactions {}

	private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
	private JdbcTemplate db;
	private UserService users;
	private TokenService tokens;

	@Before
	public void setUp() throws Exception {
		JdbcDataSource source = new JdbcDataSource();
		source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
		db = new JdbcTemplate(source);
		db.execute("CREATE TABLE roles (id INT PRIMARY KEY, role_name VARCHAR(50), role_name_kr VARCHAR(50))");
		db.execute("CREATE TABLE users (id INT PRIMARY KEY, username VARCHAR(80), login VARCHAR(60),"
				+ " password VARCHAR(150), user_role INT, email VARCHAR(60), domain VARCHAR(60), mdate TIMESTAMP)");
		db.update("INSERT INTO users VALUES (7,?, 'test', NULL, 2, 'test', 'example.invalid', CURRENT_TIMESTAMP)", "O'Neil");
		db.execute("CREATE TABLE Tokens (id INT AUTO_INCREMENT PRIMARY KEY, userId INT, token VARCHAR(80),"
				+ " isPwd INT, registDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
		db.execute("CREATE TABLE PhotoInfo (id INT PRIMARY KEY, boardId INT, uploader INT, symposiumDetailId INT, url VARCHAR(60))");
		db.execute("INSERT INTO PhotoInfo VALUES (1,NULL,7,12,'one'),(2,NULL,7,NULL,'two'),(3,NULL,7,13,'three')");
		AppConfig config = new AppConfig() {
			@Override public DataSource getDataSource() { return source; }
		};
		context.getBeanFactory().registerSingleton("transactionManager", config.transactionManager());
		context.getBeanFactory().registerSingleton("sqlSession", config.sqlSession(config.sqlSessionFactory(context)));
		context.getBeanFactory().registerSingleton("passwordEncoder", new BCryptPasswordEncoder());
		context.register(Transactions.class, UserService.class, UserDAO.class, TokenService.class, TokenDAO.class,
				EmailResultService.class, EmailResultDAO.class, PopupService.class, PopupDAO.class,
				SymposiumDetailService.class, SymposiumDetailDAO.class, ReplyDAO.class, ReplyService.class);
		context.refresh();
		users = context.getBean(UserService.class);
		tokens = context.getBean(TokenService.class);
	}

	@After
	public void close() {
		context.close();
		if (db != null) db.execute("SHUTDOWN");
	}

	@Test
	public void passwordChangesOnlyOnceAndExpiresOlderLinks() {
		db.execute("INSERT INTO Tokens(userId, token, isPwd) VALUES (7,'a',1),(7,'b',1),(7,'mail',0),(9,'other',1)");
		assertFalse(tokens.validResetLink(EmailToken.newInstance(7, "mail")));
		assertFalse(tokens.validResetLink(EmailToken.newInstance(7, "missing")));
		assertEquals(1, tokens.resetPassword(7, "a", "new-user-password"));
		assertEquals(0, tokens.resetPassword(7, "a", "another-password"));
		assertEquals(0, tokens.resetPassword(7, "b", "another-password"));
		assertEquals(Integer.valueOf(2), db.queryForObject("SELECT COUNT(*) FROM Tokens", Integer.class));
		assertTrue(users.isPasswordValid(users.selectOne(UserVO.newInstanse(7)), "new-user-password"));
	}

	@Test
	public void failedResetEmailCannotReportSuccessOrLeaveAnUnusedLink() {
		MemberController member = new MemberController() {
			@Override void sendResetLink(EmailToken token, String url, String subject, UserVO user, Locale locale)
					throws IOException { throw new IOException("Simulated failure"); }
		};
		member.messageSource = new AppConfig().messageSource();
		member.tokenService = tokens;
		member.userService = users;
		UserVO user = new UserVO();
		user.setLogin("test");
		user.setEmail("test@example.invalid");
		JSONObject response = new JSONObject(member.sendEmailForFindPwd(user, new MockHttpServletRequest(), Locale.US));
		assertEquals(0, response.getInt("result"));
		assertTrue(response.getString("msg").contains("could not send"));
		assertEquals(Integer.valueOf(0), db.queryForObject("SELECT COUNT(*) FROM Tokens", Integer.class));
	}

	@Test
	public void editsAreAtomicAndLastPhotoCanBeUnlinked() {
		db.execute("CREATE TABLE SymposiumDetail(id INT PRIMARY KEY, content VARCHAR(200))");
		db.execute("INSERT INTO SymposiumDetail VALUES(12,'Before')");
		SymposiumDetailService service = context.getBean(SymposiumDetailService.class);
		SymposiumDetail detail = new SymposiumDetail();
		detail.setId(12);
		detail.setWriter(7);
		detail.setContent("Author's event");
		try {
			service.save(detail, Collections.singleton(3), Collections.singleton(1));
			fail("The other conference's photo should remain linked");
		} catch (IllegalStateException expected) {
			assertEquals("Before", db.queryForObject("SELECT content FROM SymposiumDetail", String.class));
			assertEquals(1, service.selectPhotos(detail).get(0).getId());
		}
		assertEquals(1, service.save(detail, Collections.singleton(2), Collections.singleton(1)));
		assertEquals(2, service.selectPhotos(detail).get(0).getId());
		assertEquals(1, service.save(detail, Collections.emptySet(), Collections.singleton(2)));
		assertTrue(service.selectPhotos(detail).isEmpty());
		assertEquals(Integer.valueOf(3), db.queryForObject("SELECT COUNT(*) FROM PhotoInfo", Integer.class));
	}

	@Test
	public void popupLanguageChangePreservesOrderAndQuotes() {
		db.execute("CREATE TABLE popup (id INT AUTO_INCREMENT PRIMARY KEY, popupTitle VARCHAR(120), startDate VARCHAR(10),"
				+ "finishDate VARCHAR(10), link VARCHAR(120), wdate TIMESTAMP, mdate TIMESTAMP, fileId INT, enFileId INT, porder INT)");
		Popup popup = new Popup();
		popup.setPopupTitle("Today's & tomorrow's");
		popup.setFileId(1);
		popup.setEnFileId(1);
		popup.setStartDate("2026-01-01");
		popup.setFinishDate("2026-12-31");
		PopupService service = context.getBean(PopupService.class);
		assertEquals(1, service.insert(popup));
		popup.setEnFileId(2);
		assertEquals(1, service.update(popup));
		assertEquals(1, service.select(new Popup()).get(0).getPorder());
		popup.setLang("en");
		assertEquals("two", service.selectOne(popup).getUrl());
		popup.setLang("ko");
		assertEquals("one", service.selectOne(popup).getUrl());
	}

	@Test
	public void selectedMailHasReceiptsAndIgnoresEmptyRecipients() throws Exception {
		db.execute("CREATE TABLE EmailResult (id INT AUTO_INCREMENT PRIMARY KEY, receiver VARCHAR(100),"
				+ " response INT, title VARCHAR(100), wdate TIMESTAMP)");
		AdminMembersController controller = new AdminMembersController() {
			@Override JSONObject deliver(MemberMail mail) {
				assertEquals("test@example.invalid", mail.getReceiver());
				assertEquals(0, mail.getReceivers().length);
				return new JSONObject().put("code", 202);
			}
		};
		controller.emailService = context.getBean(EmailResultService.class);
		controller.userService = users;
		String empty = controller.postMailWrite(new Integer[]{0}, Optional.empty(), Optional.empty(), Optional.empty());
		assertEquals(0, new JSONObject(empty).getJSONObject("result").getInt("code"));
		String receipt = controller.postMailWrite(new Integer[]{7,7}, Optional.of("Member's notice"), Optional.empty(), Optional.empty());
		assertEquals(202, new JSONObject(receipt).getJSONObject("result").getInt("code"));
		EmailResult page = new EmailResult();
		ModelAndView view = controller.getSentList(new ModelAndView(), page);
		assertEquals(1, ((List<?>) view.getModel().get("list")).size());
		assertEquals(1, page.getTotalCount());
		EmailResult row = (EmailResult) controller.getSentDetail(new ModelAndView(), 1).getModel().get("sent");
		assertEquals("Member's notice", row.getTitle());
		assertEquals("1명", row.getReceiver());
		assertEquals(202, row.getResponse());
	}

	@Test
	public void memberSearchAndReplyEditsPreserveApostrophes() {
		UserVO user = new UserVO();
		user.setSortBy("mdate");
		user.setQuery("O'Neil");
		user.setTotalCount(users.count(user));
		assertEquals(1, user.getTotalCount());
		assertEquals(7, users.search(user).get(0).getId());
		db.execute("CREATE TABLE Reply (id INT AUTO_INCREMENT PRIMARY KEY, parent INT, writer INT, boardId INT, content VARCHAR(200))");
		ReplyService replies = context.getBean(ReplyService.class);
		Reply reply = new Reply();
		reply.setBoardId(274);
		reply.setWriter(7);
		reply.setContent("Member's question");
		assertEquals(1, replies.insert(reply));
		reply.setContent("Member's update");
		assertEquals(1, replies.update(reply));
		assertEquals(reply.getContent(), db.queryForObject("SELECT content FROM Reply", String.class));
		assertEquals(1, replies.delete(reply));
	}

	@Test
	public void memberProfileSavesCategoryWithoutChangingAdministratorOrPassword() {
		MemberController member = new MemberController() {
			@Override protected UserVO getUser() { return users.selectOne(UserVO.newInstanse(7)); }
		};
		member.userService = users;
		UserVO input = new UserVO();
		input.setUser_role(UserVO.ROLE_COMPANY);
		input.setPassword("not-a-password-form");
		assertEquals(1, new JSONObject(member.postEditInfo(input)).getInt("result"));
		assertEquals(UserVO.ROLE_COMPANY, users.selectOne(UserVO.newInstanse(7)).getUser_role());
		assertNull(users.selectOne(UserVO.newInstanse(7)).getPassword());
		db.execute("UPDATE users SET user_role=1 WHERE id=7");
		input.setUser_role(UserVO.ROLE_STUDENT);
		member.postEditInfo(input);
		assertEquals(UserVO.ROLE_ADMIN, users.selectOne(UserVO.newInstanse(7)).getUser_role());
	}

	@Test
	public void registrationConfirmationIsShownAfterAutomaticLogin() {
		MemberController member = new MemberController() {
			@Override protected boolean isLoginedUser(HttpServletRequest request) { return true; }
			@Override protected Menus getCurMenus(String url) { return new Menus(); }
		};
		ModelAndView complete = member.getSignupView(new ModelAndView(), new MockHttpServletRequest(), Optional.of("complete"));
		assertEquals("/member/signup", complete.getViewName());
		assertEquals("complete", complete.getModel().get("afterSignup"));
		assertEquals("redirect:/", member.getSignupView(new ModelAndView(), new MockHttpServletRequest(),
				Optional.empty()).getViewName());
	}

	@Test
	public void expiredLinksLeaveTheAccountUnchanged() {
		db.execute("INSERT INTO Tokens(userId, token, isPwd, registDate) VALUES (7,'past',1,'2001-01-01')");
		assertEquals(0, tokens.resetPassword(7, "past", "ignored-change"));
		assertNull(users.selectOne(UserVO.newInstanse(7)).getPassword());
	}

	@Test
	public void emptyMailSelectionNeverLoadsAllMembers() {
		AdminMembersController admin = new AdminMembersController();
		admin.userService = users;
		ModelAndView result = admin.getMailWriteView(new ModelAndView(), Optional.of(new Integer[0]));
		assertTrue(((List<?>)result.getModel().get("list")).isEmpty());
	}

	@Test
	public void popupInsertionStopsBeforeSavingWhenAdminSessionHasEnded() {
		PopupController controller = new PopupController();
		assertEquals(-1, new JSONObject(controller.insert(new Popup(), new MockHttpServletRequest())).getInt("result"));
	}
}
