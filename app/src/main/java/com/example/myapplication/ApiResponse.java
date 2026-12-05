package com.example.myapplication;

public class ApiResponse<T> {
    private Integer unread_count;
    public Integer getUnreadCount() { return unread_count; }
    private MobileData.FeaturedMentorCriteria featured_criteria;
    public MobileData.FeaturedMentorCriteria getFeaturedCriteria() { return featured_criteria; }
    @com.google.gson.annotations.SerializedName("is_liked")
    private Boolean liked;

    @com.google.gson.annotations.SerializedName("like_count")
    private Integer likeCount;

    public Boolean getLiked() {
        return liked;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    private Integer comment_count;
    public Integer getCommentCount() { return comment_count; }

    private boolean has_more;

    public boolean hasMore() {
        return has_more;
    }

    private String code;

    public String getCode() {
        return code;
    }

    private boolean success;
    private String message;
    private T data;
    private Integer page;
    private Integer limit;
    private Integer total;
    private Integer totalPages;

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public Integer getPage() {
        return page;
    }

    public Integer getLimit() {
        return limit;
    }

    public Integer getTotal() {
        return total;
    }

    public Integer getTotalPages() {
        return totalPages;
    }
}
