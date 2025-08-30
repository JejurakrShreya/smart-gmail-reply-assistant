package com.email.writer_sb;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class EmailGeneratorService {

    private final WebClient webClient;

    public  EmailGeneratorService(WebClient webClient)
    {
        this.webClient=webClient;
    }
    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    public String generateEmailReply(EmailRequest emailRequest) throws JsonProcessingException {
        String prompt = buildPrompt(emailRequest);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );
        System.out.println("Calling: " + geminiApiUrl + " with key=" + geminiApiKey);
        System.out.println("Request body: " + new ObjectMapper().writeValueAsString(requestBody));

        String response = webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path(geminiApiUrl)
                        .queryParam("key", geminiApiKey)
                        .build())
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        return extractResponseContent(response);
    }

    private String extractResponseContent(String response) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(response);
            return rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();
        } catch (Exception e) {
            e.printStackTrace(); // Add this
            return "Error processing request: " + e.getMessage();
        }
    }


   /* private String buildPrompt(EmailRequest emailRequest) {

        StringBuilder prompt = new StringBuilder();

        prompt.append("Generate a professional email reply for the following email content");
        if(emailRequest.getTone() != null && !emailRequest.getTone().isEmpty())
        {
            prompt.append("Use a ").append(emailRequest.getTone()).append(" tone.");
        }
        prompt.append(("\nOriginal email :\n")).append(emailRequest.getEmailContent());
        return prompt.toString() ;
    }*/
   private String buildPrompt(EmailRequest emailRequest) {
       StringBuilder prompt = new StringBuilder();

       prompt.append("You are an AI that writes direct email replies.\n");
       prompt.append("Write a complete, professional email reply to the following message.\n");

       if (emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()) {
           prompt.append("Use a ").append(emailRequest.getTone()).append(" tone.\n");
       }

       prompt.append("Do not ask for more information.\n");
       prompt.append("Do not include explanations or multiple options.\n");
       prompt.append("Only output the final reply text.\n");

       prompt.append("\nOriginal email:\n")
               .append(emailRequest.getEmailContent());

       return prompt.toString();
   }

}