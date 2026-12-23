package www.ksee.kr.web;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.sql.DataSource;

import org.h2.jdbcx.JdbcDataSource;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import www.ksee.kr.AppConfig;
import www.ksee.kr.dao.BoardDAO;
import www.ksee.kr.dao.FileInfoDAO;
import www.ksee.kr.dao.PhotoInfoDAO;
import www.ksee.kr.service.BoardService;
import www.ksee.kr.service.FileInfoService;
import www.ksee.kr.service.PhotoInfoService;
import www.ksee.kr.util.FileUtil;
import www.ksee.kr.vo.Board;
import www.ksee.kr.vo.UserVO;

public class BoardEditTest {
	@EnableTransactionManagement(proxyTargetClass = true)
	static class Transactions {}

	private final TemporaryFolder temporary = new TemporaryFolder();
	private final String workingDirectory = System.getProperty("user.dir");
	private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
	private JdbcTemplate db;
	private BoardService boards;
	private MockMvc mvc;
	private File original, thumbnail;

	@Before
	public void setUp() throws Exception {
		temporary.create();
		System.setProperty("user.dir", temporary.getRoot().getAbsolutePath());
		String directory = new FileUtil().makeUserPath();
		original = new File(directory, "original.png");
		thumbnail = new File(directory, "thumbnail.png");
		assertTrue(original.createNewFile());
		assertTrue(thumbnail.createNewFile());

		JdbcDataSource source = new JdbcDataSource();
		source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
		db = new JdbcTemplate(source);
		db.execute("CREATE TABLE users (id INT PRIMARY KEY, username VARCHAR(100))");
		db.execute("CREATE TABLE Board (id INT AUTO_INCREMENT PRIMARY KEY, writer INT, title VARCHAR(100), title_en VARCHAR(100),"
				+ " content VARCHAR(500), viewCount INT)");
		db.execute("CREATE TABLE PhotoInfo (id INT AUTO_INCREMENT PRIMARY KEY, boardId INT, uploader INT,"
				+ " newFilename VARCHAR(100), thumbnailFilename VARCHAR(100), name VARCHAR(100), url VARCHAR(100),"
				+ " thumbnailUrl VARCHAR(100), size INT, thumbnailSize INT, contentType VARCHAR(100))");
		db.execute("CREATE TABLE FileInfo (id INT AUTO_INCREMENT PRIMARY KEY, boardId INT, uploader INT, newFilename VARCHAR(100))");
		db.execute("CREATE TABLE page_content (page_key VARCHAR(40), view_type VARCHAR(10), file_id INT, file_type VARCHAR(10))");
		db.execute("INSERT INTO Board VALUES (274, 7, 'Notice', '', 'Body', 42), (275, 8, 'Other', '', 'Body', 0)");
		db.execute("INSERT INTO PhotoInfo (id,boardId,uploader,newFilename,thumbnailFilename) VALUES"
				+ " (753,274,7,NULL,NULL), (754,274,7,'original.png','thumbnail.png'),"
				+ " (755,274,7,NULL,NULL), (756,NULL,7,NULL,NULL), (757,275,8,NULL,NULL), (758,NULL,8,NULL,NULL)");
		db.execute("INSERT INTO FileInfo VALUES (754,274,7,NULL), (759,0,7,NULL)");

		AppConfig config = new AppConfig() {
			@Override public DataSource getDataSource() { return source; }
		};
		context.getBeanFactory().registerSingleton("transactionManager", config.transactionManager());
		context.getBeanFactory().registerSingleton("sqlSession", config.sqlSession(config.sqlSessionFactory(context)));
		context.register(Transactions.class, BoardService.class, BoardDAO.class, PhotoInfoService.class,
				PhotoInfoDAO.class, FileInfoDAO.class, FileInfoService.class);
		context.refresh();
		boards = context.getBean(BoardService.class);
		BoardController controller = new BoardController() {
			@Override protected UserVO getUser() { return UserVO.newInstanse(7); }
		};
		controller.boardService = boards;
		FileController uploads = new FileController() {
			@Override protected UserVO getUser() { return UserVO.newInstanse(7); }
		};
		uploads.photoInfoService = context.getBean(PhotoInfoService.class);
		uploads.fileInfoService = context.getBean(FileInfoService.class);
		mvc = MockMvcBuilders.standaloneSetup(controller, uploads).build();
	}

	@After
	public void close() {
		System.setProperty("user.dir", workingDirectory);
		temporary.delete();
		context.close();
		if (db != null) db.execute("SHUTDOWN");
	}

	private MockHttpServletRequestBuilder edit(String id) {
		return post("/board/editBoard").param("id", id).param("title", "Notice")
				.param("title_en", "").param("content", "Body");
	}

	private int submit(MockHttpServletRequestBuilder request) throws Exception {
		return new JSONObject(mvc.perform(request).andReturn().getResponse().getContentAsString()).getInt("result");
	}

