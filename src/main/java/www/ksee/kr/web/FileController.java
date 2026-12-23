package www.ksee.kr.web;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.imgscalr.Scalr;
import org.json.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import www.ksee.kr.util.FileUtil;
import www.ksee.kr.vo.FileInfo;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.UserVO;

@Controller
public class FileController extends KseeController {
	
	@ResponseBody
	@RequestMapping(value="/upload/file", method = {RequestMethod.GET, RequestMethod.POST})
	public Map uploadFile(MultipartHttpServletRequest request, 
    		HttpServletResponse response) {
		UserVO user = request.getUserPrincipal() == null ? null : getUser();
		Map<String, Object> map = new HashMap<String, Object>();
		
		Iterator<String> itr = request.getFileNames();
        MultipartFile mpf;
        if (itr.hasNext()) {
            mpf = request.getFile(itr.next());
            String newFilenameBase = UUID.randomUUID().toString();
            if (mpf == null || mpf.isEmpty() || mpf.getOriginalFilename() == null) {
                map.put("result", 0);
                return map;
            }
            String originalFileExtension = extensionOf(mpf.getOriginalFilename());
            String newFilename = newFilenameBase + originalFileExtension;
            String srcPath = new FileUtil().makeUserPath();
            //request.getSession().getServletContext().getRealPath("/upload");
			
			File newFile = new File(srcPath + "/" + newFilename);
            try {
                mpf.transferTo(newFile);
                FileInfo fileInfo = new FileInfo();
                if(user != null) {
                	fileInfo.setUploader(user.getId());
                }
                fileInfo.setName(mpf.getOriginalFilename());
                fileInfo.setNewFilename(newFilename);
                fileInfo.setSize((int)mpf.getSize());
                fileInfo.setContentType(mpf.getContentType());
                fileInfo.setUrl("");
                int result = fileInfoService.insert(fileInfo);
                fileInfo.setUrl(getWebappDir(request) + "/upload/get/" + fileInfo.getId());
                fileInfoService.update(fileInfo);
                map.put("url", fileInfo.getUrl());
                map.put("result", result);
                map.put("type", "file");
                map.put("file", fileInfo);
            }catch(IOException e) {
            	e.printStackTrace();
            	map.put("result", 0);
            }
        }
        
        return map;
	}
	
	@ResponseBody 
	@RequestMapping(value = "/upload/image", method = {RequestMethod.GET, RequestMethod.POST})
    public Map uploadImage(MultipartHttpServletRequest request, 
    		HttpServletResponse response) {
		UserVO user = request.getUserPrincipal() == null ? null : getUser();
		
		Map<String, Object> map = new HashMap<String, Object>();
		
		Iterator<String> itr = request.getFileNames();
        MultipartFile mpf;
        if (itr.hasNext()) {
            mpf = request.getFile(itr.next());
            String newFilenameBase = UUID.randomUUID().toString();
            if (mpf == null || mpf.isEmpty() || mpf.getOriginalFilename() == null) {
                map.put("result", 0);
                return map;
            }
            String originalFileExtension = extensionOf(mpf.getOriginalFilename());
            String newFilename = newFilenameBase + originalFileExtension;
            
            String srcPath = new FileUtil().makeUserPath();
			String contentType = mpf.getContentType();
			
			File newFile = new File(srcPath + File.separator + newFilename);
			
            try {
                mpf.transferTo(newFile);
                
                File thumbnailFile = makeThumbnail(newFile, newFilenameBase);
                
                PhotoInfo photo = new PhotoInfo();
                if(user != null) {
                	photo.setUploader(user.getId());
                }
                photo.setName(mpf.getOriginalFilename());
                photo.setThumbnailFilename(thumbnailFile.getName());
                photo.setNewFilename(newFilename);
                photo.setSize((int)mpf.getSize());
                photo.setThumbnailSize((int)thumbnailFile.length());
                photo.setContentType(contentType);
                
                photo.setUrl("");
                int result = photoInfoService.insert(photo);
                photo.setUrl(getWebappDir(request) +"/picture/"+photo.getId());
                photo.setThumbnailUrl(getWebappDir(request) + "/thumbnail/"+photo.getId());
                
                result = photoInfoService.update(photo);
                
                map.put("url", photo.getUrl());
                map.put("result", result);
                map.put("type", "image");
                map.put("file", photo);
            } catch(IOException e) {
                if (newFile.isFile()) newFile.delete();
                logger.info("Could not upload file " + e.getLocalizedMessage());
                map.put("result", 0);
            }
        }
        return map;
	}
	private String extensionOf(String name) {
		int dot = name.lastIndexOf('.');
		String extension = dot < 0 ? "" : name.substring(dot);
		return extension.matches("\\.[A-Za-z0-9]+") ? extension : "";
	}

