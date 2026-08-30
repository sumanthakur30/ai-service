package com.shopmanagement.aiservice.stt;

import org.springframework.stereotype.Component;

@Component
public class BrowserSpeechRecognitionProvider implements SpeechToTextProvider {

    @Override
    public String id() {
        return "BROWSER";
    }

    @Override
    public boolean available() {
        return true;
    }
}
