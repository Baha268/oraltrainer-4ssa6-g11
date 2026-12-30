package com.oraltrainer.simulationservice.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Traduit toutes les erreurs de simulation-service au format standard Problem Details (application/problem+json).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Requête invalide", ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException ex) {
        return problem(HttpStatus.CONFLICT, "Conflit avec l'état actuel", ex.getMessage());
    }

    /** Le détail SQL reste dans les journaux : il ne doit pas être envoyé au client. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Contrainte de base de données non respectée", ex);
        return problem(HttpStatus.CONFLICT, "Conflit de données",
                "Cette donnée existe déjà ou est encore utilisée par une autre ressource.");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraint(ConstraintViolationException ex) {
        String detail = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + " : " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining(" ; "));
        return problem(HttpStatus.BAD_REQUEST, "Données invalides", detail);
    }

    @ExceptionHandler(TransactionSystemException.class)
    public ProblemDetail handleTransaction(TransactionSystemException ex) {
        if (ex.getRootCause() instanceof ConstraintViolationException violation) {
            return handleConstraint(violation);
        }
        log.error("Échec de transaction", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne", "L'opération n'a pas pu être enregistrée.");
    }

    /** Levée par @PreAuthorize : doit rester un 403. */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "Accès refusé", "Votre rôle ne permet pas cette opération.");
    }

    /** Un service appelé avec OpenFeign est arrêté, trop lent ou protégé par le circuit breaker. */
    @ExceptionHandler(ServiceIndisponibleException.class)
    public ProblemDetail handleUnavailable(ServiceIndisponibleException ex) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible", ex.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " : " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(" ; "));
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "Données invalides", detail);
        return handleExceptionInternal(ex, body, headers, HttpStatus.BAD_REQUEST, request);
    }

    /** JSON mal formé, ou valeur absente d'une énumération : on indique les valeurs acceptées. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = "Le corps de la requête n'est pas un JSON valide pour cette ressource.";
        if (ex.getCause() instanceof InvalidFormatException invalid && invalid.getTargetType().isEnum()) {
            String field = invalid.getPath().get(invalid.getPath().size() - 1).getFieldName();
            detail = field + " : « " + invalid.getValue() + " » est inconnu, valeurs possibles : "
                    + Arrays.toString(invalid.getTargetType().getEnumConstants());
        }
        return handleExceptionInternal(ex, problem(HttpStatus.BAD_REQUEST, "Données invalides", detail), headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Erreurs Spring MVC (type de paramètre, JSON illisible, méthode non supportée...). */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem && (problem.getProperties() == null || !problem.getProperties().containsKey("timestamp"))) {
            decorate(problem);
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail != null ? detail : status.getReasonPhrase());
        problem.setTitle(title);
        return decorate(problem);
    }

    private ProblemDetail decorate(ProblemDetail problem) {
        problem.setProperty("timestamp", Instant.now().toString());
        problem.setProperty("message", problem.getDetail());
        return problem;
    }
}
