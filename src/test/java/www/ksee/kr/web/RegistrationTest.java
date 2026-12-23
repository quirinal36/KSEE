package www.ksee.kr.web;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.apache.poi.poifs.crypt.Decryptor;
import org.apache.poi.poifs.crypt.EncryptionInfo;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.h2.jdbcx.JdbcDataSource;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import www.ksee.kr.AppConfig;
import www.ksee.kr.dao.ApplyDAO;
import www.ksee.kr.dao.FileInfoDAO;
import www.ksee.kr.dao.SymposiumDAO;
import www.ksee.kr.service.ApplyService;
import www.ksee.kr.service.FileInfoService;
import www.ksee.kr.service.SymposiumService;
import www.ksee.kr.vo.ApplyVO;
import www.ksee.kr.vo.Menus;
import www.ksee.kr.vo.RegistrationStatus;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.UserVO;

/** Real application mappers and transactions, isolated from the configured MySQL database. */
public class RegistrationTest {
	@EnableTransactionManagement(proxyTargetClass = true)
	static class Transactions {}

	private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
	private final MockHttpSession session = new MockHttpSession();
	private MockMvc mvc;
	private JdbcTemplate db;
	private SymposiumService events;
	private ApplyService applications;
	private Symposium event;
	private AppConfig config;

	@Before
	public void setUp() throws Exception {
		JdbcDataSource source = new JdbcDataSource();
		source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=LEVEL");
		db = new JdbcTemplate(source);
		db.execute("CREATE TABLE Symposium (id INT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(100), place VARCHAR(100),"
				+ " title_en VARCHAR(100), place_en VARCHAR(100), startDate DATE, finishDate DATE,"
				+ " applyStart DATE, applyFinish DATE, sympType INT, viewCnt INT DEFAULT 0)");
		db.execute("CREATE TABLE Apply (id INT AUTO_INCREMENT PRIMARY KEY, sympId INT, memberType INT, isSpeaker INT,"
				+ " national INT, username VARCHAR(80), classification VARCHAR(80), level VARCHAR(80),"
				+ " telephone VARCHAR(40), email VARCHAR(80), domain VARCHAR(80), fileId INT, nationalCustom VARCHAR(80),"
				+ " status INT DEFAULT 1)");
		db.execute("CREATE TABLE FileInfo (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100), boardId INT, uploader INT,"
				+ " newFilename VARCHAR(100), url VARCHAR(100), size INT, contentType VARCHAR(100))");
		db.execute("CREATE TABLE Board (id INT PRIMARY KEY)");
		db.execute("CREATE TABLE page_content (page_key VARCHAR(40), view_type VARCHAR(10), file_id INT, file_type VARCHAR(10))");
		config = new AppConfig() {
			@Override public DataSource getDataSource() { return source; }
		};
		Clock clock = Clock.fixed(Instant.parse("2026-12-15T15:00:00Z"), config.registrationClock().getZone());
		context.getBeanFactory().registerSingleton("registrationClock", clock);
		context.getBeanFactory().registerSingleton("transactionManager", config.transactionManager());
		context.getBeanFactory().registerSingleton("sqlSession", config.sqlSession(config.sqlSessionFactory(context)));
		context.register(Transactions.class, SymposiumDAO.class, ApplyDAO.class, SymposiumService.class, ApplyService.class,
				FileInfoDAO.class, FileInfoService.class);
		context.refresh();
		events = context.getBean(SymposiumService.class);
		applications = context.getBean(ApplyService.class);

		SymposiumController registration = new SymposiumController() {
			@Override protected UserVO getUser() { return null; }
			@Override protected Menus getCurMenus(String path) { return null; }
		};
		ApplyController lookup = new ApplyController() {
			@Override protected Menus getCurMenus(String path) { return null; }
		};
		AdminDomesticController admin = new AdminDomesticController();
		FileController files = new FileController();
		files.fileInfoService = context.getBean(FileInfoService.class);
		for (KseeController controller : Arrays.asList(registration, lookup, admin, files)) {
			controller.sympService = events;
			controller.applyService = applications;
			controller.messageSource = config.messageSource();
		}
		mvc = MockMvcBuilders.standaloneSetup(registration, lookup, admin, files)
				.setViewResolvers(config.viewResolver()).build();
		event = new Symposium();
		event.setTitle("Winter's symposium");
		event.setPlace("Seoul");
		event.setStartDate("2027-01-15");
		event.setFinishDate("2027-01-16");
		event.setApplyStart("2026-12-16");
		event.setApplyFinish("2026-12-18");
		assertTrue(new JSONObject(admin.writeSave(event, "domestic")).getInt("result") > 0);
	}

	@After
	public void close() {
		context.close();
		db.execute("SHUTDOWN");
	}

