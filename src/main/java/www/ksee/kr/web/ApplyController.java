package www.ksee.kr.web;

import java.util.List;
import java.util.Locale;

import javax.servlet.http.HttpServletRequest;

import org.json.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.vo.ApplyVO;
import www.ksee.kr.vo.Symposium;

@RequestMapping(value="/symposium/apply")
@Controller
public class ApplyController extends KseeController{
	@InitBinder("applyVO")
	public void bindApply(WebDataBinder binder) {
		binder.setAllowedFields("id", "sympId", "memberType", "isSpeaker", "national", "username", "classification",
			"level", "telephone", "email", "domain", "fileId", "nationalCustom");
	}


	@RequestMapping(value="/search", method = RequestMethod.GET)
	public ModelAndView applyView(ModelAndView mv, HttpServletRequest request,
			Locale locale) {
		final String currentUrl = "/symposium/apply/search";
		mv.addObject("curMenu", getCurMenus(currentUrl));

		mv.addObject("title", "참가신청 조회");
		mv.addObject("applyCsrf", ApplyAccess.token(request));

		Symposium dome = new Symposium();
		dome.setSympType(Symposium.SYMP_TYPE_DOMESTIC);
		dome.setPageSize(Math.max(1, sympService.count(dome)));
		List<Symposium> domeList = sympService.select(dome);
		mv.addObject("domeList", domeList);

		Symposium inter = new Symposium();
		inter.setSympType(Symposium.SYMP_TYPE_INTERNATIONAL);
		inter.setPageSize(Math.max(1, sympService.count(inter)));
		List<Symposium> interList = sympService.select(inter);
		mv.addObject("interList", interList);

		mv.addObject("locale", locale);
		mv.setViewName("/symposium/searchApply");
		return mv;
	}
	@RequestMapping(value="/view/{id}", method = RequestMethod.GET)
	public ModelAndView showView(ModelAndView mv, HttpServletRequest request,
			@PathVariable(value="id")Integer id) {
		final String currentUrl = "/symposium/apply/search";
		mv.addObject("curMenu", getCurMenus(currentUrl));

		mv.addObject("title", "참가신청 조회");
		mv.addObject("applyCsrf", ApplyAccess.token(request));

		ApplyVO apply = new ApplyVO();
		ApplyAccess.require(request, id);
		apply.setId(id);
		apply = applyService.selectOne(apply);

		mv.addObject("apply", apply);

		mv.setViewName("/symposium/apply/view");
		return mv;
	}
	@RequestMapping(value="/edit/{id}", method = RequestMethod.GET)
	public ModelAndView editView(ModelAndView mv, HttpServletRequest request,
			@PathVariable(value="id")Integer id) {
		final String currentUrl = "/symposium/apply/search";
		mv.addObject("curMenu", getCurMenus(currentUrl));

		mv.addObject("title", "참가신청 수정");
		mv.addObject("applyCsrf", ApplyAccess.token(request));

		ApplyVO apply = new ApplyVO();
		ApplyAccess.require(request, id);
		apply.setId(id);
		apply = applyService.selectOne(apply);

		mv.addObject("apply", apply);

		mv.setViewName("/symposium/apply/editForm");
		return mv;
	}
	@ResponseBody
	@RequestMapping(value="/search", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String search(ApplyVO apply, HttpServletRequest request) {
		JSONObject json = new JSONObject();

		ApplyAccess.verifyToken(request);
		request.getSession().removeAttribute("verifiedApplyId");
		if (!StringUtils.hasText(apply.getUsername()) || !StringUtils.hasText(apply.getTelephone())) {
			return json.put("result", 0).toString();
		}
		apply.setUsername(apply.getUsername().trim());
		apply.setTelephone(apply.getTelephone().trim());
		ApplyVO searchResult = applyService.search(apply);

		if(searchResult != null) {
			ApplyAccess.grant(request, searchResult.getId());
			json.put("result", 1);
			json.put("status", searchResult.getStatus());
			json.put("applyId", searchResult.getId());
		}else {
			json.put("result", 0);
		}

		return json.toString();
	}
	@ResponseBody
	@RequestMapping(value="/edit", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String edit(ApplyVO apply, HttpServletRequest request) {
		JSONObject json = new JSONObject();

		ApplyAccess.verifyToken(request);
		ApplyAccess.require(request, apply.getId());
		ApplyVO old = applyService.selectOne(apply);
		if (old == null || old.getStatus() != 1) return json.put("result", 0).put("msg", "수정할 수 없는 신청입니다.").toString();
		if (!StringUtils.hasText(apply.getUsername()) || !StringUtils.hasText(apply.getTelephone())) {
			return json.put("result", 0).put("msg", "이름과 연락처를 입력해 주세요.").toString();
		}
		apply.setUsername(apply.getUsername().trim());
		apply.setTelephone(apply.getTelephone().trim());
		apply.setSympId(old.getSympId());
		if (apply.getFileId() != 0 && apply.getFileId() != old.getFileId()
				&& !ApplyAccess.hasUploaded(request, apply.getFileId())) {
			return json.put("result", 0).put("msg", "첨부파일을 다시 올려 주세요.").toString();
		}
		int result;
		try {
			result = applyService.update(apply);
		} catch (RuntimeException ex) {
			return json.put("result", 0).put("msg", "신청을 저장하지 못했습니다. 담당자에게 문의해 주세요.").toString();
		}
		json.put("result", result);
		if(result > 0) {
			json.put("move", "/symposium/apply/view/"+apply.getId());
		}
		return json.toString();
	}

	@ResponseBody
	@RequestMapping(value="/delete", method=RequestMethod.POST, produces = "application/json; charset=utf8")
	public String delete(ApplyVO apply, HttpServletRequest request) {
		JSONObject json = new JSONObject();
		ApplyAccess.verifyToken(request);
		ApplyAccess.require(request, apply.getId());
		ApplyVO old = applyService.selectOne(apply);
		if (old == null || old.getStatus() != 1) return json.put("result", 0).toString();
		int result = applyService.delete(apply);
		json.put("result", result);
		if(result > 0) {
			json.put("move", "/symposium/apply/search");
		}
		return json.toString();
	}
}
