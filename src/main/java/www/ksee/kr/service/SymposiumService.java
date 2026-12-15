package www.ksee.kr.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import www.ksee.kr.dao.SymposiumDAO;
import www.ksee.kr.vo.RegistrationStatus;
import www.ksee.kr.vo.Symposium;
import www.ksee.kr.vo.SymposiumDetail;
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
	public int insert(Symposium input) {
		return validDates(input) ? dao.insert(input) : 0;
	}

	@Override
	public int update(Symposium input) {
		return validDates(input) ? dao.update(input) : 0;
	}

	@Override
	public int delete(Symposium input) {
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
