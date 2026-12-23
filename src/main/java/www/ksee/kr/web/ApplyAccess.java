package www.ksee.kr.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Keeps the existing name/phone lookup flow, but binds its result to the session. */
public final class ApplyAccess {
    private ApplyAccess() {}
    public static String token(HttpServletRequest request) {
        HttpSession session = request.getSession();
        synchronized (session) {
            if (session.getAttribute("applyCsrf") == null) session.setAttribute("applyCsrf", UUID.randomUUID().toString());
            return (String) session.getAttribute("applyCsrf");
        }
    }
    public static void verifyToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute("applyCsrf");
        String supplied = request.getParameter("applyCsrf");
        if (expected == null || supplied == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "신청 화면을 새로 열어 주세요.");
    }
    public static void grant(HttpServletRequest request, int id) {
        request.getSession().setAttribute("verifiedApplyId", id);
        request.getSession().setAttribute("verifiedApplyUntil", System.currentTimeMillis() + 15 * 60 * 1000L);
    }
    public static void require(HttpServletRequest request, int id) {
        if (request.isUserInRole("ADMIN")) return;
        if (!Integer.valueOf(id).equals(verifiedId(request)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "참가신청 조회를 먼저 진행해 주세요.");
    }
    /** Returns the application this session has looked up, or null once the lookup has expired. */
    public static Integer verifiedId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object verified = session == null ? null : session.getAttribute("verifiedApplyId");
        Long until = session == null ? null : (Long) session.getAttribute("verifiedApplyUntil");
        return until == null || until < System.currentTimeMillis() ? null : (Integer) verified;
    }
    /** Remembers who uploaded a file, because the application form sends its id back as plain input. */
    public static void uploaded(HttpServletRequest request, int fileId) {
        HttpSession session = request.getSession(false);
        if (session == null) return;
        synchronized (session) {
            Set<Integer> files = new HashSet<>(uploads(session));
            files.add(fileId);
            session.setAttribute("uploadedFileIds", files);
        }
    }
    public static boolean hasUploaded(HttpServletRequest request, int fileId) {
        HttpSession session = request.getSession(false);
        return session != null && uploads(session).contains(fileId);
    }
    @SuppressWarnings("unchecked")
    private static Set<Integer> uploads(HttpSession session) {
        Object files = session.getAttribute("uploadedFileIds");
        return files == null ? new HashSet<>() : (Set<Integer>) files;
    }
}
