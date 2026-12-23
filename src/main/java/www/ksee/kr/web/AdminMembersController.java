package www.ksee.kr.web;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Logger;

import javax.servlet.http.HttpServletResponse;

import org.apache.commons.io.FileUtils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.ResourceUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import com.sendgrid.SendGridException;

import www.ksee.kr.Config;
import www.ksee.kr.service.EmailResultService;
import www.ksee.kr.service.FileInfoService;
import www.ksee.kr.service.UserService;
import www.ksee.kr.util.EmailUtil;
import www.ksee.kr.util.ExcelMaker;
import www.ksee.kr.vo.FileInfo;
import www.ksee.kr.vo.EmailResult;
import www.ksee.kr.vo.MemberMail;
import www.ksee.kr.vo.UserRole;
import www.ksee.kr.vo.UserVO;

@RequestMapping("/admin/members")
@Controller
public class AdminMembersController {
	@Autowired
	UserService userService;
	@Autowired
	EmailResultService emailService;
	
	@Autowired
	FileInfoService fileService;
	
	final Logger logger = Logger.getLogger(this.getClass().getSimpleName());
	/**
	 * 회원관리 
	 * @param mv
	 * @return
	 */
	@RequestMapping(value="/", method = RequestMethod.GET)
	public ModelAndView getAdminMembers(ModelAndView mv, UserVO user) {
		if(user.getPageNo() == 0) {
			user.setPageNo(1);
		}
		int totalCount = userService.count(user);
		user.setPageSize(10);
		user.setTotalCount(totalCount);
		
		List<UserVO> members = userService.search(user);
		
		mv.addObject("members", members);
		mv.addObject("listUrl", "/admin/members/");
		mv.addObject("paging", user);
		
		mv.addObject("title", "회원관리");
		mv.addObject("menu", 0);
		mv.setViewName("/admin/members");
		return mv;
	}
	@RequestMapping(value="/view/{id}")
	public ModelAndView getAdminMemberView(ModelAndView mv, 
			@PathVariable(value="id", required=true)Integer id) {
		UserVO user = UserVO.newInstanse(id);
		user = userService.selectOne(user);
		if (user == null) return new ModelAndView("redirect:/admin/members/");

		List<UserRole> userRoles = userService.selectRoles();
		
		mv.addObject("userRoles", userRoles);
		mv.addObject("user", user);
		mv.addObject("title", "회원관리");
		mv.addObject("menu", 0);
		mv.setViewName("/admin/memberView");
		return mv;
	}
	
