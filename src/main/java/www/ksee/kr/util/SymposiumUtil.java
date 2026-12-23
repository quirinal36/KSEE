package www.ksee.kr.util;

import java.util.ArrayList;
import java.util.List;

import www.ksee.kr.service.SymposiumDetailService;
import www.ksee.kr.service.SymposiumService;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.SymposiumDetail;
import www.ksee.kr.vo.SymposiumTypes;

public class SymposiumUtil {
	
	public Symposium insert(SymposiumService service, Symposium symposium) {
		service.insert(symposium);
		return symposium;
	}
	public int update(SymposiumService service, Symposium symposium) {
		return service.update(symposium);
	}
	public List<Symposium> search(SymposiumService service, Symposium symposium){
		if(symposium.getPageNo() == 0) {
			symposium.setPageNo(1);
		}
		int total = service.count(symposium);
		symposium.setPageSize(10);
		symposium.setTotalCount(total);
		
		List<Symposium> result = new ArrayList<Symposium>();
		result = service.select(symposium);
		
		return result;
	}
	
	public Symposium selectOne(SymposiumService service, Integer id) {
		Symposium param = new Symposium();
		param.setId(id);
		Symposium result = service.selectOne(param);
		return result;
	}
	
	public List<SymposiumTypes> getSymposiumDetailTypes(SymposiumService service){
		List<SymposiumTypes> types = service.selectSymposiumTypes();
		return types;
	}
	
	public SymposiumDetail getSymposiumDetail(SymposiumDetailService service, SymposiumDetail detail) {
		return service.selectOne(detail);
	}
	
	public List<SymposiumDetail> getSymposiumDetails(SymposiumDetailService service, SymposiumDetail detail) {
		return service.select(detail);
	}
	
	public String getSymposiumTitle(SymposiumDetailService service, SymposiumDetail detail) {
		return service.selectSymposiumTitle(detail);
	}
	public String getTypeTitle(SymposiumDetailService service, SymposiumDetail detail) {
		return service.selectTypeTitle(detail);
	}
	public int deleteSymposiumDetail(SymposiumDetailService service, SymposiumDetail detail) {
		return service.delete(detail);
	}
	public List<PhotoInfo> selectPhotos(SymposiumDetailService service, SymposiumDetail detail) {
		return service.selectPhotos(detail);
	}
}