	private List<Integer> photos() {
		return db.queryForList("SELECT id FROM PhotoInfo WHERE boardId=274 ORDER BY id", Integer.class);
	}

	@Test
	public void uploadedImageCanReplaceAnExistingPhoto() throws Exception {
		ByteArrayOutputStream image = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(200, 160, BufferedImage.TYPE_INT_RGB), "png", image);
		MockMultipartFile upload = new MockMultipartFile("files[]", "poster.png", "image/png", image.toByteArray());
		String response = mvc.perform(multipart("/upload/image").file(upload).principal(() -> "author"))
				.andReturn().getResponse().getContentAsString();
		JSONObject photo = new JSONObject(response).getJSONObject("file");
		int id = photo.getInt("id");
		assertEquals(7, photo.getInt("uploader"));
		assertEquals(1, submit(edit("274").param("pictures", "753,755," + id).param("removedPictures", "754")));
		assertEquals(Arrays.asList(753, 755, id), photos());
		assertTrue(new File(original.getParentFile(), photo.getString("newFilename")).isFile());
		assertTrue(new File(original.getParentFile(), photo.getString("thumbnailFilename")).isFile());
	}

	@Test
	public void replacesPhotoWithoutDeletingFileWithSameId() throws Exception {
		boards.incrementViewCount(274);
		assertEquals(1, submit(edit("274").param("pictures", "753,755,756")
				.param("removedPictures", "754").param("files", "754")));
		assertEquals(Arrays.asList(753, 755, 756), photos());
		assertEquals(Integer.valueOf(274), db.queryForObject("SELECT boardId FROM FileInfo WHERE id=754", Integer.class));
		assertEquals(43, boards.selectOne(Board.newInstance(274)).getViewCount());
		assertFalse(original.exists());
		assertFalse(thumbnail.exists());
	}

	@Test
	public void removesAllPicturesAndPreservesUnrelatedBoard() throws Exception {
		assertEquals(1, submit(edit("274").param("pictures", "").param("removedPictures", "753", "754", "755", "757")));
		assertTrue(photos().isEmpty());
		assertEquals(Integer.valueOf(275), db.queryForObject("SELECT boardId FROM PhotoInfo WHERE id=757", Integer.class));
	}

	@Test
	public void missingPicturesAndFileRemovalLeavePhotosAlone() throws Exception {
		assertEquals(1, submit(edit("274").param("removedFiles", "754").param("files", "759")));
		assertEquals(Arrays.asList(753, 754, 755), photos());
		assertEquals(Collections.singletonList(759), db.queryForList("SELECT id FROM FileInfo WHERE boardId=274", Integer.class));
		assertTrue(original.exists());
	}

	@Test
	public void cannotEditAnotherAuthorsPost() throws Exception {
		assertEquals(0, submit(edit("275").param("writer", "8").param("removedPictures", "757")));
		assertEquals("Other", boards.selectOne(Board.newInstance(275)).getTitle());
		assertEquals(Integer.valueOf(275), db.queryForObject("SELECT boardId FROM PhotoInfo WHERE id=757", Integer.class));
	}

	@Test
	public void invalidReplacementRollsBackPhotoAndText() {
		Board board = Board.newInstance(274);
		board.setWriter(7);
		board.setTitle("Changed");
		for (int invalid : new int[]{757, 758, 999}) {
			try {
				boards.edit(board, Collections.singleton(invalid), Collections.emptySet(),
						Collections.singleton(754), Collections.emptySet());
				fail("Invalid replacement was accepted");
			} catch (IllegalStateException expected) {
				assertEquals("Notice", boards.selectOne(board).getTitle());
				assertEquals(Arrays.asList(753, 754, 755), photos());
				assertTrue(original.exists());
				assertTrue(thumbnail.exists());
			}
		}
	}

	@Test
	public void boardSearchUsesTheSameRowsForNumbersAndResults() {
		db.execute("ALTER TABLE Board ADD boardType INT DEFAULT 1");
		db.execute("CREATE TABLE BoardType (id INT, boardName VARCHAR(80), boardName_en VARCHAR(80))");
		db.execute("CREATE TABLE Reply (boardId INT)");
		db.update("UPDATE Board SET title_en=? WHERE id=274", "Author's talk");
		Board search = Board.newInstance(0, Board.TYPE_GROUP);
		search.setLanguage("en");
		search.setQuery("Author's");
		search.setTotalCount(boards.count(search));
		assertEquals(1, search.getTotalCount());
		assertEquals(274, boards.select(search).get(0).getId());
		search.setLanguage("ko");
		search.setQuery("absent");
		search.setTotalCount(boards.count(search));
		assertEquals(0, search.getTotalCount());
		assertTrue(boards.select(search).isEmpty());
		search.setQuery("Other");
		assertEquals(1, boards.count(search));
		assertEquals(275, boards.select(search).get(0).getId());
	}

	@Test
	public void createPreservesTextAndAttachesOnlyCompleteUploads() throws Exception {
		db.execute("ALTER TABLE Board ADD boardType INT");
		String text = "학회 & author's C++ = 100%";
		assertEquals(1, submit(post("/board/insertBoard").param("boardType", "5")
				.param("title", text).param("title_en", text).param("content", text)
				.param("pictures", "756").param("files", "759")));
		int id = db.queryForObject("SELECT id FROM Board WHERE boardType=5", Integer.class);
		assertEquals(text, boards.selectOne(Board.newInstance(id)).getContent());
		assertEquals(Integer.valueOf(id), db.queryForObject("SELECT boardId FROM PhotoInfo WHERE id=756", Integer.class));
		assertEquals(Integer.valueOf(id), db.queryForObject("SELECT boardId FROM FileInfo WHERE id=759", Integer.class));
		Board invalid = Board.newInstance(0, Board.TYPE_FREE);
		invalid.setTitle("Will roll back");
		invalid.setWriter(7);
		try {
			boards.create(invalid, Collections.singleton(757), Collections.emptySet());
			fail("Invalid photo should roll back the post");
		} catch (IllegalStateException expected) {
			assertEquals(Integer.valueOf(3), db.queryForObject("SELECT COUNT(*) FROM Board", Integer.class));
		}
	}

	@Test
	public void thumbnailHasItsOwnPngLengthAndType() throws Exception {
		ByteArrayOutputStream image = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(200, 160, BufferedImage.TYPE_INT_RGB), "jpg", image);
		MockMultipartFile upload = new MockMultipartFile("files[]", "user's photo.jpg", "image/jpeg", image.toByteArray());
		String response = mvc.perform(multipart("/upload/image").file(upload).principal(() -> "author"))
				.andReturn().getResponse().getContentAsString();
		int id = new JSONObject(response).getJSONObject("file").getInt("id");
		MockHttpServletResponse thumb = mvc.perform(get("/thumbnail/" + id)).andReturn().getResponse();
		assertEquals(200, thumb.getStatus());
		assertEquals("image/png", thumb.getContentType());
		assertEquals(thumb.getContentAsByteArray().length, thumb.getContentLengthLong());
		assertEquals((byte) 0x89, thumb.getContentAsByteArray()[0]);
		assertArrayEquals(image.toByteArray(), mvc.perform(get("/picture/" + id)).andReturn().getResponse().getContentAsByteArray());
	}

	@Test
	public void unsupportedImagesAndMissingFilesDoNotReturnServerErrors() throws Exception {
		MockMultipartFile upload = new MockMultipartFile("files[]", "photo", "image/jpeg", new byte[]{1, 2, 3});
		assertEquals(0, submit(multipart("/upload/image").file(upload)));
		for (String path : Arrays.asList("/thumbnail/999", "/picture/999", "/picture/753", "/upload/get/999")) {
			assertEquals(404, mvc.perform(get(path)).andReturn().getResponse().getStatus());
		}
	}

	@Test
	public void attachmentWithoutExtensionCanBeDownloadedWithOriginalName() throws Exception {
		db.execute("ALTER TABLE FileInfo ADD name VARCHAR(100)");
		db.execute("ALTER TABLE FileInfo ADD contentType VARCHAR(100)");
		db.execute("ALTER TABLE FileInfo ADD size INT");
		db.execute("ALTER TABLE FileInfo ADD url VARCHAR(100)");
		MockMultipartFile input = new MockMultipartFile("files[]", "학회's 파일", "text/plain", new byte[]{1, 2, 3});
		String response = mvc.perform(multipart("/upload/file").file(input).principal(() -> "author"))
				.andReturn().getResponse().getContentAsString();
		String url = new JSONObject(response).getString("url");
		assertEquals(url, db.queryForObject("SELECT url FROM FileInfo WHERE name=?", String.class, input.getOriginalFilename()));
		assertEquals(403, mvc.perform(get(url)).andReturn().getResponse().getStatus());
		int id = new JSONObject(response).getJSONObject("file").getInt("id");
		assertEquals(1, submit(edit("274").param("files", String.valueOf(id))));
		MockHttpServletResponse file = mvc.perform(get(url)).andReturn().getResponse();
		assertTrue(file.getHeader("Content-Disposition").contains("%20"));
		assertArrayEquals(input.getBytes(), file.getContentAsByteArray());
	}

	@Test
	public void uploadsCannotBeDeletedByIdAlone() throws Exception {
		for (String path : Arrays.asList("/delete/img/754", "/delete/file/754", "/delete/IMG/754")) {
			assertEquals(404, mvc.perform(post(path)).andReturn().getResponse().getStatus());
		}
		assertEquals(Arrays.asList(753, 754, 755), photos());
		assertEquals(1, (int) db.queryForObject("SELECT COUNT(*) FROM FileInfo WHERE id=754", Integer.class));
		assertTrue(original.exists());
	}
}