	/**
	 * 
	 * @param user
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/edit", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String editUserInfo(UserVO user) {
		JSONObject json = new JSONObject();
		int result = userService.update(user);
		json.put("result", result);
		return json.toString();
	}
	
	@ResponseBody
	@RequestMapping(value="/download/excel", method = RequestMethod.GET, produces = "ms-vnd/excel; charset=utf8")
	public void excelDown(HttpServletResponse response) throws IOException{
		List<UserVO> userList = userService.select();
		final String [] header = {"번호", "회원구분", "이름", "소속", "직위", "이메일", "가입일"};
		
		final String fileName = "회원리스트";
		
		ExcelMaker eMaker = new ExcelMaker();
		eMaker.makeSheet(fileName);
		eMaker.makeHead(header);
		eMaker.makeUserBody(userList, header);
		
		// 컨텐츠 타입과 파일명
//		final String zipFileName = new String(fileName.getBytes("UTF-8"), "ISO-8859-1");
		final String zipFileName = URLEncoder.encode(fileName, Config.ENCODING);
		response.setHeader("Content-Disposition", "attachment; filename=\""+ zipFileName + ".xls\"");
		// 엑셀 출력
		eMaker.getWb().write(response.getOutputStream());
		eMaker.getWb().close();
	}
	
	private List<UserVO> selectedMembers(Integer[] ids) {
		List<UserVO> users = new ArrayList<>();
		for (Integer id : new LinkedHashSet<>(Arrays.asList(ids))) {
			if (id != null && id > 0) users.add(UserVO.newInstanse(id));
		}
		return users.isEmpty() ? users : userService.selectByIds(users);
	}

	@RequestMapping(value="/mail/write", method=RequestMethod.GET)
	public ModelAndView getMailWriteView(ModelAndView mv,
			@RequestParam(value="ids", required=false) Optional<Integer[]> ids) {
		List<UserVO> list = ids.isPresent() ? selectedMembers(ids.get()) : userService.select();
		mv.addObject("sender", Config.ADMIN_EMAIL);
		mv.addObject("list", list);
		mv.addObject("title", "메일 작성");
		mv.addObject("menu", 0);
		mv.setViewName("/admin/members/writeMail");
		return mv;
	}
	@ResponseBody
	@RequestMapping(value="/mail/write", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String postMailWrite(@RequestParam(value="userId", required=true)Integer[] ids,
			@RequestParam(value="title", required=false)Optional<String> title,
			@RequestParam(value="content", required=false)Optional<String> content,
			@RequestParam(value="fileIds", required=false)Optional<String> fileIds) throws IOException {
		JSONObject json = new JSONObject();
		
		MemberMail mailVO = new MemberMail();
		
		List<UserVO> list = selectedMembers(ids);
		if (list.isEmpty()) {
			return json.put("result", new JSONObject().put("code", 0).put("message", "수신자가 없습니다.")).toString();
		}
		String[] receivers = new String[list.size()-1];
		for(int i=0; i<list.size(); i++) {
			UserVO user = list.get(i);
			if (user.getEmail() == null || user.getEmail().trim().isEmpty()
					|| user.getDomain() == null || user.getDomain().trim().isEmpty()) {
				return json.put("result", new JSONObject().put("code", 0).put("message", "수신자의 이메일 주소를 확인해 주세요.")).toString();
			}
			String receiver = user.getEmail().trim() + "@" + user.getDomain().trim();
			if(i == 0) {
				mailVO.setReceiver(receiver);
				continue;
			}
			receivers[i-1] = receiver;
		}
		mailVO.setReceivers(receivers);
		
		if(title.isPresent()) {
			mailVO.setTitle(title.get());
		}else {
			mailVO.setTitle("제목이 없습니다.");
		}
		
		if(content.isPresent()) {
			mailVO.setContent(content.get());
		}else {
			mailVO.setContent("");
		}
		
		if(fileIds.isPresent()) {
			String [] files = fileIds.get().split(",");
			if(files.length > 0) {
				List<FileInfo> inputs = new ArrayList<FileInfo>();
				for(String fileId : files) {
					FileInfo fileInfo = new FileInfo();
					try {
						fileInfo.setId(Integer.parseInt(fileId));
						inputs.add(fileInfo);
					}catch(NumberFormatException e) {
						//e.printStackTrace();
						logger.info(e.getMessage());
					}
				}
				if(inputs.size() > 0) {
					List<FileInfo> fileList = fileService.selectById(inputs);
					
					mailVO.setFiles(fileList);
				}
			}
		}
		
		mailVO.setSender(Config.ADMIN_EMAIL);
		JSONObject status;
		try {
			status = deliver(mailVO);
		} catch (IOException | SendGridException e) {
			status = new JSONObject().put("code", 0).put("message", "메일 발송 결과를 확인하지 못했습니다.");
		}
		json.put("result", status);

		// Keep a receipt per request without duplicating the address list or message body.
		EmailResult receipt = new EmailResult();
		receipt.setTitle(mailVO.getTitle());
		receipt.setReceiver(list.size() + "명");
		receipt.setResponse(status.optInt("code"));
		try {
			if (emailService.insert(receipt) != 1) json.put("historyFailed", true);
		} catch (org.springframework.dao.DataAccessException e) {
			logger.warning("Mail history could not be recorded");
			json.put("historyFailed", true);
		}
		return json.toString();
	}

	JSONObject deliver(MemberMail mail) throws IOException, SendGridException {
		File file = ResourceUtils.getFile("classpath:sendgrid.env");
		String apiKey = FileUtils.readFileToString(file, Config.ENCODING);
		return new JSONObject(new EmailUtil(apiKey).sendGridMultiEmail(mail));
	}

	@RequestMapping(value="/mail/sent/list")
	public ModelAndView getSentList(ModelAndView mv, EmailResult paging) {
		paging.setPageSize(10);
		paging.setTotalCount(emailService.count(paging));
		mv.addObject("paging", paging);
		mv.addObject("list", emailService.select(paging));
		mv.addObject("title", "보낸 메일함");
		mv.addObject("menu", 0);
		mv.setViewName("/admin/members/sentList");
		return mv;
	}

	@RequestMapping(value="/mail/sent/detail/{id}")
	public ModelAndView getSentDetail(ModelAndView mv, @PathVariable("id") Integer id) {
		EmailResult input = new EmailResult();
		input.setId(id);
		EmailResult sent = emailService.selectOne(input);
		if (sent == null) return new ModelAndView("redirect:/admin/members/mail/sent/list");
		mv.addObject("sent", sent);
		mv.addObject("title", "메일 발송 기록");
		mv.addObject("menu", 0);
		mv.setViewName("/admin/members/sentDetail");
		return mv;
	}

	@ResponseBody
	@RequestMapping(value="/delete/{id}", method = RequestMethod.POST, produces = "application/json; charset=utf8")
	public String deleteUser(Locale locale, @PathVariable(value="id")Integer id ) {
		UserVO searchUser = new UserVO();
		searchUser.setId(id);
		UserVO user = userService.selectOne(searchUser);
		
		JSONObject json = new JSONObject();
		if(user != null) {
			json.put("username", user.getUsername());
			json.put("result", userService.delete(user));			
		}
		return json.toString();
	}
}
