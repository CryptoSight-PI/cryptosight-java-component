package school.sptech.config;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

public class S3Provider {

    public static S3Client criarClient() {
        String accessKey = Config.get("AWS_ACCESS_KEY_ID");
        String secretKey = Config.get("AWS_SECRET_ACCESS_KEY");
        String sessionToken = Config.get("AWS_SESSION_TOKEN");

        AwsCredentials credenciais= AwsSessionCredentials.create(accessKey, secretKey, sessionToken);;



        return S3Client.builder()
                .region(Region.of(Config.get("AWS_REGION")))
                .credentialsProvider(StaticCredentialsProvider.create(credenciais))
                .build();
    }
}
