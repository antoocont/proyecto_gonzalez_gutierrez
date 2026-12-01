package com.panalsuite.userservice.dto;

/** Expresiones regulares de los campos de usuario. */
public final class ValidationPatterns {

    /** Nombre: palabras de letras separadas por un espacio, guion o apóstrofo (ej. "José-Luis O'Higgins"). */
    public static final String NAME = "^\\p{L}+(?:[ '\\-]\\p{L}+)*$";

    /** Correo: usuario@dominio.extensión (la extensión con al menos 2 letras). */
    public static final String EMAIL = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    /** Contraseña: 8 a 64 caracteres sin espacios, con al menos una letra y un número. */
    public static final String PASSWORD = "^(?=.*\\p{L})(?=.*\\d)\\S{8,64}$";

    /** Equipo: palabras de letras o números separadas por un espacio o guion (ej. "Soporte TI"). */
    public static final String TEAM = "^[\\p{L}\\p{N}]+(?:[ \\-][\\p{L}\\p{N}]+)*$";

    private ValidationPatterns() {
    }
}
