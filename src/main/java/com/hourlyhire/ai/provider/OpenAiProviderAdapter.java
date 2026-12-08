
package com.hourlyhire.ai.provider;

import com.hourlyhire.ai.config.AiProperties;
import com.hourlyhire.ai.exception.AiProviderException;
import com.hourlyhire.shared.enums.ErrorCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiProviderAdapter implements AiProvider {

    private static final Logger log =
            LoggerFactory.getLogger(OpenAiProviderAdapter.class);

    private final AiProperties aiProperties;
    private final RestClient restClient;

    public OpenAiProviderAdapter(AiProperties aiProperties) {

        this.aiProperties = aiProperties;

        int timeout = aiProperties.getTimeoutSeconds() > 0
                ? aiProperties.getTimeoutSeconds()
                : 30;

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(timeout));
        requestFactory.setReadTimeout(Duration.ofSeconds(timeout));

        String baseUrl = aiProperties.getBaseUrl();

        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.groq.com/openai/v1";
        }

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE
                )
                .build();

        log.info("HourlyHire AI provider adapter initialized.");
    }

    @Override
    public String generateText(String prompt) {

        boolean apiKeyConfigured =
                aiProperties.getApiKey() != null
                        && !aiProperties.getApiKey().isBlank();

        boolean modelConfigured =
                aiProperties.getModel() != null
                        && !aiProperties.getModel().isBlank();

        log.info("HourlyHire AI enabled: {}", aiProperties.isEnabled());
        log.info("AI API key configured: {}", apiKeyConfigured);
        log.info("AI model configured: {}", modelConfigured);

        if (!aiProperties.isEnabled()) {
            throw new AiProviderException(
                    ErrorCode.AI_CONFIGURATION_ERROR,
                    "AI functionality is currently disabled."
            );
        }

        if (!apiKeyConfigured) {
            throw new AiProviderException(
                    ErrorCode.AI_CONFIGURATION_ERROR,
                    "AI API key is not configured. Check the configured API key environment variable."
            );
        }

        if (!modelConfigured) {
            throw new AiProviderException(
                    ErrorCode.AI_CONFIGURATION_ERROR,
                    "AI model is not configured."
            );
        }

        if (prompt == null || prompt.isBlank()) {
            throw new AiProviderException(
                    ErrorCode.VALIDATION_FAILED,
                    "AI prompt cannot be empty."
            );
        }

        try {

            // Prepare Groq Chat Completions request

            Map<String, Object> requestBody = Map.of(
                    "model", aiProperties.getModel(),
                    "messages", List.of(
                            Map.of(
                                    "role", "user",
                                    "content", prompt
                            )
                    ),
                    "stream", false
            );

            log.info(
                    "Sending AI request. Model: {}",
                    aiProperties.getModel()
            );

            // Send request to Groq

            Map<?, ?> response = restClient.post()
                    .uri("/chat/completions")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + aiProperties.getApiKey()
                    )
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                throw new AiProviderException(
                        ErrorCode.AI_PROVIDER_ERROR,
                        "Empty response received from AI provider."
                );
            }

            // Extract generated response

            String generatedText = extractOutputText(response);

            log.info("AI response received successfully.");

            return generatedText;

        } catch (AiProviderException exception) {

            throw exception;

        } catch (RestClientResponseException exception) {

            int statusCode = exception.getStatusCode().value();

            String responseBody =
                    exception.getResponseBodyAsString();

            log.error(
                    "AI provider returned HTTP status: {}",
                    statusCode
            );

            throw mapProviderException(
                    statusCode,
                    exception,
                    responseBody
            );

        } catch (ResourceAccessException exception) {

            if (isTimeout(exception)) {

                log.error("AI provider request timed out.");

                throw new AiProviderException(
                        ErrorCode.AI_PROVIDER_TIMEOUT,
                        "AI provider request timed out.",
                        exception
                );
            }

            log.error(
                    "AI provider connection failed. Exception type: {}",
                    exception.getClass().getSimpleName()
            );

            throw new AiProviderException(
                    ErrorCode.AI_PROVIDER_UNAVAILABLE,
                    "Unable to connect to the AI provider.",
                    exception
            );

        } catch (RestClientException exception) {

            log.error(
                    "AI provider communication failed. Exception type: {}",
                    exception.getClass().getSimpleName()
            );

            throw new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "Unable to communicate with the AI provider.",
                    exception
            );
        }
    }

    // Map provider HTTP errors

    private AiProviderException mapProviderException(
            int statusCode,
            Throwable cause,
            String responseBody
    ) {

        if (statusCode == 400) {
            return new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "AI provider rejected the request. Check the model and request configuration.",
                    cause
            );
        }

        if (statusCode == 401) {
            return new AiProviderException(
                    ErrorCode.AI_CONFIGURATION_ERROR,
                    "AI provider authentication failed. Verify the API key.",
                    cause
            );
        }

        if (statusCode == 403) {
            return new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "AI provider access is forbidden. Check account and model permissions.",
                    cause
            );
        }

        if (statusCode == 404) {
            return new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "AI endpoint or model was not found. Check the base URL and model ID.",
                    cause
            );
        }

        if (statusCode == 413) {
            return new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "AI request is too large.",
                    cause
            );
        }

        if (statusCode == 429) {

            if (responseBody != null
                    && (responseBody.contains("rate_limit_exceeded")
                    || responseBody.contains("rate_limit"))) {

                return new AiProviderException(
                        ErrorCode.AI_RATE_LIMIT_EXCEEDED,
                        "AI provider rate limit reached. Please try again later.",
                        cause
                );
            }

            return new AiProviderException(
                    ErrorCode.AI_RATE_LIMIT_EXCEEDED,
                    "AI provider usage limit reached. Check your available free-tier quota.",
                    cause
            );
        }

        if (statusCode == 408) {
            return new AiProviderException(
                    ErrorCode.AI_PROVIDER_TIMEOUT,
                    "AI provider request timed out.",
                    cause
            );
        }

        if (statusCode >= 500) {
            return new AiProviderException(
                    ErrorCode.AI_PROVIDER_UNAVAILABLE,
                    "AI provider service is temporarily unavailable.",
                    cause
            );
        }

        return new AiProviderException(
                ErrorCode.AI_PROVIDER_ERROR,
                "AI provider request failed with HTTP status "
                        + statusCode + ".",
                cause
        );
    }

    // Detect timeout exceptions

    private boolean isTimeout(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof SocketTimeoutException) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    // Extract text from Groq Chat Completions response

    private String extractOutputText(Map<?, ?> response) {

        Object choicesObject = response.get("choices");

        if (!(choicesObject instanceof List<?> choices)
                || choices.isEmpty()) {

            throw new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "No choices found in AI provider response."
            );
        }

        Object firstChoice = choices.get(0);

        if (!(firstChoice instanceof Map<?, ?> choiceMap)) {

            throw new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "Invalid choice received from AI provider."
            );
        }

        Object messageObject = choiceMap.get("message");

        if (!(messageObject instanceof Map<?, ?> messageMap)) {

            throw new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "No message found in AI provider response."
            );
        }

        Object contentObject = messageMap.get("content");

        if (!(contentObject instanceof String generatedText)
                || generatedText.isBlank()) {

            throw new AiProviderException(
                    ErrorCode.AI_PROVIDER_ERROR,
                    "No generated text found in AI provider response."
            );
        }

        return generatedText.trim();
    }
}
