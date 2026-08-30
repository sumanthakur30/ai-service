package com.shopmanagement.aiservice.stt;

/**
 * Speech is converted to text before the LLM. Browser Web Speech is the default client path.
 * Whisper can be added later without changing prescription parse APIs.
 */
public interface SpeechToTextProvider {

    String id();

    boolean available();
}
