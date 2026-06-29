package com.BAM.parcflow.utilisateur;

public class CompteInactifException extends RuntimeException {
    public CompteInactifException(String message) {
        super(message);
    }
}