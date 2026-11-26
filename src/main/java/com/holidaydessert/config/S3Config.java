package com.holidaydessert.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
public class S3Config {
	
    private final S3Properties s3Properties;

    public S3Config(S3Properties s3Properties) {
        this.s3Properties = s3Properties;
    }

    @Bean
    AwsCredentialsProvider s3CredentialsProvider() {
        AwsBasicCredentials credentials = AwsBasicCredentials.create(
                s3Properties.getAccessKey(),
                s3Properties.getSecretKey()
        );
        return StaticCredentialsProvider.create(credentials);
    }

    @Bean
    S3Configuration s3Configuration() {
        return S3Configuration.builder()
                .pathStyleAccessEnabled(true)
                .build();
    }

    @Bean
	S3Client s3Client(AwsCredentialsProvider s3CredentialsProvider, S3Configuration s3Configuration) {
        return S3Client.builder()
                .region(Region.of(s3Properties.getRegion()))
                .credentialsProvider(s3CredentialsProvider)
//                .endpointOverride(URI.create(CommonConstant.VPC_ENDPOINT_URL))
                .serviceConfiguration(s3Configuration)
                .build();
    }

    @Bean
	S3Presigner s3Presigner(AwsCredentialsProvider s3CredentialsProvider, S3Configuration s3Configuration) {
        return S3Presigner.builder()
                .region(Region.of(s3Properties.getRegion()))
                .credentialsProvider(s3CredentialsProvider)
//                .endpointOverride(URI.create(CommonConstant.VPC_ENDPOINT_URL))
                .serviceConfiguration(s3Configuration)
                .build();
    }

}
