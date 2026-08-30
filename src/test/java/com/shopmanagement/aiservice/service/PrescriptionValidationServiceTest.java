package com.shopmanagement.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LabLine;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LlmDraft;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.MedicineLine;

class PrescriptionValidationServiceTest {

    private final PrescriptionValidationService service = new PrescriptionValidationService();

    @Test
    void flagsMissingDurationFrequencyAndDuplicates() {
        LlmDraft draft = new LlmDraft();
        MedicineLine a = new MedicineLine();
        a.medicineName = "Paracetamol";
        MedicineLine b = new MedicineLine();
        b.medicineName = "Paracetamol";
        draft.medicines = List.of(a, b);
        LabLine t1 = new LabLine();
        t1.testName = "CBC";
        LabLine t2 = new LabLine();
        t2.testName = "CBC";
        draft.labTests = List.of(t1, t2);

        var res = service.validate(draft);
        assertTrue(res.issues.stream().anyMatch(i -> "MISSING_DURATION".equals(i.code)));
        assertTrue(res.issues.stream().anyMatch(i -> "MISSING_FREQUENCY".equals(i.code)));
        assertTrue(res.issues.stream().anyMatch(i -> "DUPLICATE_MEDICINE".equals(i.code)));
        assertTrue(res.issues.stream().anyMatch(i -> "DUPLICATE_LAB_TEST".equals(i.code)));
        assertTrue(res.draftOnly);
    }
}
