package www.ksee.kr.vo;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public enum RegistrationStatus {
	UPCOMING, OPEN, CLOSED, UNAVAILABLE;

	// Both endpoints are full calendar days in Korea. Bad legacy dates must never open registration.
	public static RegistrationStatus on(Symposium event, LocalDate today) {
		if (event == null || !validPeriod(event.getApplyStart(), event.getApplyFinish())) {
			return UNAVAILABLE;
		}
		if (today.isBefore(LocalDate.parse(event.getApplyStart()))) return UPCOMING;
		if (today.isAfter(LocalDate.parse(event.getApplyFinish()))) return CLOSED;
		return OPEN;
	}

	public static boolean validPeriod(String start, String finish) {
		if (start == null || finish == null) return false;
		try {
			return !LocalDate.parse(start).isAfter(LocalDate.parse(finish));
		} catch (DateTimeParseException ex) {
			return false;
		}
	}
}
