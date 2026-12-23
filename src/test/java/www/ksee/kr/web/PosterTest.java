package www.ksee.kr.web;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;
import javax.sql.DataSource;

import org.h2.jdbcx.JdbcDataSource;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import www.ksee.kr.AppConfig;
import www.ksee.kr.dao.SymposiumDAO;
import www.ksee.kr.service.SymposiumService;
import www.ksee.kr.util.FileUtil;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.SymposiumPoster;

public class PosterTest {
	@EnableTransactionManagement(proxyTargetClass = true)
	static class Transactions {}

	private final TemporaryFolder temporary = new TemporaryFolder();
	private final String workingDirectory = System.getProperty("user.dir");
	private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
	private JdbcTemplate db;
	private SymposiumService events;
	private MockMvc mvc;

	@Before
	public void setUp() throws Exception {
		// Run the production script itself, so the table and mapper cannot drift apart.
		String script = new String(Files.readAllBytes(Paths.get("ops/symposium/symposium-poster.sql")), StandardCharsets.UTF_8);
		temporary.create();
		System.setProperty("user.dir", temporary.getRoot().getAbsolutePath());
		JdbcDataSource source = new JdbcDataSource();
		source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
		db = new JdbcTemplate(source);
		db.execute("CREATE TABLE Symposium (id INT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(100), place VARCHAR(100),"
				+ " title_en VARCHAR(100), place_en VARCHAR(100), startDate DATE, finishDate DATE,"
				+ " applyStart DATE, applyFinish DATE, sympType INT, viewCnt INT DEFAULT 0)");
		db.execute("INSERT INTO Symposium(id, title, sympType) VALUES (45, 'Winter', 1), (46, 'Other', 1)");
		ResourceDatabasePopulator sql = new ResourceDatabasePopulator(
				new ByteArrayResource(script.getBytes(StandardCharsets.UTF_8)));
		sql.setSqlScriptEncoding("UTF-8");
		sql.execute(source);
		sql.execute(source); // Safe to repeat.

		AppConfig config = new AppConfig() {
			@Override public DataSource getDataSource() { return source; }
		};
		context.getBeanFactory().registerSingleton("registrationClock", config.registrationClock());
		context.getBeanFactory().registerSingleton("transactionManager", config.transactionManager());
		context.getBeanFactory().registerSingleton("sqlSession", config.sqlSession(config.sqlSessionFactory(context)));
		context.register(Transactions.class, SymposiumDAO.class, SymposiumService.class);
		context.refresh();
		events = context.getBean(SymposiumService.class);
		AdminDomesticController admin = new AdminDomesticController();
		admin.sympService = events;
		mvc = MockMvcBuilders.standaloneSetup(admin, new PosterController()).build();
	}

	@After
	public void close() {
		System.setProperty("user.dir", workingDirectory);
		temporary.delete();
		context.close();
		if (db != null) db.execute("SHUTDOWN");
	}

