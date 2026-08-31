package com.shopmanagement.aiservice.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopmanagement.aiservice.service.SummaryAiService;
import com.shopmanagement.aiservice.service.SummaryAiService.IpdNoteRequest;
import com.shopmanagement.aiservice.service.SummaryAiService.IpdNoteResponse;
import com.shopmanagement.aiservice.service.SummaryAiService.LabSummaryRequest;
import com.shopmanagement.aiservice.service.SummaryAiService.LabSummaryResponse;
import com.shopmanagement.aiservice.service.SummaryAiService.PatientSummaryRequest;
import com.shopmanagement.aiservice.service.SummaryAiService.PatientSummaryResponse;

@RestController
@RequestMapping("/ai")
public class SummaryAiController {

    private final SummaryAiService service;

    public SummaryAiController(SummaryAiService service) {
        this.service = service;
    }

    @PostMapping("/patient-summary")
    public PatientSummaryResponse patientSummary(@RequestBody PatientSummaryRequest request) {
        return service.patientSummary(request);
    }

    @PostMapping("/lab-report/summary")
    public LabSummaryResponse labSummary(@RequestBody LabSummaryRequest request) {
        return service.labSummary(request);
    }

    @PostMapping("/ipd/note-draft")
    public IpdNoteResponse ipdNote(@RequestBody IpdNoteRequest request) {
        return service.ipdNote(request);
    }
}
