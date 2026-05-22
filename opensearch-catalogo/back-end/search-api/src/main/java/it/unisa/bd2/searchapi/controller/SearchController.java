package it.unisa.bd2.searchapi.controller;

import it.unisa.bd2.searchapi.service.SearchService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestParam;
import tools.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@Validated
public class SearchController {

    /*
     * Il controller riceve le richieste HTTP dall'utente o dal frontend
     * e delega la logica applicativa al SearchService.
     */
    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /*
     * Endpoint di test per verificare che OpenSearch sia raggiungibile.
     *
     * Issue 03:
     * serve a controllare che il backend Spring Boot riesca
     * a comunicare con OpenSearch.
     *
     * URL di esempio:
     * GET http://localhost:8080/api/opensearch/status
     */
    @GetMapping("/api/opensearch/status")
    public JsonNode testConnection() {
        return searchService.testConnection();
    }

    /*
     * Endpoint di test per verificare che l'indice configurato esista.
     *
     * Issue 03:
     * controlla la presenza dell'indice catalogo_prodotti,
     * o comunque dell'indice indicato in application.properties.
     *
     * URL di esempio:
     * GET http://localhost:8080/api/opensearch/index
     */
    @GetMapping("/api/opensearch/index")
    public JsonNode testIndex() {
        return searchService.testIndex();
    }

    /*
     * Endpoint principale per la ricerca testuale nel catalogo.
     *
     * Issue 04:
     * espone una API REST che permette di cercare prodotti
     * usando query testuali anche incomplete o con piccoli errori.
     *
     * Parametri:
     * - q: testo cercato dall'utente. Non può essere vuoto.
     * - size: numero massimo di risultati. Valore minimo 1, massimo 50.
     *
     * URL di esempio:
     * GET http://localhost:8080/api/search?q=adatatore%20bianco&size=10
     */
    @GetMapping("/api/search")
    public List<Map<String, Object>> search(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size
    ) {
        return searchService.search(query, size);
    }

    /*
     * Endpoint per la ricerca con ranking avanzato.
     *
     * Issue 05:
     * Implementazione dell'algoritmo di ranking basato su disponibilità,
     * acquisti, visualizzazioni e voti.
     *
     * MAC:
     * curl -i "http://localhost:8080/api/search/ranked?q=adattatore&size=10"
     * WINDOWS:
     * curl.exe -i "http://localhost:8080/api/search/ranked?q=adattatore&size=10"
     */
    @GetMapping("/api/search/ranked")
    public List<Map<String, Object>> rankedSearch(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size
    ) {
        return searchService.rankedSearch(query, size);
    }

    /*
     * Endpoint per autocomplete.
     *
     * Issue 06:
     * restituisce suggerimenti mentre l'utente digita.
     *
     * Esempio:
     * lav -> LAVATRICE, LAVACRISTALLI, LAVAMOTORI
     *
     * MAC:
     * curl -i "http://localhost:8080/api/search/autocomplete?q=lav&size=10"
     *
     * WINDOWS POWERSHELL:
     * curl.exe -i "http://localhost:8080/api/search/autocomplete?q=lav&size=10"
     *
     */
    @GetMapping("/api/search/autocomplete")
    public List<Map<String, Object>> autocomplete(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(20) int size
    ) {
        return searchService.autocomplete(query, size);
    }

    /*
     * Endpoint per query suggestion avanzata.
     *
     * Issue 06:
     * suggerisce correzioni per query con errori di battitura.
     *
     * Esempio:
     * lavatrce -> lavatrice
     *
     * MAC:
     * curl -i "http://localhost:8080/api/search/query-suggest?q=lavatrce&size=5"
     *
     * WINDOWS POWERSHELL:
     * curl.exe -i "http://localhost:8080/api/search/query-suggest?q=lavatrce&size=5"
     *
     */
    @GetMapping("/api/search/query-suggest")
    public Map<String, Object> querySuggest(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "5") @Min(1) @Max(10) int size
    ) {
        return searchService.querySuggest(query, size);
    }

    /*
     * Endpoint per la ricerca con filtri dinamici (Faceted Search).
     *
     * Issue 07:
     * Restituisce i prodotti cercati E i filtri calcolati dinamicamente
     * (brand, categoria, fasce di prezzo). Permette di filtrare i risultati.
     *
     * MAC:
     * curl -i "http://localhost:8080/api/search/faceted?q=adattatore&brand=VIM&maxPrice=10"
     *
     * WINDOWS:
     * curl.exe -i "http://localhost:8080/api/search/faceted?q=adattatore&brand=VIM&maxPrice=20"
     */
    @GetMapping("/api/search/faceted")
    public Map<String, Object> facetedSearch(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice
    ) {
        return searchService.facetedSearch(query, size, brand, categoria, minPrice, maxPrice);
    }

}