package it.unisa.bd2.searchapi.controller;

import it.unisa.bd2.searchapi.dto.ProductDTO;
import it.unisa.bd2.searchapi.dto.SearchResponseDTO;
import it.unisa.bd2.searchapi.service.SearchService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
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

    /*
     * Endpoint REST strutturato per la ricerca dei prodotti.
     *
     * Issue 08:
     * questo endpoint è pensato per collegare il frontend al backend.
     * A differenza dell'endpoint /api/search, qui la risposta non viene
     * restituita come semplice lista di Map, ma tramite un DTO dedicato.
     *
     * Il DTO permette di separare la struttura interna dei documenti
     * presenti in OpenSearch dalla struttura della risposta esposta
     * all'interfaccia utente.
     *
     * Parametri:
     * - q: testo cercato dall'utente.
     * - page: numero della pagina richiesta. Parte da 0.
     * - size: numero massimo di risultati per pagina.
     * - sort: eventuale ordinamento, ad esempio price_asc o price_desc.
     * - brand: filtro opzionale sul brand.
     * - categoria: filtro opzionale sulla categoria.
     * - minPrice: prezzo minimo opzionale.
     * - maxPrice: prezzo massimo opzionale.
     *  * - lang: lingua della risposta, ad esempio it o en. Se non indicata, vale it.
     *
     * Esempio:
     * GET http://localhost:8080/api/products/search?q=adattatore&page=0&size=10
     *
     * Esempio con filtri:
     * GET http://localhost:8080/api/products/search?q=adattatore&brand=VIM&maxPrice=20
     */
    @GetMapping("/api/products/search")
    public SearchResponseDTO searchProducts(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(defaultValue = "it") String lang
    ) {
        return searchService.searchProducts(
                query,
                page,
                size,
                sort,
                brand,
                categoria,
                minPrice,
                maxPrice,
                lang
        );
    }

    /*
     * Endpoint per recuperare il dettaglio di un prodotto tramite codice EAN.
     *
     * Issue 08:
     * permette al frontend di recuperare un prodotto specifico usando
     * il suo codice EAN, cioè un identificativo commerciale del prodotto.
     *
     * Questo endpoint è utile quando il frontend dispone già dell'EAN
     * oppure quando si vuole cercare direttamente un prodotto tramite codice.
     *
     * Nota:
     * questo endpoint viene dichiarato prima di /api/products/{id}
     * per evitare ambiguità con il path generico basato su id.
     *
     * Esempio:
     * GET http://localhost:8080/api/products/ean/8001234567890
     */
    @GetMapping("/api/products/ean/{ean}")
    public ProductDTO getProductByEan(
            @PathVariable String ean,
            @RequestParam(defaultValue = "it") String lang
    ) {
        return searchService.getProductByEan(ean, lang);
    }

    /*
     * Endpoint per recuperare il dettaglio di un prodotto tramite ID.
     *
     * Issue 08:
     * permette al frontend di aprire la pagina di dettaglio di un prodotto
     * dopo che l'utente lo ha selezionato dalla lista dei risultati.
     *
     * L'id può corrispondere all'identificativo del documento salvato
     * dentro OpenSearch.
     *
     * Esempio:
     * GET http://localhost:8080/api/products/123
     */
    @GetMapping("/api/products/{id}")
    public ProductDTO getProductById(
            @PathVariable String id,
            @RequestParam(defaultValue = "it") String lang
    ) {
        return searchService.getProductById(id, lang);
    }

    /*
     * Endpoint per restituire i risultati della ricerca in formato NDJSON.
     *
     * Issue 08:
     * NDJSON significa Newline Delimited JSON.
     * In questo formato ogni riga contiene un singolo oggetto JSON.
     *
     * A differenza di un normale array JSON:
     *
     * [
     *   {"id": "1", "nome": "Prodotto A"},
     *   {"id": "2", "nome": "Prodotto B"}
     * ]
     *
     * il formato NDJSON viene restituito così:
     *
     * {"id": "1", "nome": "Prodotto A"}
     * {"id": "2", "nome": "Prodotto B"}
     *
     * Questo formato è utile quando si vogliono esportare o processare
     * i risultati riga per riga.
     *
     * Esempio:
     * GET http://localhost:8080/api/products/search/ndjson?q=adattatore&size=10
     */
    @GetMapping(value = "/api/products/search/ndjson", produces = "application/x-ndjson")
    public String searchProductsNdjson(
            @RequestParam("q") @NotBlank String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return searchService.searchProductsAsNdjson(query, size);
    }

}