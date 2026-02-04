package com.aryan.ecom.controller;

import com.aryan.ecom.dto.chatDto.ChatRequest;
import com.aryan.ecom.dto.chatDto.ChatResponse;
import com.aryan.ecom.services.DialogflowService.ChatService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "http://localhost:4200")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String reply = chatService.handleMessage(request.getMessage());
        return new ChatResponse(reply);
    }
}


