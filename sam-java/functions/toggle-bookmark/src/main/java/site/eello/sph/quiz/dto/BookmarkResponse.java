package site.eello.sph.quiz.dto;

public class BookmarkResponse {

    private String version;
    private int quizId;
    private String status;

    public BookmarkResponse(String version, int quizId, String status) {
        this.version = version;
        this.quizId = quizId;
        this.status = status;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public int getQuizId() {
        return quizId;
    }

    public void setQuizId(int quizId) {
        this.quizId = quizId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
