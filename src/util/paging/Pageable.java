package util.paging;

public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    public Pageable(int pageNumber, int pageSize) {
        if(pageNumber<0){
            throw new IllegalArgumentException("pageNumber must be greater than 0");
        }
        if (pageSize<= 0){
            throw new IllegalArgumentException("pageSize must be greater than 0");
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    public int getPageNumber() {
        return pageNumber;
    }
    public int getPageSize() {
        return pageSize;
    }

}
