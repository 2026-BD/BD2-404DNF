package it.unisa.bd2.searchapi.service;

import it.unisa.bd2.searchapi.dto.ProductDTO;
import it.unisa.bd2.searchapi.dto.SearchResponseDTO;
import it.unisa.bd2.searchapi.exception.ProductNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SearchService {

    /*
     * ObjectMapper viene usato per:
     * - trasformare oggetti Java in JSON;
     * - leggere le risposte JSON ricevute da OpenSearch.
     */
    private final ObjectMapper objectMapper;

    /*
     * HttpClient di Java viene usato per inviare richieste HTTP a OpenSearch.
     * In questo modo non è necessario usare subito il client ufficiale OpenSearch.
     */
    private final HttpClient httpClient = HttpClient.newHttpClient();

    /*
     * Parametri letti da application.properties.
     * Servono per costruire dinamicamente l'URL di OpenSearch.
     */
    @Value("${opensearch.host}")
    private String host;

    @Value("${opensearch.port}")
    private int port;

    @Value("${opensearch.scheme}")
    private String scheme;

    @Value("${opensearch.index}")
    private String indexName;

    public SearchService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private String normalizeLang(String lang) {
        if (lang != null && lang.equalsIgnoreCase("en")) {
            return "en";
        }

        return "it";
    }

    private boolean isCatalogQuery(String query) {
        return query == null || query.isBlank() || query.trim().equals("*");
    }

    /*
     * Metodo usato per verificare che OpenSearch sia raggiungibile.
     *
     * Issue 03:
     * dimostra che il backend Spring Boot riesce a comunicare
     * con il servizio OpenSearch avviato tramite Docker.
     */
    public JsonNode testConnection() {
        try {
            String url = scheme + "://" + host + ":" + port;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 400) {
                throw new RuntimeException(
                        "Errore OpenSearch HTTP " + response.statusCode() + ": " + response.body()
                );
            }

            return objectMapper.readTree(response.body());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Connessione a OpenSearch interrotta", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la connessione a OpenSearch", e);
        }
    }

    /*
     * Metodo usato per verificare che l'indice configurato esista.
     *
     * Issue 03:
     * controlla che l'indice indicato in application.properties,
     * ad esempio catalogo_prodotti, sia presente in OpenSearch.
     */
    public JsonNode testIndex() {
        try {
            String url = scheme + "://" + host + ":" + port + "/" + indexName;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 400) {
                throw new RuntimeException(
                        "Errore OpenSearch HTTP " + response.statusCode() + ": " + response.body()
                );
            }

            return objectMapper.readTree(response.body());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Verifica indice interrotta", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la verifica dell'indice OpenSearch", e);
        }
    }

    /*
     * Metodo principale per la ricerca testuale nel catalogo.
     *
     * Issue 04:
     * implementa una ricerca più robusta, capace di gestire:
     * - ricerca full-text su più campi;
     * - pesi diversi per titolo, descrizione, tag, brand e categoria;
     * - tolleranza agli errori tramite fuzziness;
     * - ricerca esatta su EAN.
     */
    public List<Map<String, Object>> search(String query, int size) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        try {
            Map<String, Object> requestBody = Map.of(
                    "size", size,
                    "query", Map.of(
                            "bool", Map.of(
                                    "should", List.of(
                                            Map.of(
                                                    "term", Map.of(
                                                            "ean", Map.of(
                                                                    "value", query,
                                                                    "boost", 10
                                                            )
                                                    )
                                            ),
                                            Map.of(
                                                    "term", Map.of(
                                                            "codice_modello", Map.of(
                                                                    "value", query,
                                                                    "boost", 8
                                                            )
                                                    )
                                            ),
                                            Map.of(
                                                    "multi_match", Map.of(
                                                            "query", query,
                                                            "fields", List.of(
                                                                    "titolo_interno^5",
                                                                    "titolo_seo^4",
                                                                    "descrizione_seo^3",
                                                                    "descrizione_completa^2",
                                                                    "tag^2",
                                                                    "brand.text^2",
                                                                    "categoria.text"
                                                            ),
                                                            "fuzziness", "AUTO",
                                                            "operator", "or",
                                                            "lenient", true
                                                    )
                                            )
                                    ),
                                    "minimum_should_match", 1
                            )
                    )
            );

            JsonNode root = executeSearchRequest(requestBody);
            JsonNode hits = root.path("hits").path("hits");

            List<Map<String, Object>> results = new ArrayList<>();

            for (JsonNode hit : hits) {
                Map<String, Object> source = objectMapper.convertValue(
                        hit.path("_source"),
                        new TypeReference<LinkedHashMap<String, Object>>() {}
                );

                source.put("_id", hit.path("_id").asText());
                source.put("_score", hit.path("_score").asDouble());

                results.add(source);
            }

            return results;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ricerca interrotta durante la chiamata a OpenSearch", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la ricerca su OpenSearch", e);
        }
    }

    /*
     * Metodo per la ricerca testuale avanzata nel catalogo con ordinamento personalizzato.
     *
     * Issue 05:
     * Implementa un algoritmo di ranking tramite function_score.
     * L'obiettivo è combinare la rilevanza testuale di base
     * con attributi di business significativi (disponibilità, vendite, views, voti)
     * per restituire prima i prodotti più pertinenti e utili per l'utente.
     */
    public List<Map<String, Object>> rankedSearch(String query, int size) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        try {
            Map<String, Object> boolQuery = Map.of(
                    "should", List.of(
                            Map.of("term", Map.of("ean", Map.of("value", query, "boost", 10))),
                            Map.of("term", Map.of("codice_modello", Map.of("value", query, "boost", 8))),
                            Map.of("multi_match", Map.of(
                                    "query", query,
                                    "fields", List.of(
                                            "titolo_interno^5",
                                            "titolo_seo^4",
                                            "descrizione_seo^3",
                                            "descrizione_completa^2",
                                            "tag^2",
                                            "brand.text^2",
                                            "categoria.text"
                                    ),
                                    "fuzziness", "AUTO",
                                    "operator", "or",
                                    "lenient", true
                            ))
                    ),
                    "minimum_should_match", 1
            );

            Map<String, Object> requestBody = Map.of(
                    "size", size,
                    "query", Map.of(
                            "function_score", Map.of(
                                    "query", Map.of("bool", boolQuery),
                                    "functions", List.of(
                                            Map.of(
                                                    "filter", Map.of("range", Map.of("disponibilita", Map.of("gt", 0))),
                                                    "weight", 1.5
                                            ),
                                            Map.of(
                                                    "field_value_factor", Map.of(
                                                            "field", "acquisti",
                                                            "modifier", "log1p",
                                                            "factor", 0.1,
                                                            "missing", 0
                                                    )
                                            ),
                                            Map.of(
                                                    "field_value_factor", Map.of(
                                                            "field", "visualizzazioni",
                                                            "modifier", "log1p",
                                                            "factor", 0.05,
                                                            "missing", 0
                                                    )
                                            ),
                                            Map.of(
                                                    "field_value_factor", Map.of(
                                                            "field", "voti",
                                                            "modifier", "log1p",
                                                            "factor", 0.1,
                                                            "missing", 0
                                                    )
                                            )
                                    ),
                                    "score_mode", "multiply",
                                    "boost_mode", "multiply"
                            )
                    )
            );

            JsonNode root = executeSearchRequest(requestBody);
            JsonNode hits = root.path("hits").path("hits");

            List<Map<String, Object>> results = new ArrayList<>();

            for (JsonNode hit : hits) {
                Map<String, Object> source = objectMapper.convertValue(
                        hit.path("_source"),
                        new TypeReference<LinkedHashMap<String, Object>>() {}
                );

                source.put("_id", hit.path("_id").asText());
                source.put("_score", hit.path("_score").asDouble());

                results.add(source);
            }

            return results;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ricerca interrotta durante la chiamata a OpenSearch", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la ricerca su OpenSearch", e);
        }
    }

    /*
     * Metodo per autocomplete.
     *
     * Issue 06:
     * Usa il completion suggester di OpenSearch sul campo "suggest".
     * Questo metodo è pensato per completare prefissi digitati dall'utente.
     *
     * Esempio:
     * lav -> LAVATRICE, LAVACRISTALLI, LAVAMOTORI
     */
    public List<Map<String, Object>> autocomplete(String query, int size) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        try {
            Map<String, Object> requestBody = Map.of(
                    "size", 0,
                    "suggest", Map.of(
                            "product-suggest", Map.of(
                                    "prefix", query,
                                    "completion", Map.of(
                                            "field", "suggest",
                                            "size", size,
                                            "skip_duplicates", true
                                    )
                            )
                    )
            );

            JsonNode root = executeSearchRequest(requestBody);

            JsonNode options = root
                    .path("suggest")
                    .path("product-suggest")
                    .path(0)
                    .path("options");

            List<Map<String, Object>> suggestions = new ArrayList<>();

            for (JsonNode option : options) {
                Map<String, Object> suggestion = new LinkedHashMap<>();

                String matchedText = option.path("text").asText();
                JsonNode sourceNode = option.path("_source");

                String titoloInterno = sourceNode.path("titolo_interno").asText(matchedText);

                suggestion.put("text", titoloInterno);
                suggestion.put("matched_text", matchedText);
                suggestion.put("_score", option.path("_score").asDouble());

                if (!sourceNode.isMissingNode() && !sourceNode.isNull()) {
                    suggestion.put("id", sourceNode.path("id").asText(null));
                    suggestion.put("codice_modello", sourceNode.path("codice_modello").asText(null));
                    suggestion.put("ean", sourceNode.path("ean").asText(null));
                    suggestion.put("titolo_interno", sourceNode.path("titolo_interno").asText(null));
                    suggestion.put("brand", sourceNode.path("brand").asText(null));
                    suggestion.put("categoria", sourceNode.path("categoria").asText(null));
                    suggestion.put(
                            "prezzo",
                            sourceNode.path("prezzo").isMissingNode()
                                    ? null
                                    : sourceNode.path("prezzo").asDouble()
                    );
                    suggestion.put("immagine_url", sourceNode.path("immagine_url").asText(null));
                }

                suggestions.add(suggestion);
            }

            return suggestions;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Autocomplete interrotto durante la chiamata a OpenSearch", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante l'autocomplete su OpenSearch", e);
        }
    }

    /*
     * Metodo per query suggestion avanzata.
     *
     * Issue 06:
     * Usa il term suggester di OpenSearch sul campo "query_suggest_text".
     * Questo campo NON deve usare stemmer, altrimenti i suggerimenti possono
     * diventare poco leggibili, ad esempio "lavatric" invece di "lavatrice".
     *
     * Esempio:
     * lavatrce -> lavatrice
     * interrutore -> interruttore
     */
    public Map<String, Object> querySuggest(String query, int size) {
        if (query == null || query.isBlank()) {
            Map<String, Object> emptyResult = new LinkedHashMap<>();
            emptyResult.put("original", "");
            emptyResult.put("suggestions", List.of());
            return emptyResult;
        }

        try {
            Map<String, Object> termOptions = new LinkedHashMap<>();
            termOptions.put("field", "query_suggest_text");
            termOptions.put("size", size);
            termOptions.put("suggest_mode", "missing");
            termOptions.put("sort", "score");
            termOptions.put("max_edits", 2);
            termOptions.put("prefix_length", 1);
            termOptions.put("min_word_length", 3);

            Map<String, Object> suggestQuery = new LinkedHashMap<>();
            suggestQuery.put("term", termOptions);

            Map<String, Object> suggestBody = new LinkedHashMap<>();
            suggestBody.put("text", query);
            suggestBody.put("suggest-query", suggestQuery);

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("size", 0);
            requestBody.put("suggest", suggestBody);

            JsonNode root = executeSearchRequest(requestBody);

            List<String> suggestions = new ArrayList<>();

            collectSuggestions(
                    root.path("suggest").path("suggest-query"),
                    suggestions,
                    size
            );

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("original", query);
            result.put("suggestions", suggestions);

            return result;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Query suggestion interrotta durante la chiamata a OpenSearch", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la query suggestion su OpenSearch", e);
        }
    }

    /*
     * Issue 06:
     * Estrae i suggerimenti restituiti dal term suggester.
     */
    private void collectSuggestions(JsonNode suggestionNodes, List<String> suggestions, int maxSize) {
        for (JsonNode tokenSuggestion : suggestionNodes) {
            JsonNode options = tokenSuggestion.path("options");

            for (JsonNode option : options) {
                String text = option.path("text").asText();

                if (text != null && !text.isBlank() && !suggestions.contains(text)) {
                    suggestions.add(text);
                }

                if (suggestions.size() >= maxSize) {
                    return;
                }
            }
        }
    }

    /*
     * Metodo per la ricerca con filtri dinamici (Faceted Search).
     *
     * Issue 07:
     * Utilizza le aggregazioni di OpenSearch (aggs) per calcolare la distribuzione
     * di brand, categorie e fasce di prezzo in base ai risultati della query.
     */
    public Map<String, Object> facetedSearch(
            String query,
            int size,
            String brand,
            String categoria,
            Double minPrice,
            Double maxPrice
    ) {
        boolean catalogQuery = isCatalogQuery(query);

        try {
            Map<String, Object> testualeQuery = catalogQuery
                    ? null
                    : Map.of(
                    "should", List.of(
                            Map.of("term", Map.of("ean", Map.of("value", query, "boost", 10))),
                            Map.of("term", Map.of("codice_modello", Map.of("value", query, "boost", 8))),
                            Map.of("multi_match", Map.of(
                                    "query", query,
                                    "fields", List.of("titolo_interno^5", "descrizione_completa^2", "tag^2"),
                                    "fuzziness", "AUTO",
                                    "operator", "or"
                            ))
                    ),
                    "minimum_should_match", 1
            );

            List<Map<String, Object>> filtriAttivi = new ArrayList<>();

            if (brand != null && !brand.isBlank()) {
                filtriAttivi.add(Map.of("term", Map.of("brand", brand)));
            }

            if (categoria != null && !categoria.isBlank()) {
                filtriAttivi.add(Map.of("term", Map.of("categoria", categoria)));
            }

            if (minPrice != null || maxPrice != null) {
                Map<String, Object> priceRange = new LinkedHashMap<>();

                if (minPrice != null) {
                    priceRange.put("gte", minPrice);
                }

                if (maxPrice != null) {
                    priceRange.put("lte", maxPrice);
                }

                filtriAttivi.add(Map.of("range", Map.of("prezzo", priceRange)));
            }

            Map<String, Object> boolQuery = new LinkedHashMap<>();

            if (catalogQuery) {
                boolQuery.put("must", Map.of("match_all", Map.of()));
            } else {
                boolQuery.put("must", Map.of("bool", testualeQuery));
            }

            if (!filtriAttivi.isEmpty()) {
                boolQuery.put("filter", filtriAttivi);
            }

            Map<String, Object> aggregations = Map.of(
                    "filtro_brand", Map.of("terms", Map.of("field", "brand", "size", 10)),
                    "filtro_categoria", Map.of("terms", Map.of("field", "categoria", "size", 10)),
                    "filtro_prezzo", Map.of(
                            "range", Map.of(
                                    "field", "prezzo",
                                    "ranges", List.of(
                                            Map.of("to", 10.0),
                                            Map.of("from", 10.0, "to", 30.0),
                                            Map.of("from", 30.0, "to", 100.0),
                                            Map.of("from", 100.0)
                                    )
                            )
                    )
            );

            Map<String, Object> requestBody = Map.of(
                    "size", size,
                    "query", Map.of("bool", boolQuery),
                    "aggs", aggregations
            );

            JsonNode root = executeSearchRequest(requestBody);
            JsonNode hits = root.path("hits").path("hits");
            JsonNode aggs = root.path("aggregations");

            List<Map<String, Object>> risultati = new ArrayList<>();

            for (JsonNode hit : hits) {
                Map<String, Object> source = objectMapper.convertValue(
                        hit.path("_source"),
                        new TypeReference<LinkedHashMap<String, Object>>() {}
                );

                source.put("_id", hit.path("_id").asText());
                risultati.add(source);
            }

            Map<String, Object> filtri = new LinkedHashMap<>();
            filtri.put("brand", extractBuckets(aggs.path("filtro_brand").path("buckets")));
            filtri.put("categorie", extractBuckets(aggs.path("filtro_categoria").path("buckets")));
            filtri.put("prezzi", extractRangeBuckets(aggs.path("filtro_prezzo").path("buckets")));

            Map<String, Object> rispostaFinale = new LinkedHashMap<>();
            rispostaFinale.put("risultati", risultati);
            rispostaFinale.put("filtri", filtri);

            return rispostaFinale;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Faceted Search interrotta", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la Faceted Search", e);
        }
    }

    /*
     * Metodo REST strutturato per la ricerca dei prodotti.
     *
     * Issue 08:
     * viene usato dall'endpoint:
     *
     * GET /api/products/search
     *
     * Rispetto al metodo search() della Issue 04, questo metodo restituisce
     * una SearchResponseDTO invece di una semplice List<Map<String, Object>>.
     *
     * Questo permette al frontend di ricevere una risposta più pulita,
     * composta da:
     * - lista dei prodotti convertiti in ProductDTO;
     * - totale dei risultati trovati;
     * - numero della pagina corrente;
     * - dimensione della pagina.
     *
     * Supporta anche:
     * - paginazione;
     * - ordinamento opzionale;
     * - filtri opzionali su brand, categoria e prezzo.
     * - lingua della risposta, tramite il parametro lang.
     */
    public SearchResponseDTO searchProducts(
            String query,
            int page,
            int size,
            String sort,
            String brand,
            String categoria,
            Double minPrice,
            Double maxPrice,
            String lang
    ) {
        boolean catalogQuery = isCatalogQuery(query);
        String language = normalizeLang(lang);

        try {
            Map<String, Object> testualeQuery = catalogQuery
                    ? null
                    : buildIssue08TextualQuery(query, language);

            List<Map<String, Object>> filtriAttivi = buildIssue08Filters(
                    brand,
                    categoria,
                    minPrice,
                    maxPrice
            );

            Map<String, Object> boolQuery = new LinkedHashMap<>();

            if (catalogQuery) {
                boolQuery.put("must", Map.of("match_all", Map.of()));
            } else {
                boolQuery.put("must", Map.of("bool", testualeQuery));
            }

            if (!filtriAttivi.isEmpty()) {
                boolQuery.put("filter", filtriAttivi);
            }

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("from", page * size);
            requestBody.put("size", size);
            requestBody.put("query", Map.of("bool", boolQuery));

            List<Map<String, Object>> sortRules = buildIssue08Sort(sort);

            if (!sortRules.isEmpty()) {
                requestBody.put("sort", sortRules);
            }

            JsonNode root = executeSearchRequest(requestBody);
            JsonNode hits = root.path("hits").path("hits");
            long totale = extractTotalHits(root);

            List<ProductDTO> prodotti = new ArrayList<>();

            for (JsonNode hit : hits) {
                Map<String, Object> source = objectMapper.convertValue(
                        hit.path("_source"),
                        new TypeReference<LinkedHashMap<String, Object>>() {}
                );

                source.put("_id", hit.path("_id").asText());
                prodotti.add(toProductDTO(source, language));
            }

            return new SearchResponseDTO(prodotti, totale, page, size);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ricerca prodotti interrotta durante la chiamata a OpenSearch", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante la ricerca prodotti su OpenSearch", e);
        }
    }

    /*
     * Metodo per recuperare un prodotto tramite ID del documento OpenSearch.
     *
     * Issue 08:
     * viene usato dall'endpoint:
     *
     * GET /api/products/{id}
     *
     * Questo metodo è utile quando il frontend mostra una lista di risultati
     * e poi vuole aprire la pagina di dettaglio di un prodotto specifico.
     */
    public ProductDTO getProductById(String id, String lang) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID prodotto non valido");
        }

        try {
            String url = scheme + "://" + host + ":" + port + "/" + indexName + "/_doc/" + id;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() == 404) {
                throw new ProductNotFoundException("Prodotto non trovato con id: " + id);
            }

            if (response.statusCode() >= 400) {
                throw new RuntimeException(
                        "Errore OpenSearch HTTP " + response.statusCode() + ": " + response.body()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());

            if (!root.path("found").asBoolean(false)) {
                throw new ProductNotFoundException("Prodotto non trovato con id: " + id);
            }

            Map<String, Object> source = objectMapper.convertValue(
                    root.path("_source"),
                    new TypeReference<LinkedHashMap<String, Object>>() {}
            );

            source.put("_id", root.path("_id").asText());

            return toProductDTO(source, lang);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Recupero prodotto per ID interrotto", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante il recupero del prodotto per ID", e);
        }
    }

    /*
     * Metodo per recuperare un prodotto tramite codice EAN.
     *
     * Issue 08:
     * viene usato dall'endpoint:
     *
     * GET /api/products/ean/{ean}
     *
     * L'EAN è un codice commerciale del prodotto.
     * In questo caso non si usa il recupero diretto tramite _id,
     * ma una query esatta sul campo "ean".
     */
    public ProductDTO getProductByEan(String ean, String lang) {
        if (ean == null || ean.isBlank()) {
            throw new IllegalArgumentException("EAN prodotto non valido");
        }

        try {
            Map<String, Object> requestBody = Map.of(
                    "size", 1,
                    "query", Map.of(
                            "term", Map.of(
                                    "ean", ean
                            )
                    )
            );

            JsonNode root = executeSearchRequest(requestBody);
            JsonNode hits = root.path("hits").path("hits");

            if (!hits.isArray() || hits.size() == 0) {
                throw new ProductNotFoundException("Prodotto non trovato con EAN: " + ean);
            }

            JsonNode firstHit = hits.get(0);

            Map<String, Object> source = objectMapper.convertValue(
                    firstHit.path("_source"),
                    new TypeReference<LinkedHashMap<String, Object>>() {}
            );

            source.put("_id", firstHit.path("_id").asText());

            return toProductDTO(source, lang);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Recupero prodotto per EAN interrotto", e);
        } catch (IOException e) {
            throw new RuntimeException("Errore durante il recupero del prodotto per EAN", e);
        }
    }

    /*
     * Metodo per restituire i risultati della ricerca in formato NDJSON.
     *
     * Issue 08:
     * NDJSON significa Newline Delimited JSON.
     *
     * Invece di restituire un array JSON:
     *
     * [
     *   {"id": "1", "nome": "Prodotto A"},
     *   {"id": "2", "nome": "Prodotto B"}
     * ]
     *
     * restituisce un oggetto JSON per ogni riga:
     *
     * {"id": "1", "nome": "Prodotto A"}
     * {"id": "2", "nome": "Prodotto B"}
     *
     * Questo formato è utile per esportazioni, streaming o integrazioni
     * che leggono una riga alla volta.
     */
    public String searchProductsAsNdjson(String query, int size) {
        try {
            SearchResponseDTO response = searchProducts(
                    query,
                    0,
                    size,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "it"
            );

            StringBuilder ndjson = new StringBuilder();

            for (ProductDTO product : response.getProdotti()) {
                String jsonLine = objectMapper.writeValueAsString(product);
                ndjson.append(jsonLine).append("\n");
            }

            return ndjson.toString();

        } catch (Exception e) {
            throw new RuntimeException("Errore durante la generazione del formato NDJSON", e);
        }
    }

    /*
     * Costruisce la query testuale usata dalla Issue 08.
     *
     * Questo metodo separa la costruzione della query dal metodo principale,
     * così il codice resta più leggibile e più semplice da mantenere.
     * La lista dei campi usati nel multi_match cambia in base alla lingua:
     * - se lang = "en", vengono privilegiati i campi inglesi;
     * - negli altri casi vengono usati i campi italiani.
     */
    private Map<String, Object> buildIssue08TextualQuery(String query, String lang) {
        String language = normalizeLang(lang);

        List<String> fields = language.equals("en")
                ? List.of(
                "titolo_inglese^5",
                "title_en^5",
                "name_en^5",
                "descrizione_inglese^3",
                "description_en^3",
                "titolo_interno^2",
                "titolo_seo^2",
                "descrizione_seo^1",
                "descrizione_completa^1",
                "tag^2",
                "brand.text^2",
                "categoria.text"
        )
                : List.of(
                "titolo_interno^5",
                "titolo_seo^4",
                "descrizione_seo^3",
                "descrizione_completa^2",
                "tag^2",
                "brand.text^2",
                "categoria.text"
        );
        return Map.of(
                "should", List.of(
                        Map.of(
                                "term", Map.of(
                                        "ean", Map.of(
                                                "value", query,
                                                "boost", 10
                                        )
                                )
                        ),
                        Map.of(
                                "term", Map.of(
                                        "codice_modello", Map.of(
                                                "value", query,
                                                "boost", 8
                                        )
                                )
                        ),
                        Map.of(
                                "multi_match", Map.of(
                                        "query", query,
                                        "fields", List.of(
                                                "titolo_interno^5",
                                                "titolo_seo^4",
                                                "descrizione_seo^3",
                                                "descrizione_completa^2",
                                                "tag^2",
                                                "brand.text^2",
                                                "categoria.text"
                                        ),
                                        "fuzziness", "AUTO",
                                        "operator", "or",
                                        "lenient", true
                                )
                        )
                ),
                "minimum_should_match", 1
        );
    }

    /*
     * Costruisce i filtri opzionali della ricerca prodotti.
     *
     * Issue 08:
     * i filtri permettono al frontend di restringere la ricerca
     * in base a brand, categoria e fascia di prezzo.
     */
    private List<Map<String, Object>> buildIssue08Filters(
            String brand,
            String categoria,
            Double minPrice,
            Double maxPrice
    ) {
        List<Map<String, Object>> filtriAttivi = new ArrayList<>();

        if (brand != null && !brand.isBlank()) {
            filtriAttivi.add(Map.of("term", Map.of("brand", brand)));
        }

        if (categoria != null && !categoria.isBlank()) {
            filtriAttivi.add(Map.of("term", Map.of("categoria", categoria)));
        }

        if (minPrice != null || maxPrice != null) {
            Map<String, Object> priceRange = new LinkedHashMap<>();

            if (minPrice != null) {
                priceRange.put("gte", minPrice);
            }

            if (maxPrice != null) {
                priceRange.put("lte", maxPrice);
            }

            filtriAttivi.add(Map.of("range", Map.of("prezzo", priceRange)));
        }

        return filtriAttivi;
    }

    /*
     * Costruisce l'ordinamento opzionale.
     *
     * Issue 08:
     * se il frontend invia il parametro sort, il backend può ordinare
     * i risultati in base al valore richiesto.
     *
     * Valori supportati:
     * - price_asc: prezzo crescente;
     * - price_desc: prezzo decrescente;
     * - relevance: ordinamento per rilevanza.
     *
     * Se sort è null o non riconosciuto, viene mantenuto l'ordinamento
     * predefinito di OpenSearch basato sullo score.
     */
    private List<Map<String, Object>> buildIssue08Sort(String sort) {
        if (sort == null || sort.isBlank() || sort.equalsIgnoreCase("relevance")) {
            return List.of();
        }

        if (sort.equalsIgnoreCase("price_asc")) {
            return List.of(Map.of("prezzo", Map.of("order", "asc")));
        }

        if (sort.equalsIgnoreCase("price_desc")) {
            return List.of(Map.of("prezzo", Map.of("order", "desc")));
        }

        return List.of();
    }

    /*
     * Esegue una richiesta di ricerca verso OpenSearch.
     *
     * Questo metodo evita di ripetere ogni volta:
     * - costruzione dell'URL;
     * - serializzazione del body in JSON;
     * - invio della richiesta HTTP;
     * - controllo degli errori HTTP;
     * - parsing della risposta JSON.
     */
    private JsonNode executeSearchRequest(Map<String, Object> requestBody)
            throws IOException, InterruptedException {

        String jsonBody = objectMapper.writeValueAsString(requestBody);
        String url = scheme + "://" + host + ":" + port + "/" + indexName + "/_search";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() >= 400) {
            throw new RuntimeException(
                    "Errore OpenSearch HTTP " + response.statusCode() + ": " + response.body()
            );
        }

        return objectMapper.readTree(response.body());
    }

    /*
     * Estrae il numero totale di risultati dalla risposta di OpenSearch.
     *
     * Nelle versioni recenti di OpenSearch il totale si trova in:
     * hits.total.value
     *
     * In alcune risposte più vecchie può invece essere un numero diretto.
     */
    private long extractTotalHits(JsonNode root) {
        JsonNode totalNode = root.path("hits").path("total");

        if (!totalNode.path("value").isMissingNode()) {
            return totalNode.path("value").asLong();
        }

        if (totalNode.isNumber()) {
            return totalNode.asLong();
        }

        return 0;
    }

    /*
     * Funzioni di supporto per leggere i filtri restituiti da OpenSearch.
     * Prendono i dati grezzi e li trasformano in una lista semplice:
     * Nome del filtro -> Numero di prodotti trovati.
     */
    private Map<String, Integer> extractBuckets(JsonNode bucketsNode) {
        Map<String, Integer> map = new LinkedHashMap<>();

        if (!bucketsNode.isMissingNode() && bucketsNode.isArray()) {
            for (JsonNode bucket : bucketsNode) {
                map.put(bucket.path("key").asText(), bucket.path("doc_count").asInt());
            }
        }

        return map;
    }

    /*
     * Estrae i filtri a intervalli, usati specificamente per le fasce di prezzo.
     */
    private Map<String, Integer> extractRangeBuckets(JsonNode bucketsNode) {
        Map<String, Integer> map = new LinkedHashMap<>();

        if (!bucketsNode.isMissingNode() && bucketsNode.isArray()) {
            for (JsonNode bucket : bucketsNode) {
                String key = bucket.path("key").asText();
                map.put(key, bucket.path("doc_count").asInt());
            }
        }

        return map;
    }

    /*
     * Converte un documento OpenSearch in ProductDTO.
     *
     * Issue 08:
     * questo metodo realizza la separazione tra:
     * - struttura interna del documento indicizzato;
     * - struttura della risposta restituita al frontend.
     *
     * In questo modo il controller non espone direttamente Map<String, Object>,
     * ma un oggetto più chiaro e stabile.
     */

    private ProductDTO toProductDTO(Map<String, Object> source) {
        return toProductDTO(source, "it");
    }

    private ProductDTO toProductDTO(Map<String, Object> source,  String lang) {
        String language = normalizeLang(lang);
        ProductDTO product = new ProductDTO();

        product.setId(getStringValue(source, "_id", "id"));
        product.setEan(getStringValue(source, "ean"));
        product.setNome(getStringValue(source, "titolo_interno", "titolo_seo", "nome", "name"));
        product.setBrand(getStringValue(source, "brand"));
        product.setCategoria(getStringValue(source, "categoria"));
        product.setPrezzo(getDoubleValue(source, "prezzo"));
        product.setDisponibile(getAvailabilityValue(source));
        product.setLingua(language);


        if (language.equals("en")) {
            product.setNome(getStringValue(
                    source,
                    "titolo_inglese",
                    "title_en",
                    "name_en",
                    "titolo_interno",
                    "titolo_seo",
                    "nome",
                    "name"
            ));

            product.setDescrizione(getStringValue(
                    source,
                    "descrizione_inglese",
                    "description_en",
                    "descrizione_completa_en",
                    "descrizione_completa_inglese",
                    "descrizione_completa",
                    "descrizione_seo",
                    "descrizione",
                    "description"
            ));
        } else {
            product.setNome(getStringValue(
                    source,
                    "titolo_interno",
                    "titolo_seo",
                    "nome",
                    "name",
                    "titolo_inglese"
            ));

            product.setDescrizione(getStringValue(
                    source,
                    "descrizione_completa",
                    "descrizione_seo",
                    "descrizione",
                    "description",
                    "description_en"
            ));
        }

        product.setImmagineUrl(getStringValue(
                source,
                "immagine_url",
                "immagineUrl",
                "image_url",
                "imageUrl",
                "url_immagine",
                "urlImmagine",
                "image",
                "immagine"
        ));

        product.setCodiceModello(getStringValue(
                source,
                "codice_modello",
                "codiceModello",
                "model_code"
        ));

        return product;
    }

    /*
     * Legge un valore testuale da una Map.
     *
     * Riceve più chiavi perché uno stesso concetto può avere nomi diversi
     * nel dataset, ad esempio:
     * - titolo_interno;
     * - titolo_seo;
     * - nome.
     */
    private String getStringValue(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            Object value = source.get(key);

            if (value != null) {
                String text = String.valueOf(value);

                if (!text.isBlank()) {
                    return text;
                }
            }
        }

        return null;
    }

    /*
     * Legge un valore numerico double da una Map.
     *
     * Il metodo gestisce sia valori già numerici,
     * sia valori salvati come stringhe.
     */
    private Double getDoubleValue(Map<String, Object> source, String key) {
        Object value = source.get(key);

        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            return number.doubleValue();
        }

        try {
            return Double.parseDouble(String.valueOf(value).replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /*
     * Calcola la disponibilità del prodotto.
     *
     * Nel dataset potrebbero esserci due casi:
     * - campo booleano "disponibile";
     * - campo numerico "disponibilita".
     *
     * Se disponibilita > 0, il prodotto viene considerato disponibile.
     */
    private Boolean getAvailabilityValue(Map<String, Object> source) {
        Object disponibile = source.get("disponibile");

        if (disponibile instanceof Boolean booleanValue) {
            return booleanValue;
        }

        Object disponibilita = source.get("disponibilita");

        if (disponibilita instanceof Number number) {
            return number.intValue() > 0;
        }

        if (disponibilita != null) {
            try {
                return Integer.parseInt(String.valueOf(disponibilita)) > 0;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        return null;
    }
}
