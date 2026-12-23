package www.ksee.kr.service;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import www.ksee.kr.dao.SymposiumDAO;
import www.ksee.kr.util.PosterFiles;
import www.ksee.kr.vo.RegistrationStatus;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.SymposiumPoster;
import www.ksee.kr.vo.SymposiumTypes;

@Component("symposiumService")
public class SymposiumService implements DataService<Symposium> {
	private final SymposiumDAO dao;
	private final Clock clock;

	@Autowired
	public SymposiumService(SymposiumDAO dao, Clock registrationClock) {
		this.dao = dao;
		this.clock = registrationClock;
	}

	public boolean validDates(Symposium event) {
		return RegistrationStatus.validPeriod(event.getStartDate(), event.getFinishDate())
				&& RegistrationStatus.validPeriod(event.getApplyStart(), event.getApplyFinish());
	}

	// Show an open event first, otherwise the next registration on this page.
	public Symposium featured(List<Symposium> events) {
		return events.stream()
				.filter(event -> event.getRegistrationStatus() == RegistrationStatus.OPEN
						|| event.getRegistrationStatus() == RegistrationStatus.UPCOMING)
				.min(Comparator.comparing((Symposium event) -> event.getRegistrationStatus() != RegistrationStatus.OPEN)
						.thenComparing(Symposium::getApplyStart))
				.orElse(null);
	}
	
	@Override
	@Transactional
	public int insert(Symposium input) {
		if (!validDates(input)) return 0;
		int result = dao.insert(input);
		savePosters(input);
		return result;
	}

	@Override
	@Transactional
	public int update(Symposium input) {
		if (!validDates(input)) return 0;
		int result = dao.update(input);
		if (result > 0) savePosters(input);
		return result;
	}

	public List<SymposiumPoster> selectPosters(int symposiumId) {
		return dao.selectPosters(symposiumId);
	}

	private void savePosters(Symposium event) {
		if (!event.isPostersSubmitted()) return;
		Map<String, SymposiumPoster> saved = dao.selectPosters(event.getId()).stream()
				.collect(Collectors.toMap(SymposiumPoster::getName, Function.identity(), (first, second) -> first));
		dao.deletePosters(event.getId());
		if (event.getPosters() == null) return;
		int order = 1;
		for (SymposiumPoster poster : event.getPosters()) {
			SymposiumPoster current = saved.get(poster.getName());
			if (current != null) {
				poster.setWidth(current.getWidth());
				poster.setHeight(current.getHeight());
			} else {
				measure(poster);
			}
			poster.setDescription(description(poster.getDescription()));
			poster.setDescription_en(description(poster.getDescription_en()));
			poster.setSymposiumId(event.getId());
			poster.setSortOrder(order++);
			dao.insertPoster(poster);
		}
	}

	private void measure(SymposiumPoster poster) {
		try {
			if (new PosterFiles().measure(poster)) return;
		} catch (IOException ex) {
			throw new IllegalArgumentException("포스터 이미지를 읽지 못했습니다. 다시 올려 주세요.", ex);
		}
		throw new IllegalArgumentException("포스터 이미지를 찾지 못했습니다. 다시 올려 주세요.");
	}

	private String description(String text) {
		String value = text == null ? "" : text.trim();
		if (value.length() > 300) throw new IllegalArgumentException("이미지 설명은 300자까지 입력할 수 있습니다.");
		return value;
	}

	@Override
	@Transactional
	public int delete(Symposium input) {
		dao.deletePosters(input.getId());
		return dao.delete(input);
	}

	@Override
	public List<Symposium> select() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Symposium> select(Symposium input) {
		List<Symposium> events = dao.select(input);
		LocalDate today = LocalDate.now(clock);
		for (Symposium event : events) {
			event.setRegistrationStatus(RegistrationStatus.on(event, today));
		}
		return events;
	}

	@Override
	public Symposium selectOne(Symposium input) {
		Symposium event = dao.selectOne(input);
		if (event != null) {
			event.setRegistrationStatus(RegistrationStatus.on(event, LocalDate.now(clock)));
		}
		return event;
	}

	public boolean openForSubmission(int symposiumId) {
		Symposium event = dao.lockForRegistration(symposiumId);
		return RegistrationStatus.on(event, LocalDate.now(clock)) == RegistrationStatus.OPEN;
	}

	@Override
	public int count(Symposium input) {
		return dao.count(input);
	}
	public List<SymposiumTypes> selectSymposiumTypes(){
		return dao.selectSymposiumTypes();
	}
	public int updateViewCnt(Symposium input) {
		return dao.updateViewCnt(input);
	}
	/*
	public SymposiumDetail selectSymposiumDetail(SymposiumDetail detail) {
		return dao.selectSymposiumDetail(detail);
	}
	public List<SymposiumDetail> selectSymposiumDetails(SymposiumDetail detail) {
		return dao.selectSymposiumDetails(detail);
	}
	public SymposiumDetail selectSymposiumTitle(SymposiumDetail detail) {
		return dao.selectSymposiumTitle(detail);
	}
	public int deleteSymposiumDetail(SymposiumDetail detail) {
		return dao.deleteSymposiumDetail(detail);
	}
	public int updateSymposiumDetail(){}
	*/
}
