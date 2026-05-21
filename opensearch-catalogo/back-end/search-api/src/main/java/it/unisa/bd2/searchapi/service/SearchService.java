package it.unisa.bd2.searchapi.service;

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
     * - ricerca esatta su EAN e codice modello.
     */
    public List<Map<String, Object>> search(String query, int size) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        try {
            /*
             * Corpo della query inviata a OpenSearch.
             *
             * La bool query contiene più condizioni in should:
             * - term su ean: ricerca esatta del codice EAN;
             * - term su codice_modello: ricerca esatta del codice modello;
             * - multi_match: ricerca full-text sui campi testuali.
             *
             * minimum_should_match = 1 significa che almeno una delle condizioni
             * deve essere soddisfatta affinché un prodotto venga restituito.
             */
            Map<String, Object> requestBody = Map.of(
                    "size", size,
                    "query", Map.of(
                            "bool", Map.of(
                                    "should", List.of(
                                            /*
                                             * Ricerca esatta per EAN.
                                             * Ha boost alto perché se l'utente cerca un EAN,
                                             * il prodotto corrispondente deve comparire in alto.
                                             */
                                            Map.of(
                                                    "term", Map.of(
                                                            "ean", Map.of(
                                                                    "value", query,
                                                                    "boost", 10
                                                            )
                                                    )
                                            ),

                                            /*
                                             * Ricerca esatta per codice modello.
                                             * Utile quando l'utente cerca direttamente il codice prodotto.
                                             */
                                            Map.of(
                                                    "term", Map.of(
                                                            "codice_modello", Map.of(
                                                                    "value", query,
                                                                    "boost", 8
                                                            )
                                                    )
                                            ),

                                            /*
                                             * Ricerca full-text su più campi del catalogo.
                                             *
                                             * I campi più importanti hanno un peso maggiore:
                                             * - titolo_interno^5: campo più rilevante;
                                             * - titolo_seo^4;
                                             * - descrizione_seo^3;
                                             * - descrizione_completa^2;
                                             * - tag^2;
                                             * - brand.text^2;
                                             * - categoria.text.
                                             *
                                             * fuzziness AUTO permette di recuperare risultati
                                             * anche con piccoli errori di battitura.
                                             */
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

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            String url = scheme + "://" + host + ":" + port + "/" + indexName + "/_search";

            /*
             * Invio della richiesta POST a:
             * /catalogo_prodotti/_search
             */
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

            /*
             * Parsing della risposta OpenSearch.
             * I risultati si trovano in hits.hits.
             */
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode hits = root.path("hits").path("hits");

            List<Map<String, Object>> results = new ArrayList<>();

            /*
             * Per ogni risultato:
             * - si prende il contenuto originale del prodotto da _source;
             * - si aggiunge _id;
             * - si aggiunge _score, cioè il punteggio di rilevanza calcolato da OpenSearch.
             */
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
            /*
             * Corpo della query testuale di base (Logica Issue 04).
             *
             * Contiene le regole per la ricerca dei prodotti:
             * - term su ean e codice_modello: ricerca esatta con boost alti.
             * - multi_match: ricerca full-text sui campi descrittivi con
             * tolleranza agli errori e pesatura (es. titolo_interno^5).
             */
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

            /*
             * Nuova struttura della richiesta a OpenSearch per il Ranking.
             *
             * Issue 05:
             * La boolQuery viene racchiusa all'interno di una function_score.
             * Questo permette di alterare il punteggio base (_score) testuale
             * applicando funzioni matematiche basate su campi numerici specifici.
             */
            Map<String, Object> requestBody = Map.of(
                    "size", size,
                    "query", Map.of(
                            "function_score", Map.of(
                                    "query", Map.of("bool", boolQuery),
                                    "functions", List.of(
                                            /*
                                             * 1. Boost per DISPONIBILITÀ:
                                             * Se il prodotto è in magazzino (disponibilita > 0),
                                             * il punteggio complessivo viene moltiplicato per 1.5.
                                             */
                                            Map.of(
                                                    "filter", Map.of("range", Map.of("disponibilita", Map.of("gt", 0))),
                                                    "weight", 1.5
                                            ),

                                            /*
                                             * 2. Boost per ACQUISTI:
                                             * Applica un incremento logaritmico (log1p) basato sulle vendite.
                                             * Si usa il logaritmo per evitare che un numero altissimo
                                             * di acquisti sovrasti completamente la rilevanza testuale.
                                             */
                                            Map.of(
                                                    "field_value_factor", Map.of("field", "acquisti", "modifier", "log1p", "factor", 0.1, "missing", 0)
                                            ),

                                            /*
                                             * 3. Boost per VISUALIZZAZIONI:
                                             * Applica un incremento logaritmico basato sulla popolarità
                                             * visiva del prodotto nel catalogo.
                                             */
                                            Map.of(
                                                    "field_value_factor", Map.of("field", "visualizzazioni", "modifier", "log1p", "factor", 0.05, "missing", 0)
                                            ),

                                            /*
                                             * 4. Boost per VOTI:
                                             * Premia i prodotti con recensioni alte applicando un
                                             * fattore di crescita dolce (logaritmico).
                                             */
                                            Map.of(
                                                    "field_value_factor", Map.of("field", "voti", "modifier", "log1p", "factor", 0.1, "missing", 0)
                                            )
                                    ),
                                    /*
                                     * score_mode: moltiplica tra loro i risultati delle singole functions.
                                     * boost_mode: moltiplica il totale delle functions per il punteggio base della query testuale.
                                     */
                                    "score_mode", "multiply",
                                    "boost_mode", "multiply"
                            )
                    )
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);
            String url = scheme + "://" + host + ":" + port + "/" + indexName + "/_search";

            /*
             * Invio della richiesta POST a OpenSearch.
             */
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
                throw new RuntimeException("Errore OpenSearch HTTP " + response.statusCode() + ": " + response.body());
            }

            /*
             * Parsing della risposta JSON restituita da OpenSearch.
             * I risultati ordinati dal nuovo algoritmo di ranking si trovano in hits.hits.
             */
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode hits = root.path("hits").path("hits");

            List<Map<String, Object>> results = new ArrayList<>();

            /*
             * Per ogni risultato:
             * - si estrae il contenuto originale da _source;
             * - si integra l'ID del documento;
             * - si include lo _score ricalcolato dall'algoritmo di ranking.
             */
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
     *
     *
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

            JsonNode root = objectMapper.readTree(response.body());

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
     *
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

            JsonNode root = objectMapper.readTree(response.body());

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


    /* Issue 06:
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
    public Map<String, Object> facetedSearch(String query, int size, String brand, String categoria, Double minPrice, Double maxPrice) {
        if (query == null || query.isBlank()) {
            return Map.of("risultati", List.of(), "filtri", Map.of());
        }

        try {
            // Definizione della query testuale base
            Map<String, Object> testualeQuery = Map.of(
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

            // Preparazione filtri (se l'utente ha selezionato un brand, categoria o prezzo)
            List<Map<String, Object>> filtriAttivi = new ArrayList<>();

            if (brand != null && !brand.isBlank()) {
                filtriAttivi.add(Map.of("term", Map.of("brand", brand)));
            }
            if (categoria != null && !categoria.isBlank()) {
                filtriAttivi.add(Map.of("term", Map.of("categoria", categoria)));
            }
            if (minPrice != null || maxPrice != null) {
                Map<String, Object> priceRange = new LinkedHashMap<>();
                if (minPrice != null) priceRange.put("gte", minPrice);
                if (maxPrice != null) priceRange.put("lte", maxPrice);
                filtriAttivi.add(Map.of("range", Map.of("prezzo", priceRange)));
            }

            // Combinazione testo e filtri in una bool query principale
            Map<String, Object> boolQuery = new LinkedHashMap<>();
            boolQuery.put("must", Map.of("bool", testualeQuery));
            if (!filtriAttivi.isEmpty()) {
                boolQuery.put("filter", filtriAttivi);
            }

            // Issue 07 - Definizione delle aggregazioni (Faceted Search)
            Map<String, Object> aggregations = Map.of(
                    // Conta i prodotti per ogni brand e categorie
                    "filtro_brand", Map.of("terms", Map.of("field", "brand", "size", 10)),
                    "filtro_categoria", Map.of("terms", Map.of("field", "categoria", "size", 10)),
                    // Crea fasce di prezzo prefissate
                    "filtro_prezzo", Map.of(
                            "range", Map.of(
                                    "field", "prezzo",
                                    "ranges", List.of(
                                            Map.of("to", 10.0),                  // Fino a 10€
                                            Map.of("from", 10.0, "to", 30.0),    // Da 10 a 30€
                                            Map.of("from", 30.0, "to", 100.0),   // Da 30 a 100€
                                            Map.of("from", 100.0)                // Oltre i 100€
                                    )
                            )
                    )
            );

            Map<String, Object> requestBody = Map.of(
                    "size", size,
                    "query", Map.of("bool", boolQuery),
                    "aggs", aggregations
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);
            String url = scheme + "://" + host + ":" + port + "/" + indexName + "/_search";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 400) {
                throw new RuntimeException("Errore OpenSearch HTTP " + response.statusCode() + ": " + response.body());
            }

            // Estrazione sia di HITS che di AGGS)
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode hits = root.path("hits").path("hits");
            JsonNode aggs = root.path("aggregations");

            // Estrazione risultati prodotti
            List<Map<String, Object>> risultati = new ArrayList<>();
            for (JsonNode hit : hits) {
                Map<String, Object> source = objectMapper.convertValue(
                        hit.path("_source"), new TypeReference<LinkedHashMap<String, Object>>() {}
                );
                source.put("_id", hit.path("_id").asText());
                risultati.add(source);
            }

            // Estrazione aggregazioni (filtri da mostrare)
            Map<String, Object> filtri = new LinkedHashMap<>();
            filtri.put("brand", extractBuckets(aggs.path("filtro_brand").path("buckets")));
            filtri.put("categorie", extractBuckets(aggs.path("filtro_categoria").path("buckets")));
            filtri.put("prezzi", extractRangeBuckets(aggs.path("filtro_prezzo").path("buckets")));

            // Costruzione della risposta finale che contiene tutto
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
     * Funzioni di supporto per leggere i filtri restituiti da OpenSearch.
     * Prendono i dati grezzi e li trasformano in una lista semplice:
     * Nome del filtro -> Numero di prodotti trovati (es. "Vimar" -> 15).
     */

    // Estrae i filtri testuali, come Brand e Categoria
    private Map<String, Integer> extractBuckets(JsonNode bucketsNode) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (!bucketsNode.isMissingNode() && bucketsNode.isArray()) {
            for (JsonNode bucket : bucketsNode) {
                map.put(bucket.path("key").asText(), bucket.path("doc_count").asInt());
            }
        }
        return map;
    }

    // Estrae i filtri a intervalli, usati specificamente per le fasce di Prezzo
    private Map<String, Integer> extractRangeBuckets(JsonNode bucketsNode) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (!bucketsNode.isMissingNode() && bucketsNode.isArray()) {
            for (JsonNode bucket : bucketsNode) {
                // Recupera il nome della fascia di prezzo creata da OpenSearch, es: "10.0-30.0"
                String key = bucket.path("key").asText();
                map.put(key, bucket.path("doc_count").asInt());
            }
        }
        return map;
    }

}