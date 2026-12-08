package com.hourlyhire.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "hourlyhire.ai")
public class AiProperties {

    private boolean enabled = false;
    private String apiKey;
    private String model;
    private String baseUrl;
    private int timeoutSeconds = 30;
}
