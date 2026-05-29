package it.unisa.bd2.searchapi.dto;

public class ProductDTO {

    /*
     * DTO usato per rappresentare un prodotto nella risposta REST.
     *
     * Issue 08:
     * questo oggetto evita di restituire direttamente al frontend
     * tutta la struttura interna del documento OpenSearch.
     */
    private String id;
    private String ean;
    private String nome;
    private String brand;
    private String categoria;
    private Double prezzo;
    private Boolean disponibile;
    private String immagineUrl;
    private String descrizione;
    private String codiceModello;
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
    public String getLingua() { return lingua; }
    public void setImmagineUrl(String immagineUrl) {
        this.immagineUrl = immagineUrl;
    }
    public void setDescrizione(String descrizione) { this.descrizione = descrizione; }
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
    public void setLingua(String lingua) { this.lingua = lingua; }
}