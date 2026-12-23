package www.ksee.kr.vo;

public class Paging {
	public static final int PAGE_SIZE_LIST = 10;
	public static final int PAGE_SIZE_CARD = 9;
	private String query;		// 검색어
	private int pageSize; 		// 게시 글 수
    private int firstPageNo; 	// 첫 번째 페이지 번호
    private int prevPageNo; 	// 이전 페이지 번호
    private int startPageNo; 	// 시작 페이지 (페이징 네비 기준)
    private int pageNo; 		// 페이지 번호
    private int endPageNo; 		// 끝 페이지 (페이징 네비 기준)
    private int nextPageNo; 	// 다음 페이지 번호
    private int finalPageNo; 	// 마지막 페이지 번호
    private int totalCount; 	// 게시 글 전체 수
    private int from;
    
    public Paging() {
    	this.makePaging();
    }
    
    public String getQuery() {
		return query;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	public int getFrom() {
		return from;
	}

	public void setFrom(int from) {
		this.from = from;
	}

	/**
     * @return the pageSize
     */
    public int getPageSize() {
        return pageSize;
    }

    /**
     * @param pageSize the pageSize to set
     */
    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    /**
     * @return the firstPageNo
     */
    public int getFirstPageNo() {
        return firstPageNo;
    }

    /**
     * @param firstPageNo the firstPageNo to set
     */
    public void setFirstPageNo(int firstPageNo) {
        this.firstPageNo = firstPageNo;
    }

    /**
     * @return the prevPageNo
     */
    public int getPrevPageNo() {
        return prevPageNo;
    }

    /**
     * @param prevPageNo the prevPageNo to set
     */
    public void setPrevPageNo(int prevPageNo) {
        this.prevPageNo = prevPageNo;
    }

    /**
     * @return the startPageNo
     */
    public int getStartPageNo() {
        return startPageNo;
    }

    /**
     * @param startPageNo the startPageNo to set
     */
    public void setStartPageNo(int startPageNo) {
        this.startPageNo = startPageNo;
    }

    /**
     * @return the pageNo
     */
    public int getPageNo() {
        return pageNo;
    }

    /**
     * @param pageNo the pageNo to set
     */
    public void setPageNo(int pageNo) {
        this.pageNo = pageNo;
    }

    /**
     * @return the endPageNo
     */
    public int getEndPageNo() {
        return endPageNo;
    }

    /**
     * @param endPageNo the endPageNo to set
     */
    public void setEndPageNo(int endPageNo) {
        this.endPageNo = endPageNo;
    }

    /**
     * @return the nextPageNo
     */
    public int getNextPageNo() {
        return nextPageNo;
    }

    /**
     * @param nextPageNo the nextPageNo to set
     */
    public void setNextPageNo(int nextPageNo) {
        this.nextPageNo = nextPageNo;
    }

    /**
     * @return the finalPageNo
     */
    public int getFinalPageNo() {
        return finalPageNo;
    }

    /**
     * @param finalPageNo the finalPageNo to set
     */
    public void setFinalPageNo(int finalPageNo) {
        this.finalPageNo = finalPageNo;
    }

    /**
     * @return the totalCount
     */
    public int getTotalCount() {
        return totalCount;
    }

    /**
     * @param totalCount the totalCount to set
     */
    public void setTotalCount(int totalCount) {
        this.totalCount = Math.max(0, totalCount);
        this.makePaging();
    }

    private void makePaging() {
        if (pageSize <= 0) pageSize = PAGE_SIZE_CARD;
        finalPageNo = totalCount == 0 ? 0 : (totalCount - 1) / pageSize + 1;
        firstPageNo = 1;
        pageNo = Math.max(1, Math.min(pageNo, finalPageNo));
        from = (pageNo - 1) * pageSize;
        startPageNo = ((pageNo - 1) / 10) * 10 + 1;
        endPageNo = Math.min(startPageNo + 9, finalPageNo);
        prevPageNo = Math.max(1, pageNo - 1);
        nextPageNo = pageNo < finalPageNo ? pageNo + 1 : pageNo;
    }
}
