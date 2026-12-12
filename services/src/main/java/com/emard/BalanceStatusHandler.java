package com.emard;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public class BalanceStatusHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    // Initialisation du client S3 en dehors du handler (comme boto3.client('s3'))
    private final S3Client s3Client = S3Client.create();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        // 1. Préparer la requête getObject
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket("ibankingstatusapp01-s3bucketlogicalid8c3d636c-avql5j1rpglb")
                .key("accountStatus.json")
                .build();

        // 2. Récupérer l'objet en bytes puis le convertir en String UTF-8
        ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(getObjectRequest);
        String dataString = objectBytes.asString(StandardCharsets.UTF_8);

        // 3. Retourner la réponse API Gateway (statusCode 200, headers, body)
        return new APIGatewayProxyResponseEvent()
                .withStatusCode(200)
                .withHeaders(Map.of("Content-Type", "application/json"))
                .withBody(dataString);
    }
}
