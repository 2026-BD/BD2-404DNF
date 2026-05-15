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
}