	private RegistrationStatus at(String instant) {
		Clock clock = Clock.fixed(Instant.parse(instant), config.registrationClock().getZone());
		return RegistrationStatus.on(event, LocalDate.now(clock));
	}

	@Test
	public void koreanCalendarDaysIncludeBothEnds() {
		assertEquals(RegistrationStatus.UPCOMING, at("2026-12-15T14:59:59Z"));
		assertEquals(RegistrationStatus.OPEN, at("2026-12-15T15:00:00Z"));
		assertEquals(RegistrationStatus.OPEN, at("2026-12-18T14:59:59Z"));
		assertEquals(RegistrationStatus.CLOSED, at("2026-12-18T15:00:00Z"));
	}

	@Test
	public void invalidDatesAreRejectedAndMissingEventsNeverOpen() throws Exception {
		event.setApplyFinish("2026-12-15");
		assertEquals(0, events.update(event));
		assertEquals(RegistrationStatus.UNAVAILABLE, at("2026-12-15T15:00:00Z"));
		event.setApplyStart("2026-02-30");
		assertEquals(0, events.insert(event));
		event.setApplyStart(null);
		assertEquals(RegistrationStatus.UNAVAILABLE, at("2026-12-15T15:00:00Z"));
		assertEquals(RegistrationStatus.OPEN, events.selectOne(event).getRegistrationStatus());
		assertEquals(404, mvc.perform(get("/symposium/apply/9999")).andReturn().getResponse().getStatus());
	}

	private Symposium form() throws Exception {
		MvcResult page = mvc.perform(get("/symposium/apply/" + event.getId()).session(session)).andReturn();
		assertEquals(200, page.getResponse().getStatus());
		return (Symposium) page.getModelAndView().getModel().get("symposium");
	}

	private JSONObject submit() throws Exception {
		return submit(session, "Test", 2, "");
	}

	private JSONObject submit(MockHttpSession session, String name, int speaker, Object file) throws Exception {
		MvcResult response = mvc.perform(post("/symposium/apply").session(session).locale(Locale.KOREA)
				.param("applyCsrf", (String) session.getAttribute("applyCsrf"))
				.param("sympId", String.valueOf(event.getId())).param("username", name).param("files", String.valueOf(file))
				.param("telephone", "01000000000").param("memberType", "2").param("isSpeaker", String.valueOf(speaker))
				.param("national", "1").param("classification", "Lab").param("level", "Student")
				.param("email", "test").param("domain", "example.org")).andReturn();
		assertEquals(200, response.getResponse().getStatus());
		return new JSONObject(response.getResponse().getContentAsString());
	}

	@Test
	public void listFormSaveLookupAndEditWorkWithoutPaymentTables() throws Exception {
		MvcResult list = mvc.perform(get("/symposium/domestic")).andReturn();
		Symposium featured = (Symposium) list.getModelAndView().getModel().get("featured");
		assertEquals(event.getTitle(), featured.getTitle());
		assertEquals(RegistrationStatus.OPEN, form().getRegistrationStatus());
		assertEquals(1, submit().getInt("result"));
		JSONObject duplicate = submit();
		assertEquals(0, duplicate.getInt("result"));
		assertTrue(duplicate.getString("msg").contains("이미"));
		assertEquals(Integer.valueOf(1), db.queryForObject("SELECT COUNT(*) FROM Apply", Integer.class));
		String token = (String) session.getAttribute("applyCsrf");
		session.removeAttribute("verifiedApplyId");
		MvcResult found = mvc.perform(post("/symposium/apply/search").session(session)
				.param("applyCsrf", token).param("sympId", String.valueOf(event.getId()))
				.param("username", "Test").param("telephone", "01000000000")).andReturn();
		int id = new JSONObject(found.getResponse().getContentAsString()).getInt("applyId");
		MvcResult edited = mvc.perform(post("/symposium/apply/edit").session(session)
				.param("applyCsrf", token).param("id", String.valueOf(id)).param("sympId", "999")
				.param("username", "Changed").param("telephone", "01000000000")).andReturn();
		assertEquals(1, new JSONObject(edited.getResponse().getContentAsString()).getInt("result"));
		assertEquals("Changed", db.queryForObject("SELECT username FROM Apply WHERE sympId=?", String.class, event.getId()));
	}

