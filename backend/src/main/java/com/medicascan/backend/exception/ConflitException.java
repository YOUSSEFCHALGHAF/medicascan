package com.medicascan.backend.exception;

/** La donnée existe déjà (ex. e-mail déjà utilisé). */
public class ConflitException extends RuntimeException {

    public ConflitException(String message) {
        super(message);
    }
}