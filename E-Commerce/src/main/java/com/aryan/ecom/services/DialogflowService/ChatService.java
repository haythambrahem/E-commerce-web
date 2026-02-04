package com.aryan.ecom.services.DialogflowService;

import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final DialogflowService dialogflowService;
    private final GeminiService geminiService;

    public ChatService(DialogflowService dialogflowService,
                       GeminiService geminiService) {
        this.dialogflowService = dialogflowService;
        this.geminiService = geminiService;
    }

    public String handleMessage(String message) {

        String dialogflowReply = dialogflowService.detectIntent(message);

        if (dialogflowReply != null && !dialogflowReply.isBlank()) {
            return dialogflowReply;
        }

        // Fallback to Gemini
        return geminiService.askGemini(
                "You are a flower shop assistant. Answer professionally: " + message
        );
    }
}

