package com.byebye0316.core.upload.config;

import com.byebye0316.core.upload.props.UploadProp;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration
public class RustFsConfig {

    @Bean
    public S3Client rustFsS3Client(UploadProp prop) {
        return S3Client.builder()
                .endpointOverride(URI.create(prop.getEndpoint()))
                .region(Region.of(prop.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(prop.getAccessKey(), prop.getSecretKey())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .httpClient(ApacheHttpClient.builder().build())
                .build();
    }
}
