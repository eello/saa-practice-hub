package site.eello.sph.quiz.model;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnore;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbBean
public class BookmarkQuiz {

    private String userEmailQuizVer;
    private Integer quizId;

    private String userEmail;
    private String quizVersion;

    public static BookmarkQuiz of(String userEmail, String version, int quizId) {
        BookmarkQuiz bookmarkQuiz = new BookmarkQuiz();
        bookmarkQuiz.userEmailQuizVer = userEmail + "#" + version;
        bookmarkQuiz.quizId = quizId;
        bookmarkQuiz.userEmail = userEmail;
        bookmarkQuiz.quizVersion = version;
        return bookmarkQuiz;
    }

    @DynamoDbPartitionKey
    public String getUserEmailQuizVer() {
        return userEmailQuizVer;
    }

    public void setUserEmailQuizVer(String userEmailQuizVer) {
        this.userEmailQuizVer = userEmailQuizVer;
    }

    @DynamoDbSortKey
    public Integer getQuizId() {
        return quizId;
    }

    public void setQuizId(Integer quizId) {
        this.quizId = quizId;
    }

    @DynamoDbIgnore
    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    @DynamoDbIgnore
    public String getQuizVersion() {
        return quizVersion;
    }

    public void setQuizVersion(String quizVersion) {
        this.quizVersion = quizVersion;
    }

    @Override
    public String toString() {
        return "BookmarkQuiz{" +
                "userEmail='" + userEmailQuizVer + '\'' +
                ", quizId=" + quizId +
                '}';
    }
}
