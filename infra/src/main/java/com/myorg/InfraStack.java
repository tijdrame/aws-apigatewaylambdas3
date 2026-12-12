package com.myorg;

import software.amazon.awscdk.CfnOutput;
import software.amazon.awscdk.RemovalPolicy;
import software.amazon.awscdk.services.apigateway.LambdaIntegration;
import software.amazon.awscdk.services.apigateway.LambdaRestApi;
import software.amazon.awscdk.services.apigateway.Resource;
import software.amazon.awscdk.services.iam.ManagedPolicy;
import software.amazon.awscdk.services.iam.Role;
import software.amazon.awscdk.services.iam.ServicePrincipal;
import software.amazon.awscdk.services.lambda.Code;
import software.amazon.awscdk.services.lambda.Function;
import software.amazon.awscdk.services.lambda.Runtime;
import software.amazon.awscdk.services.s3.Bucket;
import software.amazon.awscdk.services.s3.BucketProps;
import software.constructs.Construct;
import software.amazon.awscdk.Stack;
import software.amazon.awscdk.StackProps;

import java.util.List;
import java.util.Map;
// import software.amazon.awscdk.Duration;
// import software.amazon.awscdk.services.sqs.Queue;

public class InfraStack extends Stack {
    public InfraStack(final Construct scope, final String id) {
        this(scope, id, null);
    }

    public InfraStack(final Construct scope, final String id, final StackProps props) {
        super(scope, id, props);

        BucketProps bucketProps = BucketProps.builder()
                //.bucketName("balancestatus0125")
                .versioned(false)
                .publicReadAccess(false)
                .removalPolicy(RemovalPolicy.DESTROY)
                .build();
        Bucket bucket = new Bucket(this, "s3bucketlogicalid", bucketProps);

        // 2. Création du rôle IAM (ex: pour une fonction Lambda ou EC2)
        Role myRole = Role.Builder.create(this, "iambalancerole")
                .roleName("bakingLambdaRole")
                .assumedBy(new ServicePrincipal("lambda.amazonaws.com"))
                .managedPolicies(List.of(
                        ManagedPolicy.fromAwsManagedPolicyName("service-role/AWSLambdaBasicExecutionRole")
                ))
                .build();

        // 3. Donner les permissions du bucket à ce rôle
        bucket.grantReadWrite(myRole); // ou bucket.grantRead(myRole) / bucket.grantPut(myRole)

        Function lambdaFunction = Function.Builder.create(this, "MyBankingFunction")
                .role(myRole)
                .runtime(Runtime.JAVA_25)
                .handler("com.emard.BalanceStatusHandler::handleRequest")
                .code(Code.fromAsset("../services/target/banking-1.0-SNAPSHOT.jar"))
                .memorySize(512)
                .environment(Map.of(
                        "BUCKET_NAME", bucket.getBucketName()
                ))
                .build();
        // 4. API Gateway REST exposant la Lambda
        LambdaRestApi api = LambdaRestApi.Builder.create(this, "BankingRestApi")
                .restApiName("BankingRestApiService")
                .handler(lambdaFunction)
                .proxy(false) // false permet de définir des routes précises (ex: GET /status)
                .build();

        // Ajout de la route GET /status
        Resource statusResource = api.getRoot().addResource("status");
        statusResource.addMethod("GET", new LambdaIntegration(lambdaFunction));

        // Afficher l'URL complète de l'endpoint après cdk deploy
        CfnOutput.Builder.create(this, "StatusEndpointUrl")
                .value(api.getUrl() + "status")
                .build();


    }
}
