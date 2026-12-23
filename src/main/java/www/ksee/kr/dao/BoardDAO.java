package www.ksee.kr.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import www.ksee.kr.vo.Board;

@Repository("BoardDAO")
public class BoardDAO implements DataAccess<Board>{
	@Autowired
	private SqlSessionTemplate sqlSession;
	private final String namespace = "board_sql";
	
	@Override
	public int insert(Board input) {
		return sqlSession.insert(namespace+".insert", input);
	}

	@Override
	public int update(Board input) {
		return sqlSession.update(namespace +".update", input);
	}

	public void incrementViewCount(int id) {
		sqlSession.update(namespace + ".incrementViewCount", id);
	}

	public int attachPictures(Board board, Set<Integer> ids) {
		return sqlSession.update(namespace + ".attachPictures", uploadParams(board, ids));
	}

	public int attachFiles(Board board, Set<Integer> ids) {
		return sqlSession.update(namespace + ".attachFiles", uploadParams(board, ids));
	}

	private Map<String, Object> uploadParams(Board board, Set<Integer> ids) {
		Map<String, Object> params = new HashMap<>();
		params.put("board", board);
		params.put("ids", ids);
		return params;
	}

	@Override
	public int delete(Board input) {
		return sqlSession.delete(namespace +".delete", input);
	}

	@Override
	public List<Board> select() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Board> select(Board input) {
		return sqlSession.selectList(namespace +".select", input);
	}

	@Override
	public Board selectOne(Board input) {
		return sqlSession.selectOne(namespace +".selectOne", input);
	}

	@Override
	public int count(Board input) {
		return sqlSession.selectOne(namespace+".count", input);
	}

}
