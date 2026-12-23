package www.ksee.kr.web;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.servlet.http.HttpServletRequest;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.service.PopupService;
import www.ksee.kr.util.FileUtil;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.Popup;

@RequestMapping(value="/admin/popup")
@Controller
public class PopupController extends KseeController{
	final int IMG_WIDTH = 624;
	final int IMG_HEIGHT = 337;
	
	private Logger logger = LoggerFactory.getLogger(getClass());
	
	@Autowired
	private PopupService popupService;
	
	/**
	 * 팝업관리
	 * @param mv
	 * @return
	 */
	@RequestMapping(value="/")
	public ModelAndView getAdminPopup(ModelAndView mv) {
		mv.addObject("title", "팝업관리");
		mv.addObject("menu", 3);
		
		Popup popup = new Popup();
		List<Popup> list = popupService.select(popup);
		
		mv.addObject("list", list);		
		mv.setViewName("/admin/popup");
		return mv;
	}
	
	@ResponseBody
	@RequestMapping(value = "/insert", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String insert(Popup popup,
			HttpServletRequest request) {
		return save(popup, request, false);
	}
	
	@RequestMapping(value="/insertForm")
	public ModelAndView getInsertView(ModelAndView mv) {
		mv.addObject("title", "팝업 등록");
		mv.addObject("menu", 3);
		
		mv.setViewName("/admin/popup/insertForm");
		return mv;
	}
	
	@RequestMapping(value= {"/editForm", "/editForm/{id}"})
	public ModelAndView getEditView(ModelAndView mv,
			@PathVariable(value="id")Optional<Integer>id) {
		mv.addObject("title", "팝업 수정");
		mv.addObject("menu", 3);
		
		if (!id.isPresent()) return new ModelAndView("redirect:/admin/popup/");
		Popup popup = new Popup();
		popup.setId(id.get());

		popup = popupService.selectOne(popup);
		if (popup == null) return new ModelAndView("redirect:/admin/popup/");

		mv.addObject("popup", popup);

		if(popup.getFileId() > 0) {
			PhotoInfo photoInfo = PhotoInfo.newInstance(0);
			photoInfo.setId(popup.getFileId());
			photoInfo = photoInfoService.selectOne(photoInfo);
			mv.addObject("photo", photoInfo);
		}
		if(popup.getEnFileId() > 0) {
			PhotoInfo photoInfo = PhotoInfo.newInstance(0);
			photoInfo.setId(popup.getEnFileId());
			photoInfo = photoInfoService.selectOne(photoInfo);
			mv.addObject("enPhoto", photoInfo);
		}
		
		mv.setViewName("/admin/popup/editForm");
		return mv;
	}
	
	@ResponseBody
	@RequestMapping(value = "/edit", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String edit(Popup popup,
			HttpServletRequest request) {
		return save(popup, request, true);
	}

	private String save(Popup popup, HttpServletRequest request, boolean editing) {
		JSONObject json = new JSONObject().put("result", -1);
		if (!isAdmin(request)) {
			return json.put("msg", "관리자 계정으로 로그인하세요.").toString();
		}
		Popup previous = editing ? popupService.selectOne(Popup.newInstance(popup.getId())) : new Popup();
		if (previous == null || popup.getFileId() <= 0 || popup.getEnFileId() <= 0) {
			return json.put("msg", "팝업과 사진을 확인해 주세요.").toString();
		}
		try {
			preparePhoto(popup.getFileId(), previous);
			if (popup.getFileId() != popup.getEnFileId()) {
				preparePhoto(popup.getEnFileId(), previous);
			}
		} catch (IOException e) {
			logger.warn("Popup image preparation failed", e);
			return json.put("msg", "팝업 사진을 처리하지 못했습니다.").toString();
		}
		int result = editing ? popupService.update(popup) : popupService.insert(popup);
		return json.put("result", result).toString();
	}

	private void preparePhoto(int fileId, Popup previous) throws IOException {
		if (previous.getFileId() == fileId || previous.getEnFileId() == fileId) return;
		FileUtil fileUtil = new FileUtil();
		
		PhotoInfo photoInfo = PhotoInfo.newInstance(0);
		photoInfo.setId(fileId);
		photoInfo = photoInfoService.selectOne(photoInfo);
		
		if (photoInfo == null) throw new IOException("Missing popup image");
		File file = new File(fileUtil.makeUserPath(), photoInfo.getNewFilename());
		photoInfo.setSize(fileUtil.resizeTo(IMG_WIDTH, IMG_HEIGHT, file));
		photoInfoService.update(photoInfo);
	}

	@ResponseBody
	@RequestMapping(value = {"/delete", "/delete/{id}"}, method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String delete(@PathVariable(value="id")Optional<Integer>id,
			HttpServletRequest request) {
		JSONObject json = new JSONObject();
		
		if(isAdmin(request)) {
			if(id.isPresent()) {
				Popup popup = new Popup();
				popup.setId(id.get());
				
				int result = popupService.delete(popup);
				json.put("result", result);
			}
		}else {
			json.put("result", -1);
			json.put("msg", "관리자 계정으로 로그인하세요.");
		}
		return json.toString();
	}
	
	@ResponseBody
	@RequestMapping(value="/arange", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String arangeOrder(@RequestParam(value="ids", required = true)String ids) {
		JSONObject json = new JSONObject();
		String [] idArr = ids.split(";");
		List<Popup> orderList = new ArrayList<>();
		int odr = 1;
		for(String id : idArr) {
			Popup popup = Popup.newInstance(Integer.parseInt(id));
			popup.setPorder(odr++);
			orderList.add(popup);
		}
		int result = popupService.update(orderList);
		json.put("result", result);
		
		return json.toString();
	}
}
