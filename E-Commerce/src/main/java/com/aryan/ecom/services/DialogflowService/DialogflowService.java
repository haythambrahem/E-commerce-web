package com.aryan.ecom.services.DialogflowService;

import com.google.cloud.dialogflow.v2.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import java.util.UUID;

@Service
public class DialogflowService {

    @Value("${dialogflow.project-id}")
    private String projectId;

    @Value("${dialogflow.language-code}")
    private String languageCode;

    public String detectIntent(String text) {
        System.out.println("Dialogflow input: " + text); // 🔹 debug

        try (SessionsClient sessionsClient = SessionsClient.create()) {

            String sessionId = UUID.randomUUID().toString();
            SessionName session = SessionName.of(projectId, sessionId);

            TextInput input = TextInput.newBuilder()
                    .setText(text)
                    .setLanguageCode(languageCode)
                    .build();

            QueryInput queryInput = QueryInput.newBuilder()
                    .setText(input)
                    .build();

            DetectIntentResponse response =
                    sessionsClient.detectIntent(session, queryInput);

            String reply = response.getQueryResult().getFulfillmentText();
            System.out.println("Dialogflow reply: " + reply); // 🔹 debug

            return reply != null && !reply.isEmpty() ? reply : "Sorry, I couldn't understand your question 🌸";

        } catch (Exception e) {
            e.printStackTrace(); // 🔥 très important pour voir l’erreur réelle
            return "Error contacting Dialogflow 🌸";
        }
    }
}