	@Test
	public void staleFormsCannotSubmitBeforeOpeningAfterClosingOrWithoutDates() throws Exception {
		form();
		event.setApplyStart("2026-12-17");
		assertEquals(1, events.update(event));
		assertEquals(RegistrationStatus.UPCOMING, form().getRegistrationStatus());
		assertEquals(0, submit().getInt("result"));
		event.setApplyStart("2026-12-10");
		event.setApplyFinish("2026-12-15");
		assertEquals(1, events.update(event));
		assertEquals(RegistrationStatus.CLOSED, form().getRegistrationStatus());
		assertEquals(0, submit().getInt("result"));
		db.update("UPDATE Symposium SET applyFinish=NULL");
		assertEquals(RegistrationStatus.UNAVAILABLE, form().getRegistrationStatus());
		assertEquals(0, submit().getInt("result"));
		assertEquals(Integer.valueOf(0), db.queryForObject("SELECT COUNT(*) FROM Apply", Integer.class));
	}

	@Test
	public void adminCanScheduleOneDayAndCannotReverseTheRange() throws Exception {
		MvcResult saved = mvc.perform(post("/admin/international/write")
				.param("title", "Winter").param("place", "Seoul")
				.param("startDate", "2027-01-15").param("finishDate", "2027-01-16")
				.param("applyStart", "2026-12-16").param("applyFinish", "2026-12-16")).andReturn();
		int id = new JSONObject(saved.getResponse().getContentAsString()).getInt("result");
		Symposium query = new Symposium();
		query.setId(id);
		assertEquals(Symposium.SYMP_TYPE_INTERNATIONAL, events.selectOne(query).getSympType());
		assertEquals(RegistrationStatus.OPEN, events.selectOne(query).getRegistrationStatus());
		MvcResult invalid = mvc.perform(post("/admin/symposium/update/" + id)
				.param("startDate", "2027-01-15").param("finishDate", "2027-01-16")
				.param("applyStart", "2026-12-16").param("applyFinish", "2026-12-15")).andReturn();
		assertEquals(0, new JSONObject(invalid.getResponse().getContentAsString()).getInt("result"));
		assertEquals("2026-12-16", events.selectOne(query).getApplyFinish());
	}

	@Test
	public void adminExportContainsOnlyRegistrationColumns() throws Exception {
		form();
		assertEquals(1, submit().getInt("result"));
		String listUrl = "/admin/apply/list/" + event.getId();
		MvcResult list = mvc.perform(get(listUrl).session(session)).andReturn();
		assertEquals(1, ((java.util.List<?>) list.getModelAndView().getModel().get("applyList")).size());
		MvcResult download = mvc.perform(post(listUrl + "/excel").session(session)
				.param("applyCsrf", (String) session.getAttribute("applyCsrf"))
				.param("exportPassword", "test-only-password")).andReturn();
		assertEquals(200, download.getResponse().getStatus());
		byte[] bytes = download.getResponse().getContentAsByteArray();
		try (POIFSFileSystem fs = new POIFSFileSystem(new ByteArrayInputStream(bytes))) {
			Decryptor decryptor = Decryptor.getInstance(new EncryptionInfo(fs));
			assertTrue(decryptor.verifyPassword("test-only-password"));
			try (InputStream input = decryptor.getDataStream(fs); XSSFWorkbook book = new XSSFWorkbook(input)) {
				assertEquals(9, book.getSheetAt(0).getRow(1).getLastCellNum());
				assertEquals("이메일 주소", book.getSheetAt(0).getRow(1).getCell(8).getStringCellValue());
				assertEquals("test@example.org", book.getSheetAt(0).getRow(2).getCell(8).getStringCellValue());
			}
		}
	}

	@Test
	public void bannersPreferOpenThenNearestUpcomingAndSkipClosedEvents() {
		Symposium upcoming = new Symposium();
		upcoming.setApplyStart("2026-12-17");
		upcoming.setApplyFinish("2026-12-19");
		upcoming.setRegistrationStatus(RegistrationStatus.UPCOMING);
		Symposium next = new Symposium();
		next.setApplyStart("2026-12-18");
		next.setApplyFinish("2026-12-20");
		next.setRegistrationStatus(RegistrationStatus.UPCOMING);
		Symposium open = events.selectOne(event);
		assertSame(open, events.featured(Arrays.asList(next, upcoming, open)));
		open.setRegistrationStatus(RegistrationStatus.CLOSED);
		assertSame(upcoming, events.featured(Arrays.asList(next, upcoming, open)));
		assertNull(events.featured(Arrays.asList(open)));
	}

	@Test
	public void registrationMessagesExistInBothLanguages() {
		for (Locale locale : Arrays.asList(Locale.KOREA, Locale.US)) {
			String message = config.messageSource().getMessage("symposium.apply.msg.ready",
					new Object[] { event.getApplyStart() }, locale);
			assertTrue(message.contains(event.getApplyStart()));
			assertTrue(message.contains(locale.equals(Locale.KOREA) ? "00시" : "00:00"));
			for (String key : Arrays.asList("open", "upcoming", "closed", "unavailable", "period", "timezone",
					"msg.expired", "msg.unavailable", "msg.notOpen", "msg.failed")) {
				assertFalse(config.messageSource().getMessage("symposium.apply." + key, null, locale).isEmpty());
			}
		}
	}

