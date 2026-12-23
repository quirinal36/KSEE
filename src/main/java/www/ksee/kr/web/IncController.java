package www.ksee.kr.web;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletRequest;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.vo.Menus;

@RequestMapping("/inc")
@Controller
public class IncController extends KseeController{
	
	private static final List<Integer> KOREAN_ONLY = Arrays.asList(7, 11, 14, 15);

	// A direct link can still open a Korean-only page after switching languages.
	private List<Menus> navigation(List<Menus> items, Locale locale, int currentId) {
		boolean english = "en".equals(locale.getLanguage());
		return items.stream()
				.filter(item -> !english || item.getId() == currentId
						|| !KOREAN_ONLY.contains(item.getId()))
				.sorted(Comparator.comparingInt(Menus::getId))
				.collect(Collectors.toList());
	}

	@RequestMapping(value = "/header", method = {RequestMethod.GET, RequestMethod.POST})
	public ModelAndView getHeaderView(Locale locale, ModelAndView mv,
			HttpServletRequest req, Authentication authentication) {
		Menus parent = new Menus();
		parent.setParent(0);
		
		List<Menus> parents = menuService.select(parent);
		List<Menus> children = menuService.select(parents);
		
		mv.addObject("locale", locale);
		
		mv.addObject("parents", parents);
		mv.addObject("children", navigation(children, locale, 0));
		
		mv.setViewName("/inc/header");
		return mv;
	}
	@RequestMapping(value = "/header_admin", method = {RequestMethod.GET, RequestMethod.POST})
	public ModelAndView getHeaderAdminView(Locale locale, ModelAndView mv,
			HttpServletRequest req, Authentication authentication) {
		mv.setViewName("/inc/header_admin");
		return mv;
	}
	@RequestMapping(value = "/footer", method = {RequestMethod.GET, RequestMethod.POST})
	public ModelAndView getFooterView(Locale locale, ModelAndView mv,
			HttpServletRequest req, Authentication authentication) {
		mv.addObject("locale", locale);
		mv.setViewName("/inc/footer");
		return mv;
	}
	@RequestMapping(value = "/head", method = {RequestMethod.GET, RequestMethod.POST})
	public ModelAndView getHeadView(Locale locale, ModelAndView mv,
			HttpServletRequest req, Authentication authentication) {
		mv.setViewName("/inc/head");
		return mv;
	}
	@RequestMapping(value = "/lnb_wrap", method = {RequestMethod.GET, RequestMethod.POST})
	public ModelAndView getLnbWrapView(Locale locale, ModelAndView mv,
			HttpServletRequest req, Authentication authentication,
			Menus menus) {
		Menus parent = new Menus();
		parent.setParent(0);
		List<Menus> parents = menuService.select(parent);
		mv.addObject("parents", parents);
		
		parent.setParent(menus.getId());
		List<Menus> children = menuService.select(parents);
		mv.addObject("children", navigation(children, locale, 0));
		
		for (Menus curMenu : children) {
			if(curMenu.getId() == menus.getId()) {
				mv.addObject("curMenu", curMenu);
			}
		}
		
		mv.addObject("locale", locale);
		mv.setViewName("/inc/lnb_wrap");
		return mv;
	}
	@RequestMapping(value = "/contentsTitle", method = {RequestMethod.GET, RequestMethod.POST})
	public ModelAndView getContentsTitleView(Locale locale, ModelAndView mv,
			HttpServletRequest req, Authentication authentication,
			Menus menus) {
		List<Menus> siblings = navigation(menuService.selectSiblings(menus), locale, menus.getId());
		int size = siblings.size();
		for (int index = 0; index < size; index++) {
			Menus current = siblings.get(index);
			if (current.getId() != menus.getId()) {
				continue;
			}
			menus.setTitle(current.getTitle());
			menus.setTitle_en(current.getTitle_en());
			menus.setUrl(current.getUrl());
			menus.setParent(current.getParent());
			if (size > 1) {
				menus.setPrev(siblings.get((index + size - 1) % size));
				menus.setNext(siblings.get((index + 1) % size));
			}
			break;
		}
		mv.addObject("locale", locale);
		mv.addObject("curMenu", menus);
		mv.setViewName("/inc/contentsTitle");
		return mv;
	}
	
	@RequestMapping(value="/term")
	public ModelAndView getTermView(ModelAndView mv) {
		
		return mv;
	}

	@RequestMapping(value="/privacy")
	public ModelAndView getPrivacyView(ModelAndView mv) {
		
		return mv;
	}
}
