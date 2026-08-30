package com.shopmanagement.aiservice.service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LabLine;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LlmDraft;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.MedicineLine;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ValidateIssue;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ValidateResponse;

@Service
public class PrescriptionValidationService {

    public ValidateResponse validate(LlmDraft draft) {
        ValidateResponse res = new ValidateResponse();
        if (draft == null) {
            return res;
        }
        Set<String> meds = new HashSet<>();
        Set<String> labs = new HashSet<>();
        if (draft.medicines != null) {
            for (MedicineLine m : draft.medicines) {
                String key = norm(m.medicineName);
                if (!key.isEmpty() && !meds.add(key)) {
                    issue(res, "DUPLICATE_MEDICINE", "Duplicate medicine", m.medicineName);
                }
                if (blank(m.duration)) {
                    issue(res, "MISSING_DURATION", "Missing duration", m.medicineName);
                }
                if (blank(m.frequency) && blank(m.frequencyText)) {
                    issue(res, "MISSING_FREQUENCY", "Missing frequency", m.medicineName);
                }
                if (blank(m.dose) && blank(m.strength)) {
                    issue(res, "UNCLEAR_DOSAGE", "Unclear dosage", m.medicineName);
                }
                if (blank(m.instructions) && blank(m.timing)) {
                    issue(res, "INCOMPLETE_INSTRUCTIONS", "Incomplete instructions", m.medicineName);
                }
            }
        }
        if (draft.labTests != null) {
            for (LabLine t : draft.labTests) {
                String key = norm(t.testName);
                if (!key.isEmpty() && !labs.add(key)) {
                    issue(res, "DUPLICATE_LAB_TEST", "Duplicate lab test", t.testName);
                }
            }
        }
        return res;
    }

    private static void issue(ValidateResponse res, String code, String message, String field) {
        ValidateIssue i = new ValidateIssue();
        i.code = code;
        i.message = message;
        i.field = field;
        res.issues.add(i);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).trim();
    }
}
