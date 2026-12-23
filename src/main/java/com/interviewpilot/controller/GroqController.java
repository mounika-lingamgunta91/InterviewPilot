
package com.interviewpilot.controller;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
public class GroqController {

    @Value("${groq.api-key}")
    private String apiKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/api/groq/test")
    public String testGroq() {
        return "Groq Controller Working!";
    }

    @PostMapping("/api/groq/feedback")
    public String getFeedback(@RequestBody FeedbackRequest input)
            throws Exception {

        if (input.question() == null || input.question().isBlank()
                || input.answer() == null || input.answer().isBlank()) {
            throw new IllegalArgumentException(
                    "Question and answer are required.");
        }

        String prompt = "You are a helpful technical interview evaluator. "
                + "Evaluate the candidate's answer simply and fairly. "
                + "Give feedback, what is correct, what to improve, "
                + "and a sample better answer.\n\n"
                + "Question: " + input.question() + "\n"
                + "Candidate answer: " + input.answer();

        var requestBody = objectMapper.createObjectNode();
        requestBody.put("model", "openai/gpt-oss-120b");
        var messages = requestBody.putArray("messages");
        var message = messages.addObject();
        message.put("role", "user");
        message.put("content", prompt);

        String json = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
        
.uri(URI.create(
    "https://api.groq.com/openai/v1/chat/completions"))

                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(
                request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException(
                    "Groq API error (HTTP " + response.statusCode()
                            + "). Check the API configuration and model.");
        }

        JsonNode result = objectMapper.readTree(response.body());
        return result.path("choices").path(0)
                .path("message").path("content").asText();
    }

    public record FeedbackRequest(String question, String answer) {
    }
}