	@Test
	public void simultaneousSubmissionsCreateOneApplication() throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		Callable<Integer> register = () -> {
			ApplyVO input = new ApplyVO();
			input.setSympId(event.getId());
			input.setUsername("Concurrent");
			input.setTelephone("01000000000");
			start.await();
			try { return applications.insert(input); }
			catch (DuplicateKeyException duplicate) { return 0; }
		};
		try {
			Future<Integer> first = pool.submit(register);
			Future<Integer> second = pool.submit(register);
			start.countDown();
			assertEquals(1, first.get(5, TimeUnit.SECONDS) + second.get(5, TimeUnit.SECONDS));
			assertEquals(Integer.valueOf(1), db.queryForObject("SELECT COUNT(*) FROM Apply", Integer.class));
		} finally {
			pool.shutdownNow();
		}
	}

	private MockHttpSession visitor() throws Exception {
		MockHttpSession visitor = new MockHttpSession();
		mvc.perform(get("/symposium/apply/" + event.getId()).session(visitor));
		return visitor;
	}

	private int upload(MockHttpSession visitor) throws Exception {
		MockMultipartFile file = new MockMultipartFile("files[]", "abstract.docx", "text/plain", new byte[]{1, 2, 3});
		return new JSONObject(mvc.perform(multipart("/upload/file").file(file).session(visitor))
				.andReturn().getResponse().getContentAsString()).getJSONObject("file").getInt("id");
	}

	private int download(MockHttpSession visitor, int file) throws Exception {
		return mvc.perform(get("/upload/get/" + file).session(visitor)).andReturn().getResponse().getStatus();
	}

	private JSONObject edit(MockHttpSession visitor, int file) throws Exception {
		return new JSONObject(mvc.perform(post("/symposium/apply/edit").session(visitor)
				.param("applyCsrf", (String) visitor.getAttribute("applyCsrf"))
				.param("id", String.valueOf(visitor.getAttribute("verifiedApplyId"))).param("isSpeaker", "1")
				.param("username", "Editor").param("telephone", "01000000000").param("fileId", String.valueOf(file)))
				.andReturn().getResponse().getContentAsString());
	}

	@Test
	public void abstractsAreOnlyAvailableToTheirApplicantAndAdministrators() throws Exception {
		String workingDirectory = System.getProperty("user.dir");
		TemporaryFolder temporary = new TemporaryFolder();
		temporary.create();
		System.setProperty("user.dir", temporary.getRoot().getAbsolutePath());
		try {
			MockHttpSession owner = visitor(), other = visitor();
			int mine = upload(owner), theirs = upload(other);
			assertEquals(1, submit(owner, "Owner", 1, mine).getInt("result"));
			assertEquals(200, download(owner, mine));
			assertEquals(403, download(other, mine));
			assertEquals(403, download(new MockHttpSession(), mine));
			assertEquals(200, mvc.perform(get("/upload/get/" + mine).with(request -> {
				request.addUserRole("ADMIN");
				return request;
			})).andReturn().getResponse().getStatus());

			// Another application must not become a way to read the file.
			assertEquals(0, submit(other, "Other", 1, mine).getInt("result"));
			assertEquals(1, submit(other, "Other", 1, theirs).getInt("result"));
			assertEquals(0, edit(other, mine).getInt("result"));
			assertEquals(403, download(other, mine));
			assertEquals(1, edit(other, theirs).getInt("result"));
			int replacement = upload(other);
			assertEquals(1, edit(other, replacement).getInt("result"));
			assertEquals(200, download(other, replacement));

			owner.setAttribute("verifiedApplyUntil", 0L);
			assertEquals(403, download(owner, mine));
			db.update("DELETE FROM Apply");
			assertEquals(403, download(other, replacement));
		} finally {
			System.setProperty("user.dir", workingDirectory);
			temporary.delete();
		}
	}

	@Test
	public void postAttachmentsAndPagePdfsStayPublic() throws Exception {
		db.execute("INSERT INTO Board VALUES (5)");
		db.execute("INSERT INTO FileInfo(id, name, boardId) VALUES (1,'post',5),(2,'deleted post',6),(3,'pdf',NULL),(4,'photo id',NULL)");
		db.execute("INSERT INTO page_content VALUES ('term','FILE',3,'PDF'),('greet','FILE',4,'IMAGE')");
		// Allowed requests reach the disk, where these files do not exist.
		assertEquals(404, download(new MockHttpSession(), 1));
		assertEquals(403, download(new MockHttpSession(), 2));
		assertEquals(404, download(new MockHttpSession(), 3));
		assertEquals(403, download(new MockHttpSession(), 4));
	}
}
