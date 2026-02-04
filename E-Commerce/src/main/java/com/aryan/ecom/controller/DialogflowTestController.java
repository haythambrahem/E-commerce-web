package com.aryan.ecom.controller;

import com.aryan.ecom.services.DialogflowService.DialogflowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class DialogflowTestController {

    private final DialogflowService dialogflowService;

    public DialogflowTestController(DialogflowService dialogflowService) {
        this.dialogflowService = dialogflowService;
    }

    @GetMapping
    public String test() {
        return dialogflowService.detectIntent("hello");
    }
}

