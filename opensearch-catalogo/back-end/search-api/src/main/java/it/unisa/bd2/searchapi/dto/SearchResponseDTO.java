package it.unisa.bd2.searchapi.dto;

import java.util.List;

public class SearchResponseDTO {

    /*
     * DTO usato per rappresentare la risposta completa di una ricerca.
     *
     * Issue 08:
     * il frontend non riceve solo una lista di prodotti,
     * ma anche informazioni utili per la paginazione.
     */
    private List<ProductDTO> prodotti;
    private long totale;
    private int page;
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