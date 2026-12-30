package com.oraltrainer.simulationservice.exception;

/**
 * Le service distant nécessaire à l'opération ne répond pas (HTTP 503).
 */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message) {
        super(message);
    }

    public ServiceIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
