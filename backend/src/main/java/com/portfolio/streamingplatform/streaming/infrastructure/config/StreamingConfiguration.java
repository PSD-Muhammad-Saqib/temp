package com.portfolio.streamingplatform.streaming.infrastructure.config;

import com.portfolio.streamingplatform.streaming.application.StreamingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StreamingProperties.class)
public class StreamingConfiguration {
}
