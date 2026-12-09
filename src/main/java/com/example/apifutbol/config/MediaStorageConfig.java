package com.example.apifutbol.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration
public class MediaStorageConfig {
    @Bean
    @ConditionalOnProperty(name = "app.media.storage", havingValue = "s3")
    S3Client mediaS3Client(@Value("${app.media.s3.region:us-east-2}") String region) {
        return S3Client.builder().region(Region.of(region)).build();
    }
}
