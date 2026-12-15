package com.medicascan.exception;

/** L'OCR ou le LLM local n'a pas pu répondre (Ollama arrêté, Tesseract mal configuré...). */
public class ServiceIaIndisponibleException extends RuntimeException {

    public ServiceIaIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}