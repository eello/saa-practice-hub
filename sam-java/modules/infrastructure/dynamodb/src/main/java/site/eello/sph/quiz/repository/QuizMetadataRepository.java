package site.eello.sph.quiz.repository;

import lombok.extern.slf4j.Slf4j;
import site.eello.sph.infra.aws.dynamodb.DynamoDbEnhancedTableFactory;
import site.eello.sph.quiz.model.QuizMetadata;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

import java.util.Optional;

@Slf4j
public class QuizMetadataRepository {

    private static final String TABLE_NAME = System.getenv("DYNAMODB_TBL_SPH_QUIZ");

    private static DynamoDbTable<QuizMetadata> table;
    private static QuizMetadataRepository instance;

    private QuizMetadataRepository() {}

    public static QuizMetadataRepository getInstance() {
        if (instance == null) {
            table = DynamoDbEnhancedTableFactory.build(TABLE_NAME, QuizMetadata.class);
            instance = new QuizMetadataRepository();
        }

        return instance;
    }

    public Optional<QuizMetadata> get(String version, Integer quizId) {
        if (version == null || quizId == null) {
            log.error("필수 파라미터 누락 - version: {}, quizId: {}", version, quizId);
            throw new IllegalArgumentException("version(Partition Key), quizId(Sorted Key) must not be null");
        }

        long startTime = System.currentTimeMillis();

        try {
            Key key = Key.builder()
                    .partitionValue(version)
                    .sortValue(quizId)
                    .build();

            QuizMetadata quizMetadata = table.getItem(key);

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("DynamoDB getItem - version: {}, quizId: {}, found: {}, {}ms",
                    version, quizId, quizMetadata != null, elapsed);

            return Optional.ofNullable(quizMetadata);

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("DynamoDB getItem 실패 - version: {}, quizId: {}, {}ms",
                    version, quizId, elapsed, e);
            throw e;
        }
    }

    public int getMaxQuizId(String version) {
        if (version == null) {
            log.error("필수 파라미터 누락 - version: {}", version);
            throw new IllegalArgumentException("version(Partition Key) must not be null");
        }

        long startTime = System.currentTimeMillis();

        try {
            QueryConditional queryConditional = QueryConditional.keyEqualTo(k -> k.partitionValue(version));

            Optional<QuizMetadata> maxQuiz = table.query(r -> r.queryConditional(queryConditional)
                            .scanIndexForward(false)
                            .limit(1))
                    .items()
                    .stream()
                    .findFirst();

            int maxQuizId = maxQuiz.map(QuizMetadata::getQuizId).orElse(-1);

            long elapsed = System.currentTimeMillis() - startTime;
            log.debug("DynamoDB query maxQuizId - version: {}, result: {}, {}ms",
                    version, maxQuizId, elapsed);

            return maxQuizId;

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            log.error("DynamoDB query 실패 - version: {}, {}ms", version, elapsed, e);
            throw e;
        }
    }
}
