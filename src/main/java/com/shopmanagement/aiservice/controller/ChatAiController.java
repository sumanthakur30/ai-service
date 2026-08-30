package com.shopmanagement.aiservice.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.shopmanagement.aiservice.service.ChatAiService;
import com.shopmanagement.aiservice.service.ChatAiService.ChatRequest;
import com.shopmanagement.aiservice.service.ChatAiService.ChatResponse;

@RestController
@RequestMapping("/ai")
public class ChatAiController {

    private final ChatAiService service;

    public ChatAiController(ChatAiService service) {
        this.service = service;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        return service.chat(request);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(60_000L);
        Thread worker = new Thread(() -> {
            try {
                service.stream(request, chunk -> {
                    try {
                        emitter.send(chunk);
                    } catch (Exception ignored) {
                        emitter.complete();
                    }
                });
                emitter.complete();
            } catch (Exception ex) {
                emitter.completeWithError(ex);
            }
        });
        worker.setDaemon(true);
        worker.start();
        return emitter;
    }
}
