package com.bank.parser.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import java.net.URI;

@Configuration
public class S3Config {
    @Bean
    public S3Client s3Client(@Value("${app.storage.endpoint:http://localhost:9000}") String endpoint,
                             @Value("${app.storage.region:us-east-1}") String region,
                             @Value("${app.storage.access-key:minio}") String accessKey,
                             @Value("${app.storage.secret-key:minio123}") String secretKey) {
        return S3Client.builder()
                .region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .forcePathStyle(true)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .build();
    }
}
