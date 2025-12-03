package site.eello.sph.quiz.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import site.eello.sph.quiz.repository.QuizMetadataRepository;
import site.eello.sph.quiz.service.QuizService;
import site.eello.sph.util.CorsHeaderUtil;

import java.util.Optional;

public class GetQuizHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final QuizService quizService;

    public GetQuizHandler() {
        this.quizService = new QuizService(QuizMetadataRepository.getInstance(), null);
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent apiGatewayProxyRequestEvent, Context context) {
        String strQuizId = apiGatewayProxyRequestEvent.getPathParameters().get("quizId");

        String version = "saa-c03";
        int quizId = Integer.parseInt(strQuizId);

        Optional<String> jsonQuizInfo = quizService.getQuizInfo(version, quizId);

        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();

        jsonQuizInfo.ifPresentOrElse(quizInfo -> {
            response.withStatusCode(200)
                    .withHeaders(CorsHeaderUtil.buildCorsHeader(apiGatewayProxyRequestEvent))
                    .withBody(quizInfo);
        }, () -> response.withStatusCode(404));

        return response;
    }
}
