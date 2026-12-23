package www.ksee.kr.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import www.ksee.kr.dao.SymposiumDetailDAO;
import www.ksee.kr.vo.PhotoInfo;
import www.ksee.kr.vo.SymposiumDetail;

@Component("symposoumDetailService")
public class SymposiumDetailService implements DataService<SymposiumDetail> {
	@Autowired
	SymposiumDetailDAO dao;
	
	@Override
	public int insert(SymposiumDetail input) {
		return dao.insert(input);
	}

	@Override
	public int update(SymposiumDetail input) {
		return dao.update(input);
	}

	@Override
	public int delete(SymposiumDetail input) {
		return dao.delete(input);
	}

	@Override
	public List<SymposiumDetail> select() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<SymposiumDetail> select(SymposiumDetail input) {
		return dao.select(input);
	}

	@Override
	public SymposiumDetail selectOne(SymposiumDetail input) {
		return dao.selectOne(input);
	}

	@Override
	public int count(SymposiumDetail input) {
		return dao.count(input);
	}
	public String selectTypeTitle(SymposiumDetail input) {
		return dao.selectTypeTitle(input);
	}
	public String selectSymposiumTitle(SymposiumDetail input) {
		return dao.selectSymposiumTitle(input);
	}
	@Transactional
	public int save(SymposiumDetail detail, Set<Integer> pictures, Set<Integer> removed) {
		if (detail.getId() > 0) {
			if (dao.update(detail) == 0) {
				SymposiumDetail current = dao.selectOne(detail);
				if (current == null || current.getId() != detail.getId()) return 0;
			}
		} else if (dao.insert(detail) == 0 || detail.getId() <= 0) {
			throw new IllegalStateException("Missing symposium detail");
		}
		Set<Integer> additions = new HashSet<>(pictures);
		for (PhotoInfo photo : dao.selectPhotos(detail)) {
			additions.remove(photo.getId());
			if (removed.contains(photo.getId()) && !pictures.contains(photo.getId())) {
				dao.detachPhoto(detail, photo.getId());
			}
		}
		for (int id : additions) {
			if (dao.attachPhoto(detail, id) != 1) {
				throw new IllegalStateException("Could not attach symposium photo");
			}
		}
		return 1;
	}

	public List<PhotoInfo> selectPhotos(SymposiumDetail input) {
		return dao.selectPhotos(input);
	}
}
