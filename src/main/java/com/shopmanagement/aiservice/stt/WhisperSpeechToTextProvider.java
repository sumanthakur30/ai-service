package com.shopmanagement.aiservice.stt;

import org.springframework.stereotype.Component;

/** Placeholder for self-hosted Whisper. Not used until WHISPER_BASE_URL is configured. */
@Component
public class WhisperSpeechToTextProvider implements SpeechToTextProvider {

    @Override
    public String id() {
        return "WHISPER";
    }

    @Override
    public boolean available() {
        return false;
    }
}
