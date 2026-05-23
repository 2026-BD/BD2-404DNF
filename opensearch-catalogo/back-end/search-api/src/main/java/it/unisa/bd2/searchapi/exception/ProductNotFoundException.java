package it.unisa.bd2.searchapi.exception;

/*
 * Eccezione personalizzata usata quando un prodotto non viene trovato.
 *
 * Issue 08:
 * permette di distinguere un vero errore interno del server
 * da un semplice caso in cui il prodotto richiesto non esiste.
 */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String message) {
        super(message);
    }
}