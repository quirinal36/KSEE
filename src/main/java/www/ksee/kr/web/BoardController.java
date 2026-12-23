package www.ksee.kr.web;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;

import org.json.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import www.ksee.kr.util.FileUtil;
import www.ksee.kr.vo.Board;
import www.ksee.kr.vo.FileInfo;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.UserVO;

@RequestMapping(value = "/board")
@Controller
public class BoardController extends KseeController{
	
	@RequestMapping(value = "/board_edit")
	public ModelAndView getBoardEditView(ModelAndView mv) {
		mv.setViewName("/board/board_edit");
		
		return mv;
	}

	@RequestMapping(value = "/board_view")
	public ModelAndView getBoardView(ModelAndView mv) {
		mv.setViewName("/board/board_view");
		return mv;
	}

	/**
	 * 
	 * @param id
	 * @param response
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/delete/{id}", method=RequestMethod.POST)
	public String deleteBoard(@PathVariable("id") Integer id, HttpServletRequest request) {
		Board current = boardService.selectOne(Board.newInstance(id));
		UserVO user = getUser();
		if (current == null || user == null || (current.getWriter() != user.getId() && !isAdmin(request))) {
			return new JSONObject().put("result", 0).toString();
		}
		List<PhotoInfo> photoList = photoInfoService.select(PhotoInfo.newInstance(id));
		List<FileInfo> fileList = fileInfoService.select(FileInfo.newInstance(id));
		
		int result = boardService.delete(Board.newInstance(id));
		if(result > 0) {
			List<File> files = new ArrayList<File>();
			String srcPath = new FileUtil().makeUserPath();
			if(photoList.size() > 0) {
				Iterator<PhotoInfo> iter = photoList.iterator();
				while(iter.hasNext()) {
					PhotoInfo photo = iter.next();
					File file = new File(srcPath + File.separator + photo.getNewFilename());
					files.add(file);
				}
			}
			if(fileList.size() > 0) {
				Iterator<FileInfo> iter = fileList.iterator();
				while(iter.hasNext()) {
					FileInfo info = iter.next();
					File file = new File(srcPath + File.separator + info.getNewFilename());
					files.add(file);
				}
			}
			if(files.size() > 0) {
				Iterator<File> iter = files.iterator();
				while(iter.hasNext()) {
					File file = iter.next();
					if(file.exists()) {
						file.delete();
					}
				}
			}
		}
		JSONObject json = new JSONObject();
		json.put("result", result);
		return json.toString();
	}
			
	@ResponseBody
	@RequestMapping(value="/editBoard", method=RequestMethod.POST)
	public String editBoard(Board board,
			@RequestParam(value="pictures", defaultValue="") Set<Integer> pictures,
			@RequestParam(value="files", defaultValue="") Set<Integer> files,
			@RequestParam(value="removedPictures", defaultValue="") Set<Integer> removedPictures,
			@RequestParam(value="removedFiles", defaultValue="") Set<Integer> removedFiles) {
		UserVO user = getUser();
		if (user == null || user.getId() <= 0 || board.getId() <= 0) {
			return new JSONObject().put("result", 0).toString();
		}
		board.setWriter(user.getId());
		int result = boardService.edit(board, pictures, files, removedPictures, removedFiles);
		return new JSONObject().put("result", result).toString();
	}
	@ResponseBody
	@RequestMapping(value="/insertBoard", method=RequestMethod.POST)
	public String writeBoard(Board board,
			@RequestParam(value="pictures", defaultValue="") Set<Integer> pictures,
			@RequestParam(value="files", defaultValue="") Set<Integer> files,
			HttpServletRequest request) {
		UserVO user = getUser();
		if (user == null || user.getId() <= 0 || board.getBoardType() < Board.TYPE_NOTICE
				|| board.getBoardType() > Board.TYPE_FREE
				|| (board.getBoardType() == Board.TYPE_NOTICE && !isAdmin(request))) {
			return new JSONObject().put("result", 0).toString();
		}
		board.setWriter(user.getId());
		int result = boardService.create(board, pictures, files);
		return new JSONObject().put("result", result).toString();
	}
}
