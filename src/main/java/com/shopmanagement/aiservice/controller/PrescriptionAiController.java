package com.shopmanagement.aiservice.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LlmDraft;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ParseRequest;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ParseResponse;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ValidateResponse;
import com.shopmanagement.aiservice.service.PrescriptionAiService;

@RestController
@RequestMapping("/ai/prescription")
public class PrescriptionAiController {

    private final PrescriptionAiService service;

    public PrescriptionAiController(PrescriptionAiService service) {
        this.service = service;
    }

    @PostMapping("/parse")
    public ParseResponse parse(@RequestBody ParseRequest request) {
        return service.parse(request);
    }

    @PostMapping("/improve")
    public ParseResponse improve(@RequestBody ParseRequest request) {
        return service.improve(request);
    }

    @PostMapping("/validate")
    public ValidateResponse validate(@RequestBody LlmDraft draft) {
        return service.validate(draft);
    }
}
