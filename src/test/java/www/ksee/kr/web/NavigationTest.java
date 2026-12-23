package www.ksee.kr.web;

import static org.junit.Assert.*;

import java.time.Clock;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.junit.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.service.MenuService;
import www.ksee.kr.service.SymposiumService;
import www.ksee.kr.vo.Board;
import www.ksee.kr.vo.Menus;
import www.ksee.kr.vo.Paging;
import www.ksee.kr.vo.Symposium;

public class NavigationTest {
	private final List<Menus> items = Arrays.asList(Menus.newInstance(16), Menus.newInstance(15),
			Menus.newInstance(14), Menus.newInstance(12), Menus.newInstance(13));
	private final MenuService menuService = new MenuService() {
		@Override public List<Menus> selectSiblings(Menus input) { return items; }
		@Override public List<Menus> select(Menus input) { return Collections.emptyList(); }
		@Override public List<Menus> select(List<Menus> parents) { return items; }
		@Override public Menus selectOne(Menus input) { return items.get(0); }
	};

	private Menus title(int id, Locale locale) {
		IncController controller = new IncController();
		controller.menuService = menuService;
		return (Menus) controller.getContentsTitleView(locale, new ModelAndView(), null, null,
				Menus.newInstance(id)).getModel().get("curMenu");
	}

	@Test
	public void directEnglishLinksKeepTheirTitlesAndSkipHiddenSiblings() {
		int[][] cases = {
			{7, 6, 8, 5, 6, 7, 8},
			{11, 10, 9, 9, 10, 11},
			{14, 13, 12, 12, 13, 14, 15},
			{15, 13, 12, 12, 13, 14, 15}
		};
		for (int[] row : cases) {
			List<Menus> siblings = new java.util.ArrayList<>();
			for (int index = 3; index < row.length; index++) {
				Menus menu = Menus.newInstance(row[index]);
				menu.setTitle_en("English " + row[index]);
				siblings.add(menu);
			}
			IncController controller = new IncController();
			controller.menuService = new MenuService() {
				@Override public List<Menus> selectSiblings(Menus input) { return siblings; }
			};
			Menus result = Menus.newInstance(row[0]);
			controller.getContentsTitleView(Locale.US, new ModelAndView(), null, null, result);
			assertEquals("English " + row[0], result.getTitle_en());
			assertEquals(row[1], result.getPrev().getId());
			assertEquals(row[2], result.getNext().getId());
		}
	}

	@Test
	public void languageSwitchDoesNotMutateOtherMenus() {
		assertEquals(16, title(13, Locale.US).getNext().getId());
		assertEquals(14, title(13, Locale.KOREA).getNext().getId());
		assertEquals(12, title(16, Locale.ENGLISH).getNext().getId());
		assertNull(title(100, Locale.US).getPrev());
		assertEquals(16, items.get(0).getId());
		IncController controller = new IncController();
		controller.menuService = menuService;
		ModelAndView lnb = controller.getLnbWrapView(Locale.US, new ModelAndView(), null, null, Menus.newInstance(15));
		assertEquals(items.get(1), lnb.getModel().get("curMenu"));
		assertEquals(3, ((List<?>) lnb.getModel().get("children")).size());
	}

	@Test
	public void pagingResetsWhenResultsDisappearAndClampsOutOfRangePages() {
		Paging paging = new Paging();
		paging.setPageSize(10);
		paging.setPageNo(2);
		paging.setTotalCount(123);
		assertEquals(10, paging.getFrom());
		assertEquals(10, paging.getEndPageNo());
		assertEquals(13, paging.getFinalPageNo());
		paging.setPageNo(99);
		paging.setTotalCount(123);
		assertEquals(120, paging.getFrom());
		paging.setTotalCount(0);
		assertEquals(0, paging.getFrom());
		assertEquals(0, paging.getFinalPageNo());
		assertEquals(1, paging.getNextPageNo());
		assertEquals(1, paging.getPageNo());
		paging.setPageSize(-1);
		paging.setPageNo(-2);
		paging.setTotalCount(18);
		assertEquals(1, paging.getPageNo());
		assertEquals(2, paging.getFinalPageNo());
	}

	@Test
	public void applicationLookupIncludesOlderConferences() {
		ApplyController controller = new ApplyController();
		controller.menuService = menuService;
		controller.sympService = new SymposiumService(null, Clock.systemUTC()) {
			@Override public int count(Symposium input) { return input.getSympType() == 1 ? 16 : 0; }
			@Override public List<Symposium> select(Symposium input) {
				assertTrue(input.getPageSize() > 0);
				return Collections.nCopies(Math.min(input.getPageSize(), count(input)), input);
			}
		};
		ModelAndView view = controller.applyView(new ModelAndView(), new MockHttpServletRequest(), Locale.US);
		assertEquals(16, ((List<?>) view.getModel().get("domeList")).size());
		assertTrue(((List<?>) view.getModel().get("interList")).isEmpty());
	}

	@Test
	public void missingBoardHasANotFoundPage() {
		ModelAndView view = new GroupController().getNoticeView(new ModelAndView(), new Board(), "unknown", Locale.US);
		assertEquals(HttpStatus.NOT_FOUND, view.getStatus());
		assertEquals("/error/404", view.getViewName());
	}
}
