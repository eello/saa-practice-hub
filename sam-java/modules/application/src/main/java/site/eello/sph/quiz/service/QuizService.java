package site.eello.sph.quiz.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import site.eello.sph.infra.aws.s3.S3Service;
import site.eello.sph.quiz.model.BookmarkQuiz;
import site.eello.sph.quiz.model.QuizMetadata;
import site.eello.sph.quiz.repository.BookmarkQuizRepository;
import site.eello.sph.quiz.repository.QuizMetadataRepository;

import java.util.List;
import java.util.Optional;

@Slf4j
public class QuizService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private QuizMetadataRepository quizMetadataRepository;
    private BookmarkQuizRepository bookmarkQuizRepository;

    public QuizService(QuizMetadataRepository quizMetadataRepository, BookmarkQuizRepository bookmarkQuizRepository) {
        this.quizMetadataRepository = quizMetadataRepository;
        this.bookmarkQuizRepository = bookmarkQuizRepository;
    }

    /**
     * 특정 버전의 퀴즈 문제 정보를 조회합니다.
     * <p>
     * DynamoDB에서 문제 메타데이터를 조회한 후, S3에서 실제 문제 내용을 가져옵니다.
     * 조회된 JSON에 해당 버전의 전체 문제 개수를 추가하여 반환합니다.
     *
     * @param version 문제 버전 (예: saa-c03)
     * @param quizId  문제 번호
     * @return 문제 정보가 포함된 JSON 문자열 (Optional)
     * @throws IllegalArgumentException version이 null이거나 quizId가 1 미만인 경우
     */
    public Optional<String> getQuizInfo(String version, int quizId) {
        // 파라미터 검증
        if (version == null) {
            log.error("version이 null입니다");
            throw new IllegalArgumentException("version cannot be null");
        }

        if (quizId < 1) {
            log.error("유효하지 않은 quizId: {}", quizId);
            throw new IllegalArgumentException("quizId cannot be less than 1");
        }

        log.info("퀴즈 조회 - version: {}, quizId: {}", version, quizId);

        try {
            // DynamoDB에서 메타데이터 조회
            Optional<QuizMetadata> optionalQuizMetadata = quizMetadataRepository.get(version, quizId);

            if (optionalQuizMetadata.isEmpty()) {
                log.warn("퀴즈를 찾을 수 없음 - version: {}, quizId: {}", version, quizId);
                return Optional.empty();
            }

            QuizMetadata quizMetadata = optionalQuizMetadata.get();

            // S3에서 문제 정보 읽기
            String jsonQuizInfo = S3Service.readObject(quizMetadata.getBucket(), quizMetadata.getKey());

            // JSON 파싱 및 전체 문제 개수 추가
            ObjectNode jsonNode = (ObjectNode) objectMapper.readTree(jsonQuizInfo);
            int maxQuizId = quizMetadataRepository.getMaxQuizId(version);
            jsonNode.put("total_question_count", maxQuizId);
            jsonQuizInfo = objectMapper.writeValueAsString(jsonNode);

            log.info("퀴즈 조회 완료 - version: {}, quizId: {}", version, quizId);

            return Optional.of(jsonQuizInfo);

        } catch (JsonProcessingException e) {
            log.error("JSON 파싱 실패 - version: {}, quizId: {}", version, quizId, e);
            throw new RuntimeException("퀴즈 정보 JSON 파싱 중 오류 발생", e);
        } catch (Exception e) {
            log.error("퀴즈 조회 실패 - version: {}, quizId: {}", version, quizId, e);
            throw e;
        }
    }

    /**
     * 사용자의 퀴즈 북마크를 토글합니다.
     * <p>
     * 북마크가 이미 존재하면 제거하고, 존재하지 않으면 추가합니다.
     *
     * @param userEmail 사용자 이메일
     * @param version   문제 버전 (예: saa-c03)
     * @param quizId    문제 번호
     * @return 북마크 추가 시 1, 제거 시 -1
     * @throws IllegalArgumentException userEmail, version이 null이거나 quizId가 1 미만인 경우
     */
    public int toggleBookmark(String userEmail, String version, int quizId) {
        // 파라미터 검증
        if (userEmail == null || version == null) {
            log.error("필수 파라미터 누락 - userEmail: {}, version: {}", userEmail, version);
            throw new IllegalArgumentException("userEmail and version cannot be null");
        }

        if (quizId < 1) {
            log.error("유효하지 않은 quizId: {}", quizId);
            throw new IllegalArgumentException("quizId cannot be less than 1");
        }

        log.info("북마크 토글 - userEmail: {}, version: {}, quizId: {}", userEmail, version, quizId);

        try {
            BookmarkQuiz bookmarkQuiz = BookmarkQuiz.of(userEmail, version, quizId);
            boolean isBookmarked = bookmarkQuizRepository.isBookmarked(bookmarkQuiz);

            int result;
            if (isBookmarked) {
                bookmarkQuizRepository.unbookmark(bookmarkQuiz);
                result = -1;
            } else {
                bookmarkQuizRepository.bookmark(bookmarkQuiz);
                result = 1;
            }

            log.info("북마크 토글 완료 - action: {}", result == 1 ? "추가" : "제거");

            return result;

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("북마크 토글 실패 - userEmail: {}, version: {}, quizId: {}",
                    userEmail, version, quizId, e);
            throw new RuntimeException("북마크 토글 중 오류 발생", e);
        }
    }

    /**
     * 사용자가 특정 버전에서 북마크한 퀴즈 번호 목록을 조회합니다.
     *
     * @param userEmail 사용자 이메일
     * @param version   퀴즈 버전 (예: saa-c03)
     * @return 북마크된 퀴즈 번호 리스트 (오름차순)
     * @throws IllegalArgumentException userEmail 또는 version이 null인 경우
     */
    public List<Integer> getBookmarkedQuizIds(String userEmail, String version) {
        // 파라미터 검증
        if (userEmail == null || version == null) {
            log.error("필수 파라미터 누락 - userEmail: {}, version: {}", userEmail, version);
            throw new IllegalArgumentException("userEmail and version cannot be null");
        }

        log.info("북마크 목록 조회 - userEmail: {}, version: {}", userEmail, version);

        try {
            List<Integer> quizIds = bookmarkQuizRepository.getAllBookmarksBy(userEmail, version)
                    .stream()
                    .map(BookmarkQuiz::getQuizId)
                    .sorted()
                    .toList();

            log.info("북마크 목록 조회 완료 - count: {}", quizIds.size());

            return quizIds;

        } catch (Exception e) {
            log.error("북마크 목록 조회 실패 - userEmail: {}, version: {}", userEmail, version, e);
            throw e;
        }
    }
}
