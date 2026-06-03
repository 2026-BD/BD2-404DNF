package it.unisa.bd2.searchapi.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.unisa.bd2.searchapi.dto.ProductDTO;
import it.unisa.bd2.searchapi.dto.SearchResponseDTO;
import it.unisa.bd2.searchapi.service.SearchService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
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
@Tag(
        name = "Search API",
        description = "API REST per ricerca prodotti, ranking, autocomplete, suggerimenti, filtri dinamici e recupero dettagli prodotto."
)
public class SearchController {

    /*
     * Il controller riceve le richieste HTTP dall'utente o dal frontend
     * e delega la logica applicativa al SearchService.
     *
     * Swagger/OpenAPI:
     * l'annotazione @Tag raggruppa tutti gli endpoint di questo controller
     * nella sezione "Search API" della pagina Swagger UI.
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
     *
     * Swagger/OpenAPI:
     * @Operation descrive lo scopo dell'endpoint.
     * @ApiResponses documenta le possibili risposte HTTP.
     */
    @Operation(
            summary = "Verifica connessione a OpenSearch",
            description = "Controlla che il backend Spring Boot riesca a comunicare correttamente con OpenSearch."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Connessione a OpenSearch verificata correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = JsonNode.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "status": "ok",
                                              "message": "OpenSearch raggiungibile"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore durante la comunicazione con OpenSearch"
            )
    })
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
     *
     * Swagger/OpenAPI:
     * questo endpoint viene documentato come endpoint tecnico di verifica.
     */
    @Operation(
            summary = "Verifica indice OpenSearch",
            description = "Controlla l'esistenza dell'indice OpenSearch configurato per il catalogo prodotti."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Indice OpenSearch verificato correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = JsonNode.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "index": "catalogo_prodotti",
                                              "exists": true
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore durante la verifica dell'indice OpenSearch"
            )
    })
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
     *
     * Swagger/OpenAPI:
     * @Parameter documenta i parametri q e size, mostrando descrizione,
     * esempio e vincoli nella pagina Swagger.
     */
    @Operation(
            summary = "Ricerca testuale semplice",
            description = "Esegue una ricerca testuale nel catalogo prodotti indicizzato tramite OpenSearch. " +
                    "La ricerca può gestire query incomplete o con piccoli errori di digitazione."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Ricerca eseguita correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = """
                                            [
                                              {
                                                "id": "123",
                                                "ean": "8001234567890",
                                                "nome": "Adattatore bianco",
                                                "brand": "VIM",
                                                "categoria": "Materiale elettrico",
                                                "prezzo": 9.99
                                              }
                                            ]
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri di ricerca non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante la ricerca"
            )
    })
    @GetMapping("/api/search")
    public List<Map<String, Object>> search(
            @Parameter(
                    description = "Testo cercato dall'utente. Non può essere vuoto.",
                    example = "adattatore bianco",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero massimo di risultati da restituire. Valore ammesso tra 1 e 50.",
                    example = "10"
            )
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
     *
     * Swagger/OpenAPI:
     * questo endpoint viene documentato separatamente dalla ricerca semplice
     * perché applica un ordinamento basato su criteri di ranking.
     */
    @Operation(
            summary = "Ricerca con ranking avanzato",
            description = "Esegue una ricerca testuale applicando un ranking basato su disponibilità, acquisti, visualizzazioni e voti."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Ricerca con ranking eseguita correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = """
                                            [
                                              {
                                                "id": "123",
                                                "nome": "Adattatore universale",
                                                "brand": "VIM",
                                                "score": 12.45,
                                                "disponibile": true
                                              }
                                            ]
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri di ricerca non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante la ricerca con ranking"
            )
    })
    @GetMapping("/api/search/ranked")
    public List<Map<String, Object>> rankedSearch(
            @Parameter(
                    description = "Testo cercato dall'utente.",
                    example = "adattatore",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero massimo di risultati da restituire. Valore ammesso tra 1 e 50.",
                    example = "10"
            )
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
     * Swagger/OpenAPI:
     * l'endpoint viene descritto come supporto alla compilazione automatica
     * della query lato frontend.
     */
    @Operation(
            summary = "Autocomplete della ricerca",
            description = "Restituisce suggerimenti automatici mentre l'utente digita una query parziale."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Suggerimenti autocomplete recuperati correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = """
                                            [
                                              {
                                                "suggestion": "LAVATRICE"
                                              },
                                              {
                                                "suggestion": "LAVACRISTALLI"
                                              }
                                            ]
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante il recupero dei suggerimenti autocomplete"
            )
    })
    @GetMapping("/api/search/autocomplete")
    public List<Map<String, Object>> autocomplete(
            @Parameter(
                    description = "Testo parziale digitato dall'utente.",
                    example = "lav",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero massimo di suggerimenti da restituire. Valore ammesso tra 1 e 20.",
                    example = "10"
            )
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
     * Swagger/OpenAPI:
     * questo endpoint documenta il servizio di suggerimento/correzione
     * della query digitata dall'utente.
     */
    @Operation(
            summary = "Suggerimento correzione query",
            description = "Restituisce suggerimenti avanzati per correggere query con possibili errori di battitura."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Suggerimento recuperato correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "originalQuery": "lavatrce",
                                              "suggestions": [
                                                "lavatrice"
                                              ]
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante il calcolo del suggerimento"
            )
    })
    @GetMapping("/api/search/query-suggest")
    public Map<String, Object> querySuggest(
            @Parameter(
                    description = "Query digitata dall'utente, eventualmente contenente errori.",
                    example = "lavatrce",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero massimo di suggerimenti da restituire. Valore ammesso tra 1 e 10.",
                    example = "5"
            )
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
     *
     * Swagger/OpenAPI:
     * i parametri opzionali permettono di documentare i filtri applicabili
     * dal frontend, come brand, categoria e intervallo di prezzo.
     */
    @Operation(
            summary = "Ricerca con filtri dinamici",
            description = "Esegue una ricerca testuale restituendo sia i prodotti trovati sia i filtri calcolati dinamicamente, come brand, categoria e fasce di prezzo."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Ricerca con filtri eseguita correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "results": [
                                                {
                                                  "id": "123",
                                                  "nome": "Adattatore bianco",
                                                  "brand": "VIM",
                                                  "categoria": "Materiale elettrico",
                                                  "prezzo": 9.99
                                                }
                                              ],
                                              "filters": {
                                                "brands": [
                                                  "VIM",
                                                  "BTicino"
                                                ],
                                                "categorie": [
                                                  "Materiale elettrico"
                                                ],
                                                "priceRanges": [
                                                  "0-10",
                                                  "10-20"
                                                ]
                                              }
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante la ricerca con filtri"
            )
    })
    @GetMapping("/api/search/faceted")
    public Map<String, Object> facetedSearch(
            @Parameter(
                    description = "Testo cercato dall'utente.",
                    example = "adattatore",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero massimo di risultati da restituire. Valore ammesso tra 1 e 50.",
                    example = "10"
            )
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,

            @Parameter(
                    description = "Filtro opzionale sul brand.",
                    example = "VIM"
            )
            @RequestParam(required = false) String brand,

            @Parameter(
                    description = "Filtro opzionale sulla categoria.",
                    example = "Materiale elettrico"
            )
            @RequestParam(required = false) String categoria,

            @Parameter(
                    description = "Prezzo minimo opzionale.",
                    example = "5.00"
            )
            @RequestParam(required = false) Double minPrice,

            @Parameter(
                    description = "Prezzo massimo opzionale.",
                    example = "20.00"
            )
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
     * - lang: lingua della risposta, ad esempio it o en. Se non indicata, vale it.
     *
     * Esempio:
     * GET http://localhost:8080/api/products/search?q=adattatore&page=0&size=10
     *
     * Esempio con filtri:
     * GET http://localhost:8080/api/products/search?q=adattatore&brand=VIM&maxPrice=20
     *
     * Swagger/OpenAPI:
     * questo è l'endpoint principale per il frontend, quindi viene documentato
     * con schema SearchResponseDTO ed esempio di risposta strutturata.
     */
    @Operation(
            summary = "Ricerca prodotti per frontend",
            description = "Endpoint REST strutturato per il frontend. Restituisce una risposta basata su DTO, con prodotti, paginazione, filtri, ordinamento e lingua della risposta."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Ricerca prodotti eseguita correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = SearchResponseDTO.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "prodotti": [
                                                {
                                                  "id": "123",
                                                  "ean": "8001234567890",
                                                  "nome": "Adattatore bianco",
                                                  "brand": "VIM",
                                                  "categoria": "Materiale elettrico",
                                                  "prezzo": 9.99,
                                                  "disponibile": true,
                                                  "immagineUrl": "https://example.com/prodotto.jpg",
                                                  "descrizione": "Adattatore elettrico bianco.",
                                                  "codiceModello": "MOD-123"
                                                }
                                              ],
                                              "totale": 1,
                                              "page": 0,
                                              "size": 10
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri di ricerca non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante la ricerca prodotti"
            )
    })
    @GetMapping("/api/products/search")
    public SearchResponseDTO searchProducts(
            @Parameter(
                    description = "Testo cercato dall'utente.",
                    example = "adattatore",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero della pagina richiesta. La prima pagina è 0.",
                    example = "0"
            )
            @RequestParam(defaultValue = "0") @Min(0) int page,

            @Parameter(
                    description = "Numero massimo di risultati per pagina. Valore ammesso tra 1 e 50.",
                    example = "10"
            )
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size,

            @Parameter(
                    description = "Ordinamento opzionale dei risultati. Esempi: price_asc, price_desc.",
                    example = "price_asc"
            )
            @RequestParam(required = false) String sort,

            @Parameter(
                    description = "Filtro opzionale sul brand.",
                    example = "VIM"
            )
            @RequestParam(required = false) String brand,

            @Parameter(
                    description = "Filtro opzionale sulla categoria.",
                    example = "Materiale elettrico"
            )
            @RequestParam(required = false) String categoria,

            @Parameter(
                    description = "Prezzo minimo opzionale.",
                    example = "5.00"
            )
            @RequestParam(required = false) Double minPrice,

            @Parameter(
                    description = "Prezzo massimo opzionale.",
                    example = "20.00"
            )
            @RequestParam(required = false) Double maxPrice,

            @Parameter(
                    description = "Lingua della risposta. Valori previsti: it oppure en.",
                    example = "it"
            )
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
     *
     * Swagger/OpenAPI:
     * viene documentato lo schema ProductDTO perché la risposta rappresenta
     * il dettaglio completo di un singolo prodotto.
     */
    @Operation(
            summary = "Recupera prodotto tramite EAN",
            description = "Restituisce il dettaglio di un prodotto a partire dal codice EAN. L'endpoint è utile quando il frontend dispone già del codice commerciale del prodotto."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Prodotto recuperato correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ProductDTO.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "id": "123",
                                              "ean": "8001234567890",
                                              "nome": "Adattatore bianco",
                                              "brand": "VIM",
                                              "categoria": "Materiale elettrico",
                                              "prezzo": 9.99,
                                              "disponibile": true,
                                              "immagineUrl": "https://example.com/prodotto.jpg",
                                              "descrizione": "Adattatore elettrico bianco.",
                                              "codiceModello": "MOD-123"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Prodotto non trovato"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante il recupero del prodotto"
            )
    })
    @GetMapping("/api/products/ean/{ean}")
    public ResponseEntity<ProductDTO> getProductByEan(
            @Parameter(
                    description = "Codice EAN del prodotto.",
                    example = "8011564799059",
                    required = true
            )
            @PathVariable String ean,

            @Parameter(
                    description = "Lingua della risposta. Valori previsti: it oppure en.",
                    example = "it"
            )
            @RequestParam(defaultValue = "it") String lang
    ) {
        ProductDTO product = searchService.getProductByEan(ean, lang);

        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(product);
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
     *
     * Swagger/OpenAPI:
     * anche questo endpoint restituisce un ProductDTO, ma la ricerca avviene
     * tramite identificativo interno del documento/prodotto.
     */
    @Operation(
            summary = "Recupera prodotto tramite ID",
            description = "Restituisce il dettaglio di un prodotto a partire dall'identificativo del documento salvato in OpenSearch."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Prodotto recuperato correttamente",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ProductDTO.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "id": "123",
                                              "ean": "8001234567890",
                                              "nome": "Adattatore bianco",
                                              "brand": "VIM",
                                              "categoria": "Materiale elettrico",
                                              "prezzo": 9.99,
                                              "disponibile": true,
                                              "immagineUrl": "https://example.com/prodotto.jpg",
                                              "descrizione": "Adattatore elettrico bianco.",
                                              "codiceModello": "MOD-123"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Prodotto non trovato"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante il recupero del prodotto"
            )
    })
    @GetMapping("/api/products/{id}")
    public ResponseEntity<ProductDTO> getProductById(
            @Parameter(
                    description = "Identificativo del prodotto o del documento in OpenSearch.",
                    example = "123",
                    required = true
            )
            @PathVariable String id,

            @Parameter(
                    description = "Lingua della risposta. Valori previsti: it oppure en.",
                    example = "it"
            )
            @RequestParam(defaultValue = "it") String lang
    ) {
        ProductDTO product = searchService.getProductById(id, lang);

        if (product == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(product);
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
     *
     * Swagger/OpenAPI:
     * viene indicato esplicitamente il media type application/x-ndjson,
     * diverso dal normale application/json.
     */
    @Operation(
            summary = "Esporta risultati ricerca in formato NDJSON",
            description = "Restituisce i risultati della ricerca in formato NDJSON, cioè Newline Delimited JSON. Ogni riga contiene un oggetto JSON indipendente."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Risultati esportati correttamente in formato NDJSON",
                    content = @Content(
                            mediaType = "application/x-ndjson",
                            schema = @Schema(type = "string"),
                            examples = @ExampleObject(
                                    value = """
                                            {"id":"1","nome":"Prodotto A"}
                                            {"id":"2","nome":"Prodotto B"}
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parametri non validi"
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Errore interno durante l'esportazione NDJSON"
            )
    })
    @GetMapping(value = "/api/products/search/ndjson", produces = "application/x-ndjson")
    public String searchProductsNdjson(
            @Parameter(
                    description = "Testo cercato dall'utente.",
                    example = "adattatore",
                    required = true
            )
            @RequestParam("q") @NotBlank String query,

            @Parameter(
                    description = "Numero massimo di risultati da esportare. Valore ammesso tra 1 e 100.",
                    example = "10"
            )
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return searchService.searchProductsAsNdjson(query, size);
    }

}