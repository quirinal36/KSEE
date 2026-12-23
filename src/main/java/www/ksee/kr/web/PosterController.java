package www.ksee.kr.web;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

import javax.servlet.http.HttpServletResponse;

import org.json.JSONObject;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import www.ksee.kr.util.PosterFiles;
import www.ksee.kr.vo.SymposiumPoster;

@Controller
public class PosterController extends KseeController {
	private final PosterFiles files = new PosterFiles();

	/** Only stores the image. It appears on the symposium page once the edit form is saved. */
	@ResponseBody
	@PostMapping(value = "/admin/symposium/poster", produces = "application/json; charset=utf8")
	public String upload(@RequestParam("file") MultipartFile file) {
		try (InputStream input = file.getInputStream()) {
			SymposiumPoster poster = files.save(input);
			return new JSONObject().put("result", 1)
					.put("name", poster.getName()).put("url", poster.getSmallUrl()).toString();
		} catch (IOException | RuntimeException ex) {
			logger.warning("Could not store poster: " + ex);
			return new JSONObject().put("result", 0)
					.put("msg", "이미지를 올리지 못했습니다. RGB 색상의 JPG 또는 PNG 파일인지 확인해 주세요.").toString();
		}
	}

	@GetMapping("/symposium/poster/{size}/{name:.+}")
	public void poster(@PathVariable("size") int size, @PathVariable("name") String name,
			HttpServletResponse response) throws IOException {
		File file = files.find(size, name);
		if (file == null) {
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		response.setContentType(name.endsWith(".webp") ? "image/webp" : "image/jpeg");
		response.setContentLengthLong(file.length());
		// A changed poster always gets a new name.
		response.setHeader("Cache-Control", "public, max-age=31536000, immutable");
		Files.copy(file.toPath(), response.getOutputStream());
	}
}
