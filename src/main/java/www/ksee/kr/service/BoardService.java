package www.ksee.kr.service;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import www.ksee.kr.dao.BoardDAO;
import www.ksee.kr.dao.FileInfoDAO;
import www.ksee.kr.dao.PhotoInfoDAO;
import www.ksee.kr.util.FileUtil;
import www.ksee.kr.vo.Board;
import www.ksee.kr.vo.FileInfo;
import www.ksee.kr.vo.PhotoInfo;

@Component("boardService")
public class BoardService implements DataService<Board>{
	@Autowired
	BoardDAO dao;
	@Autowired
	private PhotoInfoDAO photos;
	@Autowired
	private FileInfoDAO attachments;
	
	@Override
	public int insert(Board input) {
		return dao.insert(input);
	}

	@Override
	public int update(Board input) {
		return dao.update(input);
	}

	public void incrementViewCount(int id) {
		dao.incrementViewCount(id);
	}

	@Transactional
	public int create(Board board, Set<Integer> pictures, Set<Integer> files) {
		int result = dao.insert(board);
		if (result == 0) return 0;
		if (board.getId() <= 0) throw new IllegalStateException("Missing board id");
		attach(board, pictures, files);
		return result;
	}

	private void attach(Board board, Set<Integer> newPictures, Set<Integer> newFiles) {
		if (!newPictures.isEmpty() && dao.attachPictures(board, newPictures) != newPictures.size()) {
			throw new IllegalStateException("Could not attach all board photos");
		}
		if (!newFiles.isEmpty() && dao.attachFiles(board, newFiles) != newFiles.size()) {
			throw new IllegalStateException("Could not attach all board files");
		}
	}

	@Transactional
	public int edit(Board board, Set<Integer> pictures, Set<Integer> files,
			Set<Integer> removedPictures, Set<Integer> removedFiles) {
		if (dao.update(board) == 0) {
			// 사진만 바꾼 경우 DB 설정에 따라 본문 갱신 건수가 0일 수 있다.
			Board current = dao.selectOne(board);
			if (current == null || current.getWriter() != board.getWriter()) return 0;
		}

		// 다른 편집 창에서 추가된 항목은 유지하고, 이 글에서 직접 삭제한 항목만 처리한다.
		List<String> discarded = new ArrayList<>();
		Set<Integer> newPictures = new HashSet<>(pictures);
		for (PhotoInfo photo : photos.select(PhotoInfo.newInstance(board.getId()))) {
			newPictures.remove(photo.getId());
			if (removedPictures.contains(photo.getId()) && !pictures.contains(photo.getId())) {
				photos.delete(photo);
				discarded.add(photo.getNewFilename());
				discarded.add(photo.getThumbnailFilename());
			}
		}
		Set<Integer> newFiles = new HashSet<>(files);
		for (FileInfo file : attachments.select(FileInfo.newInstance(board.getId()))) {
			newFiles.remove(file.getId());
			if (removedFiles.contains(file.getId()) && !files.contains(file.getId())) {
				attachments.delete(file);
				discarded.add(file.getNewFilename());
			}
		}

		attach(board, newPictures, newFiles);
		if (!discarded.isEmpty()) deleteAfterCommit(discarded);
		return 1;
	}

	private void deleteAfterCommit(List<String> filenames) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				String directory = new FileUtil().makeUserPath();
				for (String name : filenames) {
					if (name == null || !new File(name).getName().equals(name)) continue;
					File file = new File(directory, name);
					if (file.isFile() && !file.delete()) {
						LoggerFactory.getLogger(BoardService.class).warn("Could not delete upload {}", name);
					}
				}
			}
		});
	}

	@Override
	public int delete(Board input) {
		return dao.delete(input);
	}

	@Override
	public List<Board> select() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<Board> select(Board input) {
		return dao.select(input);
	}

	@Override
	public Board selectOne(Board input) {
		return dao.selectOne(input);
	}

	@Override
	public int count(Board input) {
		return dao.count(input);
	}

}
