package site.eello.sph.quiz.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import site.eello.sph.quiz.dto.BookmarkRequest;
import site.eello.sph.quiz.dto.BookmarkResponse;
import site.eello.sph.quiz.service.QuizService;
import site.eello.sph.quiz.repository.BookmarkQuizRepository;
import site.eello.sph.util.CorsHeaderUtil;
import site.eello.sph.util.ObjectMapperUtil;

public class BookmarkQuizHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final ObjectMapper objectMapper;
    private final QuizService quizService;

    public BookmarkQuizHandler() {
        this.objectMapper = ObjectMapperUtil.getObjectMapper();
        this.quizService = new QuizService(null, BookmarkQuizRepository.getInstance());
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent apiGatewayProxyRequestEvent, Context context) {
        String jsonBody = apiGatewayProxyRequestEvent.getBody();
        String strQuizId = apiGatewayProxyRequestEvent.getPathParameters().get("quizId");

        String userEmail;
        String version = "saa-c03";
        int quizId = Integer.parseInt(strQuizId);

        try {
            BookmarkRequest bookmarkRequest = objectMapper.readValue(jsonBody, BookmarkRequest.class);
            userEmail = bookmarkRequest.getEmail();

            int toggled = quizService.toggleBookmark(userEmail, version, quizId);
            BookmarkResponse responseBody = new BookmarkResponse(version, quizId, toggled == 1 ? "added" : "removed");

            APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
            return response.withStatusCode(200)
                    .withHeaders(CorsHeaderUtil.buildCorsHeader(apiGatewayProxyRequestEvent))
                    .withBody(objectMapper.writeValueAsString(responseBody));

        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
