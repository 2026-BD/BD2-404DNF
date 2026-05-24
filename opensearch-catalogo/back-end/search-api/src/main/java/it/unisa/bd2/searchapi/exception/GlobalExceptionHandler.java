package it.unisa.bd2.searchapi.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 * Classe globale per la gestione degli errori REST.
 *
 * Issue 08:
 * centralizza la gestione delle eccezioni, evitando di restituire
 * errori generici poco chiari al frontend.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /*
     * Gestisce il caso in cui un prodotto non venga trovato.
     *
     * Invece di restituire HTTP 500, il backend restituisce:
     *
     * 404 Not Found
     *
     * Questo è più corretto perché la richiesta è valida,
     * ma la risorsa cercata non esiste.
     */
    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleProductNotFound(
            ProductNotFoundException ex
    ) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", 404);
        error.put("error", "Not Found");
        error.put("message", ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /*
     * Gestisce errori dovuti a parametri non validi.
     *
     * Ad esempio:
     * - id vuoto;
     * - EAN vuoto;
     * - valori non accettabili.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(
            IllegalArgumentException ex
    ) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", 400);
        error.put("error", "Bad Request");
        error.put("message", ex.getMessage());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /*
     * Gestisce tutti gli altri errori non previsti.
     *
     * In questo caso viene restituito HTTP 500,
     * perché si tratta di un errore interno del server.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericError(
            Exception ex
    ) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("timestamp", LocalDateTime.now());
        error.put("status", 500);
        error.put("error", "Internal Server Error");
        error.put("message", "Errore interno del server");

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}