	private File makeThumbnail(File originFile, String newFilenameBase)throws IOException{
		// 저장된 원본파일로부터 BufferedImage 객체를 생성합니다.
		// File originFile = new File(filePath);
		BufferedImage srcImg = ImageIO.read(originFile);
		if (srcImg == null) throw new IOException("Unsupported image format");
		// 썸네일의 너비와 높이 입니다. 
		int dw = 150, dh = 120; 
		// 원본 이미지의 너비와 높이 입니다. 
		int ow = srcImg.getWidth(); 
		int oh = srcImg.getHeight(); 
		// 원본 너비를 기준으로 하여 썸네일의 비율로 높이를 계산합니다. 
		int nw = ow; 
		int nh = Math.max(1, (ow * dh) / dw);
		// 계산된 높이가 원본보다 높다면 crop이 안되므로 
		// 원본 높이를 기준으로 썸네일의 비율로 너비를 계산합니다. 
		if(nh > oh) { 
			nw = (oh * dw) / dh; 
			nh = oh; 
		}
		// 계산된 크기로 원본이미지를 가운데에서 crop 합니다. 
		BufferedImage cropImg = Scalr.crop(srcImg, (ow-nw)/2, (oh-nh)/2, nw, nh);
		
		BufferedImage thumbnail = Scalr.resize(cropImg, dw, dh);
		
        String thumbnailFilename = newFilenameBase + "-thumbnail.png";
        File thumbnailFile = new File(originFile.getParent() + "/" + thumbnailFilename);
        ImageIO.write(thumbnail, "png", thumbnailFile);
        
        return thumbnailFile;
        
	}
	private String getWebappDir(HttpServletRequest request) {
		return request.getContextPath();
	}
	@RequestMapping(value = "/picture/{id}", method = RequestMethod.GET)
	public void picture(HttpServletResponse response, @PathVariable("id") int id) throws IOException {
		servePicture(response, id, false);
	}

	@RequestMapping(value = "/thumbnail/{id}", method = RequestMethod.GET)
	public void thumbnail(HttpServletResponse response, @PathVariable("id") int id) throws IOException {
		servePicture(response, id, true);
	}

	private void servePicture(HttpServletResponse response, int id, boolean thumbnail) throws IOException {
		PhotoInfo param = new PhotoInfo();
		param.setId(id);
		PhotoInfo photo = photoInfoService.selectOne(param);
		if (photo == null) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		sendFile(response, thumbnail ? photo.getThumbnailFilename() : photo.getNewFilename(),
				thumbnail ? "image/png" : photo.getContentType());
	}

	private void sendFile(HttpServletResponse response, String filename, String type) throws IOException {
		if (filename == null || !new File(filename).getName().equals(filename)) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		File file = new File(new FileUtil().makeUserPath(), filename);
		if (!file.isFile()) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		response.setContentType(type);
		response.setContentLengthLong(file.length());
		Files.copy(file.toPath(), response.getOutputStream());
	}

	/**
	 * 
	 * @param id
	 * @return
	 */
	@ResponseBody
	@RequestMapping(value="/delete/{which}/{id}", method = RequestMethod.POST)
	public String deleteFile(@PathVariable(value="id", required=true) Integer id,
			@PathVariable(value="which", required = true)String which) {
		JSONObject json = new JSONObject();
		String srcPath = new FileUtil().makeUserPath();
		
		if(which.equalsIgnoreCase("img")) {
			PhotoInfo photoInfo = new PhotoInfo();
			photoInfo.setId(id);
			photoInfo = photoInfoService.selectOne(photoInfo);
			
			int result = photoInfoService.delete(photoInfo);
			File targetFile = new File(srcPath + File.separator + photoInfo.getNewFilename());
			if(targetFile.exists()) {
				targetFile.delete();
			}
		}else if(which.equalsIgnoreCase("file")){
			FileInfo fileInfo = new FileInfo();
			fileInfo.setId(id);
			fileInfo = fileInfoService.selectOne(fileInfo);
			
			int result = fileInfoService.delete(fileInfo);
			File targetFile = new File(srcPath + File.separator + fileInfo.getNewFilename());
			if(targetFile.exists()) {
				targetFile.delete();
			}
		}
		return json.toString();
	}
	
	@RequestMapping(value = "/upload/get/{value}", method = RequestMethod.GET)
	public void get(HttpServletResponse response, @PathVariable("value") int value) throws IOException {
		FileInfo info = new FileInfo();
		info.setId(value);
		info = fileInfoService.selectOne(info);
		if (info == null) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		String encoded = URLEncoder.encode(info.getName(), "UTF-8").replace("+", "%20");
		response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
		sendFile(response, info.getNewFilename(), info.getContentType());
	}
}
