package com.bank.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestionnaire global des exceptions HTTP.
 *
 * <p>
 * Centralise la gestion des erreurs pour toute l'application (pattern AOP).
 * Garantit que chaque réponse d'erreur respecte un format JSON cohérent.
 * </p>
 *
 * <p>
 * Format de réponse uniforme :
 * </p>
 * 
 * <pre>
 * {
 *   "timestamp": "2026-04-11T14:30:00",
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "VALIDATION_ERROR",
 *   "details": { "fieldName": "message d'erreur" }
 * }
 * </pre>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ============================================================
    // ERREURS DE VALIDATION (@Valid / @Validated)
    // ============================================================

    /**
     * Gère les erreurs de validation des DTOs (annotation {@code @Valid}).
     * Retourne une map structurée {@code field → message} au lieu d'une chaîne
     * brute.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex) {

        // Collecte de TOUTES les erreurs par champ (pas seulement la première)
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            fieldErrors.put(field, message);
        });

        return buildResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", fieldErrors);
    }

    // ============================================================
    // ERREURS MÉTIER (RuntimeException)
    // ============================================================

    /**
     * Gère les exceptions métier levées par le service.
     * Le code d'erreur (préfixe du message) détermine le statut HTTP retourné.
     *
     * <p>
     * Mapping des codes :
     * </p>
     * <ul>
     * <li>{@code ACCOUNT_NOT_FOUND} → 404 Not Found</li>
     * <li>{@code EMAIL_ALREADY_EXISTS} → 409 Conflict</li>
     * <li>{@code INSUFFICIENT_FUNDS} → 400 Bad Request</li>
     * <li>{@code ACCOUNT_NOT_ACTIVE} → 403 Forbidden</li>
     * <li>Autre → 500 Internal Server Error</li>
     * </ul>
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException ex) {
        String message = ex.getMessage();
        HttpStatus status = resolveHttpStatus(message);
        return buildResponse(status, message != null ? message : "INTERNAL_ERROR", null);
    }

    // ============================================================
    // MÉTHODES UTILITAIRES PRIVÉES
    // ============================================================

    /**
     * Détermine le statut HTTP approprié à partir du préfixe du message
     * d'exception.
     * Ce design évite de créer une hiérarchie d'exceptions complexe tout en restant
     * lisible.
     */
    private HttpStatus resolveHttpStatus(String message) {
        if (message == null)
            return HttpStatus.INTERNAL_SERVER_ERROR;

        if (message.startsWith("ACCOUNT_NOT_FOUND"))
            return HttpStatus.NOT_FOUND;
        if (message.startsWith("EMAIL_ALREADY_EXISTS"))
            return HttpStatus.CONFLICT;
        if (message.startsWith("INSUFFICIENT_FUNDS"))
            return HttpStatus.BAD_REQUEST;
        if (message.startsWith("ACCOUNT_NOT_ACTIVE"))
            return HttpStatus.FORBIDDEN;

        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    /**
     * Construit un corps de réponse d'erreur JSON cohérent.
     * Utilise {@code LinkedHashMap} pour garantir l'ordre d'affichage des champs.
     *
     * @param status  le statut HTTP
     * @param message le message d'erreur principal
     * @param details les détails supplémentaires (ex. les erreurs de champ)
     */
    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status, String message, Object details) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        if (details != null) {
            body.put("details", details);
        }
        return ResponseEntity.status(status).body(body);
    }
}