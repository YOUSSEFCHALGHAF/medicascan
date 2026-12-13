package com.medicascan.backend.exception;

/** Une règle de gestion est violée (ex. un admin qui désactive son propre compte). */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}