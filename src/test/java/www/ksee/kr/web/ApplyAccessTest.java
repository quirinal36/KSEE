package www.ksee.kr.web;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

public class ApplyAccessTest {
    @Test public void sessionCanOnlyAccessVerifiedApplication() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("applyCsrf", ApplyAccess.token(request));
        ApplyAccess.verifyToken(request);
        ApplyAccess.grant(request, 42); ApplyAccess.require(request, 42);
    }
    @Test(expected=ResponseStatusException.class) public void rejectsAnotherId() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ApplyAccess.grant(request, 42); ApplyAccess.require(request, 43);
    }
    @Test(expected=ResponseStatusException.class) public void rejectsMissingToken() {
        ApplyAccess.verifyToken(new MockHttpServletRequest());
    }
    @Test(expected=ResponseStatusException.class) public void rejectsExpiredLookup() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ApplyAccess.grant(request, 42); request.getSession().setAttribute("verifiedApplyUntil", 0L);
        ApplyAccess.require(request, 42);
    }
}
