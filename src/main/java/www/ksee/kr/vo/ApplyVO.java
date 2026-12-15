package www.ksee.kr.vo;

import java.util.Date;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ApplyVO extends Paging{
	int id;
	int sympId;
	int memberType;
	int isSpeaker;
	int national;
	String username;
	String classification;
	String level;
	String telephone;
	String email;
	String domain;
	int fileId;
	Date mdate;
	int status;
	String filename;
	String nationalCustom = "";
	
	@Override
	public String toString() {
		return "ApplyVO{id=" + id + ", sympId=" + sympId + "}";
	}
}
