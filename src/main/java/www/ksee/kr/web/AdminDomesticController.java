package www.ksee.kr.web;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hssf.util.HSSFColor.HSSFColorPredefined;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.Config;
import www.ksee.kr.service.SymposiumDetailService;
import www.ksee.kr.util.EncryptedExcel;
import www.ksee.kr.util.ExcelMaker;
import www.ksee.kr.util.FileUtil;
import www.ksee.kr.util.SymposiumUtil;
import www.ksee.kr.vo.ApplyVO;
import www.ksee.kr.vo.FileInfo;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.SymposiumDetail;
import www.ksee.kr.vo.SymposiumTypes;

@RequestMapping("/admin")
@Controller
public class AdminDomesticController extends KseeController{
	@Autowired
	SymposiumDetailService sympDetailService;
	
	@ResponseBody
	@RequestMapping(value="/symposium/delete/{id}", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String deleteSymposium(@PathVariable(value="id", required = true)Integer id) {
		JSONObject json = new JSONObject();
		Symposium symposium = new Symposium();
		symposium.setId(id);
		int result = sympService.delete(symposium);
		json.put("result", result);
		return json.toString();
	}
	/**
	 * 국내 학술대회
	 * @param mv
	 * @return
	 */
	@RequestMapping(value="/{where}/")
	public ModelAndView getAdminDomestic(ModelAndView mv, Symposium symp,
			@PathVariable(value="where", required = true)String where) {
		
		if(where.equalsIgnoreCase("domestic")) {
			symp.setSympType(Symposium.SYMP_TYPE_DOMESTIC);
			mv.addObject("title", Symposium.DOMESTIC_TITLE);
		}else if(where.equalsIgnoreCase("international")){
			symp.setSympType(Symposium.SYMP_TYPE_INTERNATIONAL);
			mv.addObject("title", Symposium.INTERNATIONAL_TITLE);
		}
		
		mv.addObject("menu", 1);
		SymposiumUtil util = new SymposiumUtil();
		mv.addObject("paging", symp);
		mv.addObject("where", where);
		mv.addObject("list", util.search(sympService, symp));
		mv.setViewName("/admin/domestic");
		return mv;
	}
	
	/**
	 * 글작성 페이지
	 * 글수정 페이지(id 가 있을 경우)
	 * @param mv
	 * @param request
	 * @param id
	 * @return
	 */
	@RequestMapping(value= {"/{where}/write","/{where}/write/{id}"}, method = RequestMethod.GET)
	public ModelAndView getWriteView(ModelAndView mv, HttpServletRequest request
			,@PathVariable(value="id", required = false)Optional<Integer> id,
			@PathVariable(value="where", required = true)String where) {
		if(id.isPresent()) {
			Symposium symposium = new Symposium();
			symposium.setId(id.get());
			symposium = sympService.selectOne(symposium);
			mv.addObject("symposium", symposium);
			mv.addObject("posters", sympService.selectPosters(id.get()));
		}
		if(where.equalsIgnoreCase("domestic")) {
			mv.addObject("title", Symposium.DOMESTIC_TITLE);
		}else if(where.equalsIgnoreCase("international")){
			mv.addObject("title", Symposium.INTERNATIONAL_TITLE);
		}
		mv.addObject("where", where);
		mv.addObject("listUrl", request.getContextPath() + "/admin/"+where+"/");
		mv.setViewName("/admin/domestic/write");
		return mv;
	}
	/**
	 * 글작성하기
	 * @param symposium
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/{where}/write", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String writeSave(Symposium symposium,
			@PathVariable(value="where", required = true)String where) {
		if(where.equalsIgnoreCase("domestic")) {
			symposium.setSympType(Symposium.SYMP_TYPE_DOMESTIC);
		}else if(where.equalsIgnoreCase("international")){
			symposium.setSympType(Symposium.SYMP_TYPE_INTERNATIONAL);
		}
		
		try {
			int inserted = sympService.insert(symposium);
			return saveResult(inserted > 0 ? symposium.getId() : 0);
		} catch (IllegalArgumentException ex) {
			return new JSONObject().put("result", 0).put("msg", ex.getMessage()).toString();
		}
	}
	@ResponseBody
	@RequestMapping(value="/symposium/update/{id}", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String editSymposium(@PathVariable("id") Integer id, Symposium symposium) {
		symposium.setId(id);
		try {
			return saveResult(sympService.update(symposium));
		} catch (IllegalArgumentException ex) {
			return new JSONObject().put("result", 0).put("msg", ex.getMessage()).toString();
		}
	}

	private String saveResult(int result) {
		JSONObject json = new JSONObject().put("result", result);
		if (result == 0) {
			json.put("msg", "행사 기간과 접수 기간을 확인해 주세요. 종료일은 시작일과 같거나 이후여야 합니다.");
		}
		return json.toString();
	}
	@RequestMapping(value="/{where}/detail/{id}")
	public ModelAndView getDetailView(@PathVariable(value="id")Integer id,
			@PathVariable(value="where", required = true)String where,
			ModelAndView mv) {
		SymposiumDetail sympDetail = new SymposiumDetail();
		sympDetail.setSymposiumId(id);
		
		SymposiumUtil util = new SymposiumUtil();
		List<SymposiumTypes> sympTypes = util.getSymposiumDetailTypes(sympService);

		// 이번 회차 심포지움에 작성되어있는 상세내용들을 가져온뒤
		// map 에 저장을 한다. -> 수정을 할건지 새로 작성할건지 버튼을 정하기 위해
		List<SymposiumDetail> sympDetails = util.getSymposiumDetails(sympDetailService, sympDetail);
		
		if(where.equalsIgnoreCase("domestic")) {
			mv.addObject("title", Symposium.DOMESTIC_TITLE);
		}else if(where.equalsIgnoreCase("international")){
			mv.addObject("title", Symposium.INTERNATIONAL_TITLE);
		}
		
		mv.addObject("menu", 1);
		mv.addObject("types", sympTypes);
		mv.addObject("details", sympDetails);
		mv.addObject("where", where);
		mv.addObject("symposium", util.selectOne(sympService, id));
		mv.setViewName("/admin/domestic/detail");
		return mv;
	}
	
	/**
	 * 심포지움 세부항목 글작성하기 / 수정하기
	 * 
	 * @param type
	 * @param lang
	 * @param symposiumId
	 * @param mv
	 * @return
	 */
	@RequestMapping(value="/{where}/write/content/{type}/{lang}/{symposiumId}", method=RequestMethod.GET)
	public ModelAndView getWriteContentView(@PathVariable(value="type")Integer type,
			@PathVariable(value="lang")String lang,
			@PathVariable(value="symposiumId")Integer symposiumId,
			@PathVariable(value="where", required = true)String where,
			ModelAndView mv) {
		SymposiumDetail symp = new SymposiumDetail();
		symp.setSymposiumId(symposiumId);
		symp.setStype(type);
		symp.setLang(lang);
		
		SymposiumUtil util = new SymposiumUtil();
		SymposiumDetail detail = util.getSymposiumDetail(sympDetailService, symp);
		if(detail == null) {
			detail = new SymposiumDetail();
			detail.setSympTitle(util.getSymposiumTitle(sympDetailService, symp));
			detail.setTypeTitle(util.getTypeTitle(sympDetailService, symp));
			detail.setSymposiumId(symposiumId);
			detail.setStype(type);
			detail.setLang(lang);
		}else {
			List<PhotoInfo> photos = util.selectPhotos(sympDetailService, detail);
			mv.addObject("photos", photos);
		}
		
		if(where.equalsIgnoreCase("domestic")) {
			mv.addObject("title", Symposium.DOMESTIC_TITLE);
		}else if(where.equalsIgnoreCase("international")){
			mv.addObject("title", Symposium.INTERNATIONAL_TITLE);
		}
		
		mv.addObject("menu", 1);
		mv.addObject("detail", detail);
		mv.addObject("user", getUser());
		mv.addObject("where", where);
		mv.setViewName("/admin/contentWrite");
		return mv;
	}
	
	/**
	 * 저장 / 수정하기
	 * 
	 * @param type
	 * @param lang
	 * @param symposiumId
	 * @param sympDetail
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/{where}/write/content", method=RequestMethod.POST)
	public String writeDetailContent(
			@RequestParam(value="pictures", defaultValue="") Set<Integer> pictures,
			@RequestParam(value="removedPictures", defaultValue="") Set<Integer> removedPictures,
			@PathVariable(value="where", required = true)String where,
			SymposiumDetail sympDetail) {
		JSONObject json = new JSONObject();
		sympDetail.setWriter(getUser().getId());
		int result = sympDetailService.save(sympDetail, pictures, removedPictures);
		json.put("result", result);
		return json.toString();
	}
	/**
	 * 
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/{where}/delete/content")
	public String getWriteContentView(SymposiumDetail sympDetail,
			@PathVariable(value="where", required = true)String where) {
		JSONObject json = new JSONObject();
		
		SymposiumUtil util = new SymposiumUtil();
		int result = util.deleteSymposiumDetail(sympDetailService, sympDetail);
		json.put("result", result);
		
		return json.toString();
	}
	
	@RequestMapping(value="/apply/list/{sympId}")
	public ModelAndView getApplyListView(ModelAndView mv,
			@PathVariable(value="sympId")Integer sympId,
			@RequestParam(value="query")Optional<String> query, HttpServletRequest request) {
		ApplyVO apply = new ApplyVO();
		apply.setSympId(sympId);
		if(query.isPresent()) {
			apply.setQuery(query.get());
		}
		mv.addObject("menu", 1);
		
		
		Symposium symp = new Symposium();
		symp.setId(sympId);
		symp = sympService.selectOne(symp);
		mv.addObject("title", symp.getTitle() + " 신청현황");
		
		List<ApplyVO> applyList = applyService.select(apply);
		mv.addObject("applyList", applyList);
		mv.addObject("paging", apply);
		mv.addObject("sympId", sympId);
		mv.addObject("applyCsrf", ApplyAccess.token(request));
		mv.setViewName("/admin/domesticList");
		return mv;
	}
	
	@ResponseBody
	@RequestMapping(value="/apply/list/{sympId}/download", method = RequestMethod.GET, produces = "application/octet-stream; charset=utf8")
	public void formsDownload(@PathVariable(value="sympId")Integer sympId,
			HttpServletResponse response) throws IOException {
		ApplyVO input = new ApplyVO();
		input.setSympId(sympId);
		
		FileUtil fileUtil = new FileUtil();
		final String uploadPath = fileUtil.makeUserPath();
		
		List<FileInfo> fileList = fileInfoService.selectApplications(input);
		
		int i=0;
		Iterator<FileInfo> iter = fileList.iterator();
		
		int size = 1024;
		byte[] buf = new byte[size];
		String outZipNm = uploadPath + File.separator + UUID.randomUUID() +".zip";

		FileInputStream fis = null;
		ZipArchiveOutputStream zos = null;
		BufferedInputStream bis = null;

		try {
			// Zip 파일생성
			zos = new ZipArchiveOutputStream(new BufferedOutputStream(new FileOutputStream(outZipNm))); 
			while(iter.hasNext()) {
				FileInfo fileInfo = iter.next();
				zos.setEncoding(Config.ENCODING);
				
				fis = new FileInputStream(uploadPath +File.separator + fileInfo.getNewFilename());
				bis = new BufferedInputStream(fis, size);
				
				zos.putArchiveEntry(new ZipArchiveEntry(fileInfo.getName()));
				
				int len;
				while((len = bis.read(buf, 0, size)) != -1) {
					zos.write(buf,  0,  len);
				}
				bis.close();
				fis.close();
				zos.closeArchiveEntry();
			}
			zos.close();
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		}finally{
			if( zos != null ){
				zos.close();
			}
			if( fis != null ){
				fis.close();
			}
			if( bis != null ){
				bis.close();
			}
		}
		
		final String fileName = "download.zip";
		
		response.setHeader("Content-Disposition", "attachment; filename=\""+ fileName + "\"");
		InputStream is = new FileInputStream(new File(outZipNm));
		FileCopyUtils.copy(is, response.getOutputStream());
	}
	
	@ResponseBody
	@PreAuthorize("hasRole('ADMIN')")
	@RequestMapping(value="/apply/list/{sympId}/excel", method=RequestMethod.POST)
	public void excelDown(@PathVariable("sympId") Integer sympId,
			@RequestParam("exportPassword") String exportPassword,
			HttpServletRequest request, HttpServletResponse response) throws IOException {
		ApplyAccess.verifyToken(request);
		response.setHeader("Cache-Control", "no-store, private");
		response.setHeader("Pragma", "no-cache");
		if (exportPassword.length() < 12 || exportPassword.length() > 128) {
			response.sendError(400, "엑셀 비밀번호는 12~128자로 입력해 주세요.");
			return;
		}
		ApplyVO query = new ApplyVO();
		query.setSympId(sympId);
		List<ApplyVO> rows = applyService.select(query);
		ExcelMaker maker = new ExcelMaker();
		maker.makeXlsxSheet("참가신청자");
		byte[] encrypted;
		try {
			String[] headers = {"신청일","구분","발표자","국적","이름","소속","직위","연락처","이메일 주소"};
			maker.makeHead(headers);
			maker.makeApplicationBody(rows, headers);
			encrypted = EncryptedExcel.write(maker.getWb(), exportPassword);
		} catch (RuntimeException | IOException ex) {
			response.sendError(503, "암호화된 명단을 생성하지 못했습니다. 담당자에게 문의해 주세요.");
			return;
		} finally {
			maker.getWb().close();
		}
		response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		response.setHeader("Content-Disposition", "attachment; filename=participants-" + sympId + ".xlsx");
		response.setContentLength(encrypted.length);
		response.getOutputStream().write(encrypted);
	}

	@ResponseBody
	@RequestMapping(value="/apply/change", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String changeStatus(@RequestParam(name="ids", required = true)Integer[] ids,
			@RequestParam(name="status", required = true)Integer status, HttpServletRequest request) {
		ApplyAccess.verifyToken(request);
		JSONObject json = new JSONObject();

		List<ApplyVO> list = new ArrayList<ApplyVO>();
		for(Integer id: ids) {
			ApplyVO apply = new ApplyVO();
			apply.setId(id);
			apply.setStatus(status);
			
			list.add(apply);
		}
		
		int result = 0;
		if(status < 3) {
			result = applyService.update(list);
			json.put("msg","상태가 변경되었습니다.");
		}else if(status == 3) {
			result = applyService.delete(list);
			json.put("msg","삭제되었습니다.");
		}
		json.put("result", result);
		
		return json.toString();
	}
	
	
}
