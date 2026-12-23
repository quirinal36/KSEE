package www.ksee.kr.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/** One image on a symposium page. Images are listed in sortOrder. */
@Getter
@Setter
@ToString
public class SymposiumPoster {
	public static final int SMALL = 1120;
	public static final int LARGE = 2240;

	int symposiumId;
	int sortOrder;
	String name;
	int width;
	int height;
	String description;
	String description_en;

	public String getSmallUrl() {
		return "/symposium/poster/" + SMALL + "/" + name;
	}

	public String getLargeUrl() {
		return "/symposium/poster/" + LARGE + "/" + name;
	}

	public int getSmallWidth() {
		return Math.min(SMALL, width);
	}
}
