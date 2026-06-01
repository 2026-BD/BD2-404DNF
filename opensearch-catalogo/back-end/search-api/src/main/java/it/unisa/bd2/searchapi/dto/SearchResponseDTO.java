package it.unisa.bd2.searchapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "DTO che rappresenta la risposta completa di una ricerca prodotti")
public class SearchResponseDTO {

    /*
     * DTO usato per rappresentare la risposta completa di una ricerca.
     *
     * Issue 08:
     * il frontend non riceve solo una lista di prodotti,
     * ma anche informazioni utili per la paginazione.
     *
     * Swagger/OpenAPI:
     * l'annotazione @Schema documenta il DTO nella pagina Swagger UI,
     * mostrando il significato dei campi e alcuni esempi di valore.
     */
    @Schema(
            description = "Lista dei prodotti restituiti dalla ricerca",
            implementation = ProductDTO.class
    )
    private List<ProductDTO> prodotti;

    @Schema(
            description = "Numero totale di prodotti trovati dalla ricerca",
            example = "125"
    )
    private long totale;

    @Schema(
            description = "Numero della pagina corrente. La prima pagina è 0",
            example = "0"
    )
    private int page;

    @Schema(
            description = "Numero massimo di risultati restituiti per pagina",
            example = "10"
    )
    private int size;

    public SearchResponseDTO() {
    }

    public SearchResponseDTO(
            List<ProductDTO> prodotti,
            long totale,
            int page,
            int size
    ) {
        this.prodotti = prodotti;
        this.totale = totale;
        this.page = page;
        this.size = size;
    }

    public List<ProductDTO> getProdotti() {
        return prodotti;
    }

    public long getTotale() {
        return totale;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public void setProdotti(List<ProductDTO> prodotti) {
        this.prodotti = prodotti;
    }

    public void setTotale(long totale) {
        this.totale = totale;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public void setSize(int size) {
        this.size = size;
    }
}