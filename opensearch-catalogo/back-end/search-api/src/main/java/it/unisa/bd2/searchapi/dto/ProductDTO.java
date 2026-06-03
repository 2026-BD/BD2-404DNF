package it.unisa.bd2.searchapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "ProductDTO",
        description = "DTO usato per rappresentare un prodotto restituito dalle API REST del backend."
)
public class ProductDTO {

    /*
     * DTO usato per rappresentare un prodotto nella risposta REST.
     *
     * Issue 08:
     * questo oggetto evita di restituire direttamente al frontend
     * tutta la struttura interna del documento OpenSearch.
     *
     * Swagger/OpenAPI:
     * le annotazioni @Schema descrivono i campi mostrati nella pagina Swagger UI.
     */

    @Schema(
            description = "Identificativo interno del prodotto o del documento indicizzato in OpenSearch.",
            example = "123"
    )
    private String id;

    @Schema(
            description = "Codice EAN del prodotto.",
            example = "8001234567890"
    )
    private String ean;

    @Schema(
            description = "Nome del prodotto nella lingua richiesta.",
            example = "Adattatore bianco"
    )
    private String nome;

    @Schema(
            description = "Brand o marca del prodotto.",
            example = "VIM"
    )
    private String brand;

    @Schema(
            description = "Categoria merceologica del prodotto.",
            example = "Materiale elettrico"
    )
    private String categoria;

    @Schema(
            description = "Prezzo del prodotto.",
            example = "9.99"
    )
    private Double prezzo;

    @Schema(
            description = "Indica se il prodotto è disponibile.",
            example = "true"
    )
    private Boolean disponibile;

    @Schema(
            description = "URL dell'immagine associata al prodotto.",
            example = "https://example.com/prodotto.jpg"
    )
    private String immagineUrl;

    @Schema(
            description = "Descrizione testuale del prodotto nella lingua richiesta.",
            example = "Adattatore elettrico bianco compatibile con impianti civili."
    )
    private String descrizione;

    @Schema(
            description = "Codice modello del prodotto.",
            example = "MOD-123"
    )
    private String codiceModello;

    @Schema(
            description = "Lingua utilizzata per i campi testuali del prodotto.",
            example = "it",
            allowableValues = {"it", "en"}
    )
    private String lingua;

    public ProductDTO() {
    }

    public ProductDTO(
            String id,
            String ean,
            String nome,
            String brand,
            String categoria,
            Double prezzo,
            Boolean disponibile
    ) {
        this.id = id;
        this.ean = ean;
        this.nome = nome;
        this.brand = brand;
        this.categoria = categoria;
        this.prezzo = prezzo;
        this.disponibile = disponibile;
    }

    public String getId() {
        return id;
    }

    public String getEan() {
        return ean;
    }

    public String getNome() {
        return nome;
    }

    public String getBrand() {
        return brand;
    }

    public String getCategoria() {
        return categoria;
    }

    public Double getPrezzo() {
        return prezzo;
    }

    public Boolean getDisponibile() {
        return disponibile;
    }

    public String getImmagineUrl() {
        return immagineUrl;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public String getCodiceModello() {
        return codiceModello;
    }

    public String getLingua() {
        return lingua;
    }

    public void setImmagineUrl(String immagineUrl) {
        this.immagineUrl = immagineUrl;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public void setCodiceModello(String codiceModello) {
        this.codiceModello = codiceModello;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setEan(String ean) {
        this.ean = ean;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public void setPrezzo(Double prezzo) {
        this.prezzo = prezzo;
    }

    public void setDisponibile(Boolean disponibile) {
        this.disponibile = disponibile;
    }

    public void setLingua(String lingua) {
        this.lingua = lingua;
    }
}