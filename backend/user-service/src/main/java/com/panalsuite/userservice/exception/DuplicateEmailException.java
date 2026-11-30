package com.panalsuite.userservice.exception;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("Ya existe un usuario con el correo " + email);
    }
}