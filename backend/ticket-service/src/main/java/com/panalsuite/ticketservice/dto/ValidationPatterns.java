package com.panalsuite.ticketservice.dto;

/**
 * Expresiones regulares de los campos de texto. Solo aceptan letras (con tildes y ñ),
 * números y signos comunes, y exigen un mínimo de letras. Así se rechazan textos como
 * ".-.-.-.-" o "<script>".
 */
public final class ValidationPatterns {

    private static final String COMMON_CHARS = "[\\p{L}\\p{N}\\s.,;:¡!¿?()\\-_/#'\"%&°+@$*]+";

    /** Título y descripción: caracteres comunes y al menos 3 letras. */
    public static final String TEXT = "^(?=(?:[^\\p{L}]*\\p{L}){3})" + COMMON_CHARS + "$";

    /** Comentario: caracteres comunes y al menos 2 letras. */
    public static final String COMMENT = "^(?=(?:[^\\p{L}]*\\p{L}){2})" + COMMON_CHARS + "$";

    /** Sucursal: letras, números, espacios y . , ' # ° / - con al menos 3 letras. */
    public static final String BRANCH = "^(?=(?:[^\\p{L}]*\\p{L}){3})[\\p{L}\\p{N} .,'#°/\\-]+$";

    private ValidationPatterns() {
    }
}
