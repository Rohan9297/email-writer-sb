package com.email.email_writer_sb;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

//import lombok.Data;

@Service

public class EmailGeneratorService {

    @Value("${gemini.api.key}")
    private String geminiapikey;
    @Value("${gemini.api.url}")
    private String geminiapiurl;

    private final WebClient webClient;

    public EmailGeneratorService(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public String genrateResponse(EmailGeneratorEntity emailGeneratorEntity) {

        // generate prompt:
        String prompt = genratePrompt(emailGeneratorEntity);
        // craft the request:

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[] {
                        Map.of("parts", new Object[] {
                                Map.of("text", prompt)
                        })
                });

        String response = webClient.post()
                .uri(geminiapiurl + "?key=" + geminiapikey)
                .header("content-type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        return extractResponse(response);
    }

    private String extractResponse(String response) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode rootNode = objectMapper.readTree(response);
            return rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

        } catch (Exception e) {
            return "Error processing message :" + e.getMessage();
        }
    }

    private String genratePrompt(EmailGeneratorEntity emailGeneratorEntity) {

        StringBuilder prompt = new StringBuilder();
        prompt.append(
                "generate professional email for the following email content. please don't generate the subject line");

        if (emailGeneratorEntity.getTone() != null && !emailGeneratorEntity.getTone().isEmpty()) {
            prompt.append("use a").append(emailGeneratorEntity.getTone()).append("tone");
        }
        prompt.append("\n original email is \n").append(emailGeneratorEntity.getEmailContent());

        return prompt.toString();

    }
}
