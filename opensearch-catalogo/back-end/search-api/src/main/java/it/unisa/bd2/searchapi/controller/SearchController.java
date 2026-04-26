package it.unisa.bd2.searchapi.controller;

import it.unisa.bd2.searchapi.service.SearchService;
import tools.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/api/opensearch/status")
    public JsonNode testConnection() {
        return searchService.testConnection();
    }

    @GetMapping("/api/opensearch/index")
    public JsonNode testIndex() {
        return searchService.testIndex();
    }
}