	private static byte[] png(int width, int height) throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
		return out.toByteArray();
	}

	private JSONObject upload(byte[] bytes) throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "poster.png", "image/png", bytes);
		return new JSONObject(mvc.perform(multipart("/admin/symposium/poster").file(file))
				.andReturn().getResponse().getContentAsString());
	}

	private MockHttpServletRequestBuilder edit() {
		return post("/admin/symposium/update/45").param("title", "Edited").param("place", "Jeju")
				.param("startDate", "2027-02-18").param("finishDate", "2027-02-20")
				.param("applyStart", "2026-12-16").param("applyFinish", "2027-01-31");
	}

	private JSONObject submit(MockHttpServletRequestBuilder request) throws Exception {
		return new JSONObject(mvc.perform(request).andReturn().getResponse().getContentAsString());
	}

	private List<String> names(int id) {
		return events.selectPosters(id).stream().map(SymposiumPoster::getName).collect(Collectors.toList());
	}

	@Test
	public void uploadIsScaledAndServedWithoutTransparency() throws Exception {
		JSONObject json = upload(png(3000, 4200));
		assertEquals(1, json.getInt("result"));
		for (int size : new int[]{1120, 2240}) {
			MockHttpServletResponse image = mvc.perform(get("/symposium/poster/" + size + "/" + json.getString("name")))
					.andReturn().getResponse();
			assertEquals(200, image.getStatus());
			assertEquals("image/jpeg", image.getContentType());
			assertTrue(image.getHeader("Cache-Control").contains("immutable"));
			BufferedImage stored = ImageIO.read(new ByteArrayInputStream(image.getContentAsByteArray()));
			assertEquals(size, stored.getWidth());
			assertEquals(size * 7 / 5, stored.getHeight());
			assertEquals(0xFFFFFFFF, stored.getRGB(10, 10));
		}
	}

	@Test
	public void smallImagesAreNotEnlargedAndInvalidFilesAreRejected() throws Exception {
		JSONObject json = upload(png(600, 800));
		assertEquals(1, submit(edit().param("postersSubmitted", "true")
				.param("posters[0].name", json.getString("name"))).getInt("result"));
		SymposiumPoster poster = events.selectPosters(45).get(0);
		assertEquals(600, poster.getWidth());
		assertEquals(600, poster.getSmallWidth());
		assertEquals(800, poster.getHeight());
		int before = new File(new FileUtil().makeUserPath()).list().length;
		assertEquals(0, upload("not an image".getBytes()).getInt("result"));
		assertEquals(before, new File(new FileUtil().makeUserPath()).list().length);
	}

	@Test
	public void posterCanBeReplacedReorderedAndRemoved() throws Exception {
		List<String> seeded = names(45);
		assertEquals(3, seeded.size());
		String added = upload(png(2240, 3168)).getString("name");
		// Replace the program, then move lodging first and drop the cover.
		assertEquals(1, submit(edit().param("postersSubmitted", "true")
				.param("posters[0].name", seeded.get(2)).param("posters[0].description", "숙박, 교통")
				.param("posters[1].name", added).param("posters[1].width", "9")
				.param("posters[1].description_en", " Program ")).getInt("result"));
		List<SymposiumPoster> saved = events.selectPosters(45);
		assertEquals(2, saved.size());
		assertEquals(seeded.get(2), saved.get(0).getName());
		assertEquals("숙박, 교통", saved.get(0).getDescription());
		assertEquals(3168, saved.get(0).getHeight());
		assertEquals(added, saved.get(1).getName());
		assertEquals(2240, saved.get(1).getWidth());
		assertEquals("Program", saved.get(1).getDescription_en());

		assertEquals(1, submit(edit().param("postersSubmitted", "true")).getInt("result"));
		assertTrue(names(45).isEmpty());
	}

	@Test
	public void unknownImageLeavesEventAndPostersUnchanged() throws Exception {
		List<String> before = names(45);
		for (String name : new String[]{UUID.randomUUID() + ".jpg", "../../ROOT.war", ""}) {
			JSONObject json = submit(edit().param("postersSubmitted", "true")
					.param("posters[0].name", before.get(0)).param("posters[1].name", name));
			assertEquals(0, json.getInt("result"));
			assertTrue(json.has("msg"));
		}
		assertEquals(before, names(45));
		assertEquals("Winter", db.queryForObject("SELECT title FROM Symposium WHERE id=45", String.class));
		assertEquals(404, mvc.perform(get("/symposium/poster/1120/..%5Cdb.properties")).andReturn().getResponse().getStatus());
		assertEquals(404, mvc.perform(get("/symposium/poster/99/" + before.get(0))).andReturn().getResponse().getStatus());
	}

	@Test
	public void requestWithoutPosterSectionKeepsPostersAndNewEventCanHaveThem() throws Exception {
		assertEquals(1, submit(edit()).getInt("result"));
		assertEquals(3, names(45).size());
		String name = upload(png(1200, 1600)).getString("name");
		int id = submit(post("/admin/domestic/write").param("title", "New").param("place", "Seoul")
				.param("startDate", "2027-08-01").param("finishDate", "2027-08-02")
				.param("applyStart", "2027-06-01").param("applyFinish", "2027-07-01")
				.param("postersSubmitted", "true").param("posters[0].name", name)).getInt("result");
		assertEquals(1, names(id).size());
		Symposium event = new Symposium();
		event.setId(id);
		assertEquals(1, events.delete(event));
		assertTrue(names(id).isEmpty());
		assertEquals(3, names(45).size());
	}
}
