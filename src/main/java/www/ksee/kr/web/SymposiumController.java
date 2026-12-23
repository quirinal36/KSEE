package www.ksee.kr.web;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javax.servlet.http.HttpServletRequest;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.service.SymposiumDetailService;
import www.ksee.kr.util.SymposiumUtil;
import www.ksee.kr.vo.ApplyVO;
import www.ksee.kr.vo.Paging;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.RegistrationStatus;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.SymposiumDetail;

@RequestMapping(value="/symposium")
@Controller
public class SymposiumController extends KseeController{
	@InitBinder("applyVO")
	public void bindApply(WebDataBinder binder) {
		binder.setAllowedFields("sympId", "memberType", "isSpeaker", "national", "nationalCustom",
				"username", "classification", "level", "telephone", "email", "domain");
	}

	@Autowired
	SymposiumDetailService sympDetailService;

	@RequestMapping(value= {"/", "/{where}"})
	public ModelAndView getHistoryView(Locale locale, ModelAndView mv, HttpServletRequest request,
			Symposium symp, @PathVariable(value="where", required = true)Optional<String> where) {
		String currentUrl = "/symposium/";

		if(symp.getPageNo() == 0) {
			symp.setPageNo(1);
		}
		symp.setPageSize(Paging.PAGE_SIZE_LIST);
		String section = where.orElse("domestic");
		if ("domestic".equalsIgnoreCase(section)) {
			symp.setSympType(Symposium.SYMP_TYPE_DOMESTIC);
			mv.addObject("title", Symposium.DOMESTIC_TITLE);
		} else if ("international".equalsIgnoreCase(section)) {
			symp.setSympType(Symposium.SYMP_TYPE_INTERNATIONAL);
			mv.addObject("title", Symposium.INTERNATIONAL_TITLE);
		} else {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		currentUrl += section;
		mv.addObject("curMenu", getCurMenus(currentUrl));

		int total = sympService.count(symp);
		symp.setTotalCount(total);
		List<Symposium> list = sympService.select(symp);

		mv.addObject("where", section);
		if (symp.getPageNo() == 1) {
			mv.addObject("featured", sympService.featured(list));
		}
		mv.addObject("list", list);
		mv.addObject("paging", symp);
		mv.addObject("locale", locale);
		mv.setViewName("/symposium/domestic");
		return mv;
	}

	@RequestMapping(value= {"/{where}/view/{id}/{tab}", "/{where}/view/{id}"})
	public ModelAndView getDetailView(ModelAndView mv, @PathVariable(value="id", required = true)Integer id,
			@PathVariable(value="tab", required = false)Optional<Integer>tab,
			HttpServletRequest request, Locale locale,
			@PathVariable(value="where", required = true)String where) {
		Symposium symposium = new Symposium();
		SymposiumDetail detail = new SymposiumDetail();
		if(where.equalsIgnoreCase("domestic")) {
			mv.addObject("title", Symposium.DOMESTIC_TITLE);
			String currentUrl = "/symposium/domestic";
			mv.addObject("curMenu", getCurMenus(currentUrl));
		}else if(where.equalsIgnoreCase("international")){
			mv.addObject("title", Symposium.INTERNATIONAL_TITLE);
			String currentUrl = "/symposium/international";
			mv.addObject("curMenu", getCurMenus(currentUrl));
		}

		mv.addObject("where", where);

		if(tab.isPresent()) {
			detail.setStype(tab.get());
		}else {
			detail.setStype(1);
		}

		mv.addObject("tab", detail.getStype());
		symposium.setId(id);
		symposium = sympService.selectOne(symposium);
		if (symposium == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		sympService.updateViewCnt(symposium);
		mv.addObject("symposium", symposium);
		mv.addObject("posters", sympService.selectPosters(id));

		detail.setSymposiumId(symposium.getId());
		detail.setLang(locale.toString());
		List<SymposiumDetail> detailList = sympDetailService.select(detail);

		mv.addObject("detailList",detailList);

		detail = sympDetailService.selectOne(detail);

		if(detail == null && detailList.size()>0) {
			int tabNum = detailList.get(0).getStype();
			mv.setViewName("redirect:/symposium/"+where+"/view/"+id+"/"+tabNum);
		}else {
			mv.addObject("detail", detail);
			mv.setViewName("/symposium/detail");
		}

		if(detail != null) {
			SymposiumUtil util = new SymposiumUtil();
			List<PhotoInfo> photos = util.selectPhotos(sympDetailService, detail);
			mv.addObject("photos", photos);
		}
		mv.addObject("locale", locale);
		return mv;
	}

	@RequestMapping(value="/apply/{id}", method=RequestMethod.GET)
	public ModelAndView getApplyView(Locale locale, ModelAndView mv,
			@PathVariable("id") Integer sympId, HttpServletRequest request) {
		Symposium query = new Symposium();
		query.setId(sympId);
		Symposium event = sympService.selectOne(query);
		if (event == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);

		mv.addObject("symposium", event);
		mv.addObject("locale", locale);
		mv.addObject("title", messageSource.getMessage("symposium.attendant", null, locale));
		if (event.getRegistrationStatus() == RegistrationStatus.OPEN) {
			mv.addObject("user", getUser());
			mv.addObject("applyCsrf", ApplyAccess.token(request));
		}
		mv.setViewName("/symposium/apply");
		return mv;
	}

	@ResponseBody
	@RequestMapping(value="/apply", method=RequestMethod.POST, produces="application/json; charset=utf8")
	public String applySend(ApplyVO apply, @RequestParam("files") Optional<String> files,
			Locale locale, HttpServletRequest request) {
		ApplyAccess.verifyToken(request);
		if (!StringUtils.hasText(apply.getUsername())) return failure("symposium.empty.name", locale);
		if (!StringUtils.hasText(apply.getTelephone())) return failure("symposium.empty.telephone", locale);
		apply.setUsername(apply.getUsername().trim());
		apply.setTelephone(apply.getTelephone().trim());
		if (apply.getIsSpeaker() == 1) {
			try {
				int fileId = Integer.parseInt(files.orElse(""));
				if (fileId <= 0 || !ApplyAccess.hasUploaded(request, fileId)) return failure("symposium.submit_form", locale);
				apply.setFileId(fileId);
			} catch (NumberFormatException ex) {
				return failure("symposium.submit_form", locale);
			}
		}

		try {
			int result = applyService.insert(apply);
			if (result == 0) return failure("symposium.apply.msg.notOpen", locale);
			ApplyAccess.grant(request, apply.getId());
			return new JSONObject().put("result", result).toString();
		} catch (DuplicateKeyException ex) {
			return failure("symposium.apply.duplicated", locale);
		} catch (RuntimeException ex) {
			logger.warning("Registration failed for symposium " + apply.getSympId() + " (" + ex.getClass().getSimpleName() + ")");
			return failure("symposium.apply.msg.failed", locale);
		}
	}

	private String failure(String key, Locale locale) {
		return new JSONObject().put("result", 0).put("msg", messageSource.getMessage(key, null, locale)).toString();
	}
}
