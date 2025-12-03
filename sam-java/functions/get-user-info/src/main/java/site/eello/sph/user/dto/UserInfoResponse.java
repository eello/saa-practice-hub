package site.eello.sph.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class UserInfoResponse {

    private Integer id;
    private String email;

    @JsonProperty("bookmarked_question_ids")
    private List<Integer> bookmarkedQuestionIds;

    public UserInfoResponse(Integer id, String email, List<Integer> bookmarkedQuestionIds) {
        this.id = id;
        this.email = email;
        this.bookmarkedQuestionIds = bookmarkedQuestionIds;
    }

    public Integer getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public List<Integer> getBookmarkedQuestionIds() {
        return bookmarkedQuestionIds;
    }
}
