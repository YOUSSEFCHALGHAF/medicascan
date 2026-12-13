package com.medicascan.backend.exception;

/** Une ressource demandée n'existe pas (patient, médicament...). */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}