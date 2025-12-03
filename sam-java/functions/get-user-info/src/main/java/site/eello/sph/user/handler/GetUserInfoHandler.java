package site.eello.sph.user.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import site.eello.sph.infra.aws.cognito.CognitoService;
import site.eello.sph.user.dto.UserInfoResponse;
import site.eello.sph.quiz.service.QuizService;
import site.eello.sph.quiz.repository.BookmarkQuizRepository;
import site.eello.sph.util.CorsHeaderUtil;
import site.eello.sph.util.Headers;
import site.eello.sph.util.ObjectMapperUtil;

import java.util.List;

public class GetUserInfoHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final ObjectMapper objectMapper;
    private final CognitoService cognitoService;
    private final QuizService quizService;

    public GetUserInfoHandler() {
        this.objectMapper = ObjectMapperUtil.getObjectMapper();
        this.cognitoService = new CognitoService();
        this.quizService = new QuizService(null, BookmarkQuizRepository.getInstance());
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent apiGatewayProxyRequestEvent, Context context) {
        String authorization = apiGatewayProxyRequestEvent.getHeaders().get(Headers.AUTHORIZATION);
        String accessToken;

        if (authorization != null && authorization.startsWith("Bearer ")) {
            accessToken = authorization.substring(7);
        } else {
            throw new IllegalArgumentException("Authorization header is missing or is incorrect");
        }

        String email = cognitoService.getUserInfo(accessToken).get("email");
        List<Integer> bookmarkedQuizIds = quizService.getBookmarkedQuizIds(email, "saa-c03");
        UserInfoResponse userInfoResponse = new UserInfoResponse(1, email, bookmarkedQuizIds);

        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        try {
            return response.withStatusCode(200)
                    .withHeaders(CorsHeaderUtil.buildCorsHeader(apiGatewayProxyRequestEvent))
                    .withBody(objectMapper.writeValueAsString(userInfoResponse));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
