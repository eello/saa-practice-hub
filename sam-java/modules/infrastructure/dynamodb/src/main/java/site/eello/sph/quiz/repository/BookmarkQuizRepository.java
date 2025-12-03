package site.eello.sph.quiz.repository;

import lombok.extern.slf4j.Slf4j;
import site.eello.sph.infra.aws.dynamodb.DynamoDbEnhancedTableFactory;
import site.eello.sph.quiz.model.BookmarkQuiz;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
public class BookmarkQuizRepository {

    private static final String TABLE_NAME = System.getenv("DYNAMODB_TBL_SPH_BOOKMARK");

    private static DynamoDbTable<BookmarkQuiz> table;

    private static BookmarkQuizRepository instance;

    private BookmarkQuizRepository() {
    }

    public static BookmarkQuizRepository getInstance() {
        if (instance == null) {
            table = DynamoDbEnhancedTableFactory.build(TABLE_NAME, BookmarkQuiz.class);
            instance = new BookmarkQuizRepository();
        }

        return instance;
    }

    public boolean isBookmarked(BookmarkQuiz bookmarkQuiz) {
        long startTime = System.currentTimeMillis();

        try {
            boolean exists = table.getItem(bookmarkQuiz) != null;

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("DynamoDB getItem (북마크 확인) - user: {}, version: {}, quizId: {}, exists: {}, {}ms",
                    bookmarkQuiz.getUserEmail(), bookmarkQuiz.getQuizVersion(),
                    bookmarkQuiz.getQuizId(), exists, elapsed);

            return exists;

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("DynamoDB getItem (북마크 확인) 실패 - user: {}, version: {}, quizId: {}, {}ms",
                    bookmarkQuiz.getUserEmail(), bookmarkQuiz.getQuizVersion(),
                    bookmarkQuiz.getQuizId(), elapsed, e);
            throw e;
        }
    }

    public void bookmark(BookmarkQuiz bookmarkQuiz) {
        long startTime = System.currentTimeMillis();

        try {
            table.putItem(bookmarkQuiz);

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("DynamoDB putItem (북마크 추가) - user: {}, version: {}, quizId: {}, {}ms",
                    bookmarkQuiz.getUserEmail(), bookmarkQuiz.getQuizVersion(),
                    bookmarkQuiz.getQuizId(), elapsed);

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("DynamoDB putItem (북마크 추가) 실패 - user: {}, version: {}, quizId: {}, {}ms",
                    bookmarkQuiz.getUserEmail(), bookmarkQuiz.getQuizVersion(),
                    bookmarkQuiz.getQuizId(), elapsed, e);
            throw e;
        }
    }

    public void unbookmark(BookmarkQuiz bookmarkQuiz) {
        long startTime = System.currentTimeMillis();

        try {
            table.deleteItem(bookmarkQuiz);

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("DynamoDB deleteItem (북마크 제거) - user: {}, version: {}, quizId: {}, {}ms",
                    bookmarkQuiz.getUserEmail(), bookmarkQuiz.getQuizVersion(),
                    bookmarkQuiz.getQuizId(), elapsed);

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("DynamoDB deleteItem (북마크 제거) 실패 - user: {}, version: {}, quizId: {}, {}ms",
                    bookmarkQuiz.getUserEmail(), bookmarkQuiz.getQuizVersion(),
                    bookmarkQuiz.getQuizId(), elapsed, e);
            throw e;
        }
    }

    public List<BookmarkQuiz> getAllBookmarksBy(String userEmail, String version) {
        long startTime = System.currentTimeMillis();

        try {
            QueryEnhancedRequest query = QueryEnhancedRequest.builder()
                    .queryConditional(
                            QueryConditional.keyEqualTo(k -> k.partitionValue(userEmail + "#" + version))
                    )
                    .scanIndexForward(true)
                    .build();

            List<BookmarkQuiz> bookmarks = table.query(query)
                    .items()
                    .stream()
                    .collect(Collectors.toList());

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("DynamoDB query (전체 북마크 조회) - user: {}, version: {}, count: {}, {}ms",
                    userEmail, version, bookmarks.size(), elapsed);

            return bookmarks;

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("DynamoDB query (전체 북마크 조회) 실패 - user: {}, version: {}, {}ms",
                    userEmail, version, elapsed, e);
            throw e;
        }
    }
}
