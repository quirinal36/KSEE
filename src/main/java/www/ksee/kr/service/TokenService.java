package www.ksee.kr.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import www.ksee.kr.dao.TokenDAO;
import www.ksee.kr.vo.EmailToken;
import www.ksee.kr.vo.UserVO;

@Component("tokenService")
public class TokenService implements DataService<EmailToken> {
	@Autowired
	TokenDAO dao;
	@Autowired
	private UserService users;

	public boolean validResetLink(EmailToken input) {
		if (input.getUserId() <= 0 || input.getToken() == null || input.getToken().isEmpty()) return false;
		EmailToken stored = dao.selectOne(input);
		return stored != null && stored.isValidToken(input.getToken());
	}

	@Transactional
	public int resetPassword(int userId, String token, String password) {
		EmailToken link = EmailToken.newInstance(userId, token);
		link.setIsPwd(EmailToken.IS_PWD);
		if (!validResetLink(link) || dao.delete(link) != 1) return 0;
		UserVO user = UserVO.newInstanse(userId);
		user.setPassword(password);
		if (users.update(user) != 1) throw new IllegalStateException("Failed to update password");
		// After a successful change, invalidate any earlier password links for the same member.
		link.setToken(null);
		dao.delete(link);
		return 1;
	}
	
	@Override
	public int insert(EmailToken input) {
		return dao.insert(input);
	}

	@Override
	public int update(EmailToken input) {
		return dao.update(input);
	}

	@Override
	public int delete(EmailToken input) {
		return dao.delete(input);
	}

	@Override
	public List<EmailToken> select() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<EmailToken> select(EmailToken input) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public EmailToken selectOne(EmailToken input) {
		return dao.selectOne(input);
	}

	@Override
	public int count(EmailToken input) {
		// TODO Auto-generated method stub
		return 0;
	}

}
