/*
 * File principale del frontend.
 *
 * Questo script gestisce:
 * - ricerca prodotti;
 * - autocomplete;
 * - suggerimenti query;
 * - filtri per brand, categoria e prezzo;
 * - ordinamento;
 * - paginazione;
 * - dettaglio prodotto tramite modal;
 * - multilingua italiano/inglese.
 */

/*
 * URL base del backend.
 *
 * Lasciato vuoto perché il frontend chiama le API
 * usando lo stesso host su cui è servita l'applicazione.
 */
const BASE_URL = "";

/*
 * Query speciale usata per indicare la ricerca su tutto il catalogo.
 *
 * Quando l'utente non inserisce testo nella barra di ricerca,
 * viene inviata questa query al backend per recuperare tutti i prodotti.
 */
const ALL_PRODUCTS_QUERY = "*";

/*
 * Stato globale dell'applicazione.
 *
 * Questo oggetto mantiene le informazioni correnti della pagina:
 * - query ricercata;
 * - pagina corrente;
 * - numero di risultati per pagina;
 * - totale risultati;
 * - ordinamento;
 * - filtri attivi;
 * - lingua selezionata.
 */
const state = {
    query: "",
    page: 0,
    size: 8,
    total: 0,
    sort: "relevance",
    brand: "",
    categoria: "",
    minPrice: "",
    maxPrice: "",
    lang: localStorage.getItem("catalogLanguage") || "it"
};

/*
 * Riferimenti agli elementi HTML principali.
 *
 * Centralizzare qui gli elementi evita di ripetere continuamente
 * document.getElementById(...) nel resto del codice.
 */
const els = {
    languageSelect: document.getElementById("languageSelect"),

    searchInput: document.getElementById("searchInput"),
    searchButton: document.getElementById("searchButton"),
    autocompleteBox: document.getElementById("autocompleteBox"),
    querySuggestionBox: document.getElementById("querySuggestionBox"),

    brandFilter: document.getElementById("brandFilter"),
    categoryFilter: document.getElementById("categoryFilter"),
    minPriceFilter: document.getElementById("minPriceFilter"),
    maxPriceFilter: document.getElementById("maxPriceFilter"),
    sortSelect: document.getElementById("sortSelect"),
    applyFiltersButton: document.getElementById("applyFiltersButton"),
    resetFiltersButton: document.getElementById("resetFiltersButton"),

    brandFacets: document.getElementById("brandFacets"),
    categoryFacets: document.getElementById("categoryFacets"),
    priceFacets: document.getElementById("priceFacets"),
    activeFiltersBox: document.getElementById("activeFiltersBox"),

    resultsGrid: document.getElementById("resultsGrid"),
    resultsInfo: document.getElementById("resultsInfo"),
    activeQueryBadge: document.getElementById("activeQueryBadge"),

    productModal: document.getElementById("productModal"),
    modalOverlay: document.getElementById("modalOverlay"),
    closeModalButton: document.getElementById("closeModalButton"),
    modalBody: document.getElementById("modalBody"),

    prevPageButton: document.getElementById("prevPageButton"),
    nextPageButton: document.getElementById("nextPageButton"),
    pageInfo: document.getElementById("pageInfo")
};

/*
 * Dizionario delle traduzioni.
 *
 * La chiave principale identifica la lingua:
 * - it: italiano;
 * - en: inglese.
 *
 * Ogni sotto-oggetto contiene le stringhe usate nell'interfaccia.
 */
const TRANSLATIONS = {
    it: {
        documentTitle: "Catalogo Prodotti",

        brandSubtitle: "Product finder",

        languageLabel: "Lingua",

        headerSearchTitle: "Cerca",
        headerSearchSubtitle: "per nome, brand o EAN",
        headerCatalogTitle: "Catalogo",
        headerCatalogSubtitle: "sfoglia prodotti",

        heroKicker: "Catalogo prodotti",
        heroTitle: "Trova il prodotto giusto in pochi istanti",
        heroText: "Cerca nel catalogo, filtra i risultati e apri il dettaglio del prodotto in modo rapido, con immagine, prezzo, disponibilità e informazioni principali.",

        mockCatalog: "Catalogo",
        mockProducts: "Prodotti",

        searchPlaceholder: "Cerca per prodotto, brand, categoria o codice EAN...",
        searchButton: "Cerca",

        filterKicker: "Affina",
        filtersTitle: "Filtri",
        resetButton: "Reset",
        brand: "Brand",
        category: "Categoria",
        singleChoice: "Una scelta",
        minPrice: "Prezzo min.",
        maxPrice: "Prezzo max.",
        sortLabel: "Ordinamento",
        sortRelevance: "Rilevanza",
        sortPriceAsc: "Prezzo crescente",
        sortPriceDesc: "Prezzo decrescente",
        applyFilters: "Applica filtri",
        activeFiltersTitle: "Filtri applicati",
        noFilters: "Nessun filtro applicato.",

        catalogKicker: "Catalogo",
        productsTitle: "Prodotti",
        initialResultsInfo: "Inserisci una query per iniziare.",
        allProducts: "Tutto il catalogo",

        loadingProducts: "Caricamento prodotti...",
        loadingMessage: "Recupero dei prodotti in corso...",
        noProducts: "Nessun prodotto trovato.",
        noResults: "Nessun risultato disponibile per questa ricerca.",

        queryLabel: "Query",
        similarResults: "Risultati simili",
        productsFound: "prodotti trovati",
        catalogProducts: "prodotti del catalogo",
        foundFor: "prodotti trovati per",
        closestTerm: "termine più vicino a",

        productDetail: "Visualizza dettaglio",
        price: "Prezzo",
        available: "Disponibile",
        notAvailable: "Non disponibile",
        notAvailableShort: "Non disp.",
        priceUnavailable: "Prezzo n.d.",
        brandUnavailable: "Brand n.d.",
        categoryUnavailable: "Categoria n.d.",
        eanUnavailable: "EAN n.d.",
        unnamedProduct: "Prodotto senza nome",
        descriptionUnavailable: "Descrizione non disponibile per questo prodotto.",

        id: "ID",
        ean: "EAN",
        modelCode: "Codice modello",
        availability: "Disponibilità",

        searches: "Ricerche",
        products: "Prodotti",
        similarProductsFor: "Prodotti simili per",
        noQuickProducts: "Nessun prodotto rapido disponibile. Premi Invio per cercare nel catalogo.",
        noDirectResults: "Nessun risultato diretto. Cerca prodotti simili con:",

        fromPrice: "da",
        upToPrice: "fino a",

        prevPage: "Indietro",
        nextPage: "Avanti",
        page: "Pagina",
        of: "di",

        errorSearch: "Errore durante la ricerca.",
        errorSearchMessage: "Errore durante la ricerca. Controlla che backend e OpenSearch siano avviati.",

        loadingBrands: "Caricamento brand...",
        loadingCategories: "Caricamento categorie...",
        noBrands: "Nessun brand disponibile al momento.",
        noCategories: "Nessuna categoria disponibile al momento.",
        brandsUnavailable: "Brand non disponibili.",
        categoriesUnavailable: "Categorie non disponibili."
    },

    en: {
        documentTitle: "Product Catalog",

        brandSubtitle: "Product finder",

        languageLabel: "Language",

        headerSearchTitle: "Search",
        headerSearchSubtitle: "by name, brand or EAN",
        headerCatalogTitle: "Catalog",
        headerCatalogSubtitle: "browse products",

        heroKicker: "Product catalog",
        heroTitle: "Find the right product in just a few moments",
        heroText: "Search the catalog, filter results and open product details quickly, including image, price, availability and main information.",

        mockCatalog: "Catalog",
        mockProducts: "Products",

        searchPlaceholder: "Search by product, brand, category or EAN code...",
        searchButton: "Search",

        filterKicker: "Refine",
        filtersTitle: "Filters",
        resetButton: "Reset",
        brand: "Brand",
        category: "Category",
        singleChoice: "Single choice",
        minPrice: "Min. price",
        maxPrice: "Max. price",
        sortLabel: "Sort by",
        sortRelevance: "Relevance",
        sortPriceAsc: "Lowest price",
        sortPriceDesc: "Highest price",
        applyFilters: "Apply filters",
        activeFiltersTitle: "Applied filters",
        noFilters: "No filters applied.",

        catalogKicker: "Catalog",
        productsTitle: "Products",
        initialResultsInfo: "Enter a search query to start.",
        allProducts: "Full catalog",

        loadingProducts: "Loading products...",
        loadingMessage: "Retrieving products...",
        noProducts: "No products found.",
        noResults: "No results available for this search.",

        queryLabel: "Query",
        similarResults: "Similar results",
        productsFound: "products found",
        catalogProducts: "catalog products",
        foundFor: "products found for",
        closestTerm: "closest term to",

        productDetail: "View details",
        price: "Price",
        available: "Available",
        notAvailable: "Not available",
        notAvailableShort: "Unavailable",
        priceUnavailable: "Price n/a",
        brandUnavailable: "Brand n/a",
        categoryUnavailable: "Category n/a",
        eanUnavailable: "EAN n/a",
        unnamedProduct: "Unnamed product",
        descriptionUnavailable: "Description not available for this product.",

        id: "ID",
        ean: "EAN",
        modelCode: "Model code",
        availability: "Availability",

        searches: "Searches",
        products: "Products",
        similarProductsFor: "Similar products for",
        noQuickProducts: "No quick products available. Press Enter to search the catalog.",
        noDirectResults: "No direct results. Search similar products with:",

        fromPrice: "from",
        upToPrice: "up to",

        prevPage: "Previous",
        nextPage: "Next",
        page: "Page",
        of: "of",

        errorSearch: "Search error.",
        errorSearchMessage: "Search error. Check that backend and OpenSearch are running.",

        loadingBrands: "Loading brands...",
        loadingCategories: "Loading categories...",
        noBrands: "No brands available at the moment.",
        noCategories: "No categories available at the moment.",
        brandsUnavailable: "Brands unavailable.",
        categoriesUnavailable: "Categories unavailable."
    }
};

/*
 * Oggetto con le funzioni per costruire gli URL delle API.
 *
 * In questo modo gli endpoint sono definiti in un unico punto
 * e il resto del codice non dipende da stringhe duplicate.
 */
const API = {
    searchProducts: (params) => `${BASE_URL}/api/products/search?${params.toString()}`,

    autocomplete: (query) =>
        `${BASE_URL}/api/search/autocomplete?q=${encodeURIComponent(query)}&size=4`,

    querySuggest: (query) =>
        `${BASE_URL}/api/search/query-suggest?q=${encodeURIComponent(query)}&size=3`,

    facetedSearch: (params) =>
        `${BASE_URL}/api/search/faceted?${params.toString()}`,

    productById: (id) =>
        `${BASE_URL}/api/products/${encodeURIComponent(id)}?lang=${encodeURIComponent(getCurrentLanguage())}`,

    productByEan: (ean) =>
        `${BASE_URL}/api/products/ean/${encodeURIComponent(ean)}?lang=${encodeURIComponent(getCurrentLanguage())}`
};

/*
 * Controller delle richieste HTTP.
 *
 * Vengono usati AbortController per annullare richieste precedenti
 * quando l'utente effettua rapidamente nuove ricerche o cambia filtro.
 */
const requestControllers = {
    search: null,
    autocomplete: null,
    facets: null,
    detail: null,
    initialFilters: null
};

/*
 * Filtri selezionati dall'utente.
 *
 * Attualmente viene gestita una sola scelta per brand
 * e una sola scelta per categoria.
 *
 * Le liste vengono comunque mantenute come array
 * per rendere più semplice una futura estensione a filtri multipli.
 */
const selectedFilters = {
    brands: [],
    categories: []
};

/*
 * Cache locale delle opzioni disponibili nei filtri.
 *
 * Serve per evitare di perdere brand e categorie già caricati
 * e per aggiornare dinamicamente le opzioni selezionabili.
 */
const facetOptionCache = {
    brand: new Map(),
    categoria: new Map()
};

/*
 * Percorso opzionale di un file statico contenente brand e categorie.
 *
 * Se il file non esiste, il frontend continua comunque a usare
 * le API disponibili.
 */
const STATIC_FILTERS_URL = `${BASE_URL}/data/filters.json`;

/*
 * Timer usato per ritardare leggermente il caricamento delle facet dinamiche.
 *
 * Questo evita troppe chiamate ravvicinate al backend.
 */
let facetsTimer = null;

/*
 * Flag per evitare di caricare più volte i filtri iniziali.
 */
let initialFiltersLoaded = false;

/*
 * Inizializzazione dell'applicazione.
 *
 * Quando il DOM è pronto:
 * - imposta la lingua corrente;
 * - collega gli eventi;
 * - applica le traduzioni;
 * - carica i filtri iniziali;
 * - mostra il catalogo completo.
 */
document.addEventListener("DOMContentLoaded", () => {
    if (els.languageSelect) {
        els.languageSelect.value = getCurrentLanguage();
    }

    bindEvents();
    applyLanguageTexts();
    updateActiveFilters();

    /*
     * All'avvio:
     * 1. vengono caricati brand e categorie disponibili;
     * 2. viene mostrato tutto il catalogo.
     */
    loadInitialFilterOptions();
    search("", 0, { allowCorrection: false });
});

/*
 * Collega tutti gli eventi dell'interfaccia.
 *
 * Questa funzione gestisce:
 * - click sul pulsante di ricerca;
 * - invio dalla barra di ricerca;
 * - autocomplete;
 * - applicazione e reset dei filtri;
 * - cambio lingua;
 * - paginazione;
 * - apertura e chiusura della modal.
 */
function bindEvents() {
    els.searchButton?.addEventListener("click", () => {
        search(getCurrentSearchQuery(), 0);
    });

    els.searchInput?.addEventListener("keydown", (event) => {
        if (event.key === "Enter") {
            search(getCurrentSearchQuery(), 0);
        }

        if (event.key === "Escape") {
            hideAutocomplete();
            closeProductModal();
        }
    });

    /*
     * L'autocomplete viene eseguito con debounce,
     * cioè solo dopo che l'utente ha smesso di scrivere
     * per un breve intervallo di tempo.
     */
    els.searchInput?.addEventListener("input", debounce(handleSearchInputChange, 500));

    els.applyFiltersButton?.addEventListener("click", () => {
        readFiltersFromUI();
        search(getCurrentSearchQuery(), 0, { allowCorrection: false });
    });

    els.resetFiltersButton?.addEventListener("click", () => {
        resetFilters();
        search("", 0, { allowCorrection: false });
    });

    /*
     * Prezzo e ordinamento vengono applicati automaticamente
     * quando cambia il relativo controllo.
     */
    [els.minPriceFilter, els.maxPriceFilter, els.sortSelect].forEach((element) => {
        element?.addEventListener("change", () => {
            updateActiveFilters();
            search(getCurrentSearchQuery(), 0, { allowCorrection: false });
        });
    });

    els.prevPageButton?.addEventListener("click", () => {
        if (state.page > 0) {
            search(state.query, state.page - 1, { allowCorrection: false });
        }
    });

    els.nextPageButton?.addEventListener("click", () => {
        const lastPage = Math.max(0, Math.ceil(state.total / state.size) - 1);

        if (state.page < lastPage) {
            search(state.query, state.page + 1, { allowCorrection: false });
        }
    });

    els.closeModalButton?.addEventListener("click", closeProductModal);
    els.modalOverlay?.addEventListener("click", closeProductModal);

    /*
     * Cambio lingua.
     *
     * La lingua viene salvata nel localStorage in modo che,
     * al prossimo caricamento della pagina, venga mantenuta
     * la scelta precedente dell'utente.
     */
    els.languageSelect?.addEventListener("change", () => {
        state.lang = getCurrentLanguageFromSelect();
        localStorage.setItem("catalogLanguage", state.lang);

        applyLanguageTexts();

        /*
         * Quando cambia lingua viene rilanciata la ricerca corrente.
         * Il backend riceve il parametro lang=it oppure lang=en.
         */
        search(getCurrentSearchQuery(), 0, { allowCorrection: false });
    });

    /*
     * Chiusura globale con tasto Escape.
     */
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape") {
            hideAutocomplete();
            closeProductModal();
        }
    });

    /*
     * Se l'utente clicca fuori dalla barra di ricerca,
     * l'autocomplete viene nascosto.
     */
    document.addEventListener("click", (event) => {
        if (!event.target.closest(".search-input-wrapper")) {
            hideAutocomplete();
        }
    });
}

/*
 * Restituisce la lingua corrente normalizzata.
 *
 * Se il valore salvato non è valido, viene usato l'italiano.
 */
function getCurrentLanguage() {
    return state.lang === "en" ? "en" : "it";
}

/*
 * Legge la lingua direttamente dalla select.
 */
function getCurrentLanguageFromSelect() {
    return els.languageSelect?.value === "en" ? "en" : "it";
}

/*
 * Funzione di traduzione.
 *
 * Cerca la chiave nella lingua corrente.
 * Se la chiave non esiste, usa il fallback italiano.
 * Se manca anche in italiano, restituisce la chiave stessa.
 */
function t(key) {
    const language = getCurrentLanguage();

    return TRANSLATIONS[language]?.[key]
        || TRANSLATIONS.it[key]
        || key;
}

/*
 * Applica tutte le traduzioni all'interfaccia.
 *
 * Supporta due modalità:
 * 1. elementi con attributi data-i18n;
 * 2. fallback manuale per l'HTML già esistente.
 */
function applyLanguageTexts() {
    document.documentElement.lang = getCurrentLanguage();
    document.title = t("documentTitle");

    /*
     * Traduzione automatica degli elementi con data-i18n.
     */
    document.querySelectorAll("[data-i18n]").forEach((element) => {
        const key = element.dataset.i18n;
        element.textContent = t(key);
    });

    /*
     * Traduzione automatica dei placeholder con data-i18n-placeholder.
     */
    document.querySelectorAll("[data-i18n-placeholder]").forEach((element) => {
        const key = element.dataset.i18nPlaceholder;
        element.placeholder = t(key);
    });

    /*
     * Fallback per l'HTML attuale,
     * anche se non sono ancora stati aggiunti data-i18n.
     */
    setText(".brand-text small", t("brandSubtitle"));

    setText(".language-switcher span", t("languageLabel"));

    const headerChips = document.querySelectorAll(".header-chip");

    if (headerChips[0]) {
        setTextInside(headerChips[0], "strong", t("headerSearchTitle"));
        setTextInside(headerChips[0], "small", t("headerSearchSubtitle"));
    }

    if (headerChips[1]) {
        setTextInside(headerChips[1], "strong", t("headerCatalogTitle"));
        setTextInside(headerChips[1], "small", t("headerCatalogSubtitle"));
    }

    setText(".hero-content .eyebrow", t("heroKicker"));
    setText(".hero-content h1", t("heroTitle"));
    setText(".hero-content .hero-text", t("heroText"));

    setText(".card-label", t("mockCatalog"));
    setText(".hero-card-small small", t("mockCatalog"));
    setText(".hero-card-small strong", t("mockProducts"));

    if (els.searchInput) {
        els.searchInput.placeholder = t("searchPlaceholder");
    }

    if (els.searchButton) {
        els.searchButton.textContent = t("searchButton");
    }

    setText(".filters-panel .section-kicker", t("filterKicker"));
    setText(".filters-panel .panel-header h2", t("filtersTitle"));

    if (els.resetFiltersButton) {
        els.resetFiltersButton.textContent = t("resetButton");
    }

    const filterBlocks = document.querySelectorAll(".filter-block");

    if (filterBlocks[0]) {
        setTextInside(filterBlocks[0], ".filter-label-row span", t("brand"));
        setTextInside(filterBlocks[0], ".filter-label-row small", t("singleChoice"));
    }

    if (filterBlocks[1]) {
        setTextInside(filterBlocks[1], ".filter-label-row span", t("category"));
        setTextInside(filterBlocks[1], ".filter-label-row small", t("singleChoice"));
    }

    const priceLabels = document.querySelectorAll(".price-grid label");

    if (priceLabels[0]) {
        setLabelTextKeepingControl(priceLabels[0], t("minPrice"));
    }

    if (priceLabels[1]) {
        setLabelTextKeepingControl(priceLabels[1], t("maxPrice"));
    }

    const sortLabel = els.sortSelect?.closest("label");

    if (sortLabel) {
        setLabelTextKeepingControl(sortLabel, t("sortLabel"));
    }

    /*
     * Traduzione delle opzioni della select di ordinamento.
     */
    if (els.sortSelect) {
        setOptionText("relevance", t("sortRelevance"));
        setOptionText("price_asc", t("sortPriceAsc"));
        setOptionText("price_desc", t("sortPriceDesc"));
    }

    if (els.applyFiltersButton) {
        els.applyFiltersButton.textContent = t("applyFilters");
    }

    setText(".active-filters-area h3", t("activeFiltersTitle"));

    setText(".results-panel .section-kicker", t("catalogKicker"));
    setText(".results-panel .panel-header h2", t("productsTitle"));

    if (state.total === 0 && !state.query && els.resultsInfo) {
        els.resultsInfo.textContent = t("initialResultsInfo");
    }

    if (els.prevPageButton) {
        els.prevPageButton.textContent = t("prevPage");
    }

    if (els.nextPageButton) {
        els.nextPageButton.textContent = t("nextPage");
    }

    /*
     * Dopo il cambio lingua vengono aggiornati anche:
     * - chip dei filtri;
     * - testo della paginazione.
     */
    updateActiveFilters();
    renderPagination();
}

/*
 * Imposta il testo di un elemento identificato da un selettore CSS.
 */
function setText(selector, value) {
    const element = document.querySelector(selector);

    if (element) {
        element.textContent = value;
    }
}

/*
 * Imposta il testo di un elemento figlio all'interno di un parent.
 */
function setTextInside(parent, selector, value) {
    const element = parent.querySelector(selector);

    if (element) {
        element.textContent = value;
    }
}

/*
 * Aggiorna il testo di una option della select di ordinamento.
 */
function setOptionText(value, text) {
    const option = els.sortSelect?.querySelector(`option[value="${value}"]`);

    if (option) {
        option.textContent = text;
    }
}

/*
 * Aggiorna il testo di una label senza eliminare input o select interni.
 *
 * È utile per label del tipo:
 * <label>Prezzo min. <input /></label>
 */
function setLabelTextKeepingControl(label, text) {
    const control = label.querySelector("input, select");

    if (!control) {
        label.textContent = text;
        return;
    }

    let textNode = Array.from(label.childNodes).find((node) => {
        return node.nodeType === Node.TEXT_NODE && node.textContent.trim();
    });

    if (textNode) {
        textNode.textContent = `${text} `;
        return;
    }

    const span = label.querySelector("span");

    if (span) {
        span.textContent = text;
        return;
    }

    label.insertBefore(document.createTextNode(`${text} `), control);
}

/*
 * Metodo principale per la ricerca dei prodotti.
 *
 * Gestisce:
 * - annullamento della ricerca precedente;
 * - eventuale correzione della query;
 * - lettura dei filtri;
 * - chiamata al backend;
 * - rendering dei risultati;
 * - aggiornamento della paginazione;
 * - caricamento delle facet dinamiche.
 */
async function search(query, page = 0, options = {}) {
    if (requestControllers.search) {
        requestControllers.search.abort();
    }

    const controller = new AbortController();
    requestControllers.search = controller;

    const originalQuery = String(query || "").trim();
    const isCatalogSearch = originalQuery === "" || originalQuery === ALL_PRODUCTS_QUERY;

    /*
     * La correzione automatica viene usata solo quando:
     * - non si sta visualizzando tutto il catalogo;
     * - non è stata disabilitata;
     * - ci si trova sulla prima pagina.
     */
    const allowCorrection = !isCatalogSearch && options.allowCorrection !== false && page === 0;

    let effectiveQuery = isCatalogSearch ? "" : originalQuery;

    hideAutocomplete();
    hideQuerySuggestions();
    renderLoadingState();

    try {
        /*
         * Prima della ricerca effettiva, il frontend prova a ottenere
         * dal backend un suggerimento più vicino alla query inserita.
         */
        if (allowCorrection) {
            const correction = await findBestCorrection(originalQuery, controller.signal);

            if (controller.signal.aborted) {
                return;
            }

            if (correction) {
                effectiveQuery = correction;
            }
        }

        state.query = effectiveQuery;
        state.page = page;

        readFiltersFromUI();

        if (!isCatalogSearch && els.searchInput) {
            els.searchInput.value = effectiveQuery;
        }

        const params = buildSearchParams();

        const response = await fetch(API.searchProducts(params), {
            signal: controller.signal
        });

        if (!response.ok) {
            const errorText = await safeReadText(response);
            throw new Error(errorText || `HTTP error ${response.status}`);
        }

        const data = await response.json();

        if (controller.signal.aborted) {
            return;
        }

        state.total = Number(data.totale || 0);
        state.page = Number(data.page || page);
        state.size = Number(data.size || state.size);

        const products = Array.isArray(data.prodotti) ? data.prodotti : [];

        /*
         * Le opzioni dei filtri vengono arricchite anche usando
         * i prodotti ricevuti nella risposta corrente.
         */
        mergeFacetOptionsFromProducts(products);
        refreshSelectableFilterGroups();

        const wasCorrected =
            effectiveQuery &&
            originalQuery &&
            effectiveQuery.toLowerCase() !== originalQuery.toLowerCase();

        renderResults(products, {
            originalQuery: wasCorrected ? originalQuery : null,
            correctedQuery: effectiveQuery
        });

        renderPagination();
        scheduleDynamicFacets();

        /*
         * Se non ci sono prodotti e non è stata trovata una correzione,
         * vengono mostrati eventuali suggerimenti alternativi.
         */
        if (products.length === 0 && originalQuery && !wasCorrected) {
            loadQuerySuggestions(originalQuery);
        }
    } catch (error) {
        if (error.name === "AbortError") {
            return;
        }

        console.error(error);
        renderErrorState(t("errorSearchMessage"));
    } finally {
        if (requestControllers.search === controller) {
            requestControllers.search = null;
        }
    }
}

/*
 * Costruisce i parametri da inviare all'endpoint di ricerca.
 *
 * I parametri includono:
 * - query;
 * - pagina;
 * - dimensione pagina;
 * - lingua;
 * - ordinamento;
 * - filtri.
 */
function buildSearchParams() {
    const params = new URLSearchParams();

    params.set("q", state.query || ALL_PRODUCTS_QUERY);
    params.set("page", String(state.page));
    params.set("size", String(state.size));
    params.set("lang", getCurrentLanguage());

    if (state.sort && state.sort !== "relevance") {
        params.set("sort", state.sort);
    }

    if (state.brand) {
        params.set("brand", state.brand);
    }

    if (state.categoria) {
        params.set("categoria", state.categoria);
    }

    if (state.minPrice !== "") {
        params.set("minPrice", state.minPrice);
    }

    if (state.maxPrice !== "") {
        params.set("maxPrice", state.maxPrice);
    }

    return params;
}

/*
 * Carica i filtri iniziali.
 *
 * Serve per mostrare subito brand e categorie disponibili
 * anche prima che l'utente effettui una ricerca specifica.
 */
async function loadInitialFilterOptions() {
    if (initialFiltersLoaded) {
        return;
    }

    initialFiltersLoaded = true;
    setInitialFiltersLoadingState();

    try {
        const params = new URLSearchParams();
        params.set("q", ALL_PRODUCTS_QUERY);
        params.set("size", "1");

        const response = await fetch(API.facetedSearch(params));

        if (!response.ok) {
            throw new Error("Errore nel caricamento iniziale dei filtri");
        }

        const data = await response.json();
        const filters = data.filtri || {};

        facetOptionCache.brand.clear();
        facetOptionCache.categoria.clear();

        mergeFacetValues("brand", filters.brand || {});
        mergeFacetValues("categoria", filters.categorie || {});

        refreshSelectableFilterGroups();
    } catch (error) {
        console.error("Errore caricamento filtri iniziali", error);

        if (els.brandFacets) {
            els.brandFacets.className = "filter-options empty";
            els.brandFacets.textContent = t("brandsUnavailable");
        }

        if (els.categoryFacets) {
            els.categoryFacets.className = "filter-options empty";
            els.categoryFacets.textContent = t("categoriesUnavailable");
        }
    }
}

/*
 * Mostra lo stato di caricamento per brand e categorie.
 */
function setInitialFiltersLoadingState() {
    if (facetOptionCache.brand.size === 0 && els.brandFacets) {
        els.brandFacets.className = "filter-options empty";
        els.brandFacets.textContent = t("loadingBrands");
    }

    if (facetOptionCache.categoria.size === 0 && els.categoryFacets) {
        els.categoryFacets.className = "filter-options empty";
        els.categoryFacets.textContent = t("loadingCategories");
    }
}

/*
 * Carica eventuali filtri da un file JSON statico.
 *
 * Questa funzione è opzionale: se il file non è presente,
 * il sistema continua a funzionare usando le API del backend.
 */
async function loadStaticFilterOptions(signal) {
    try {
        const response = await fetch(STATIC_FILTERS_URL, {
            signal,
            cache: "no-store"
        });

        if (!response.ok) {
            return;
        }

        const data = await response.json();

        const brands = Array.isArray(data.brands) ? data.brands : [];

        const categories = Array.isArray(data.categorie)
            ? data.categorie
            : Array.isArray(data.categories)
                ? data.categories
                : [];

        brands.forEach((value) => mergeFacetValue("brand", value, null));
        categories.forEach((value) => mergeFacetValue("categoria", value, null));
    } catch (error) {
        if (error.name !== "AbortError") {
            console.info("File data/filters.json non disponibile. Uso le API esistenti.");
        }
    }
}

/*
 * Legge i filtri selezionati dall'interfaccia
 * e aggiorna lo stato globale.
 */
function readFiltersFromUI() {
    syncHiddenFilterInputs();

    state.brand = selectedFilters.brands[0]
        ? selectedFilters.brands[0].toLowerCase()
        : "";

    state.categoria = selectedFilters.categories[0]
        ? selectedFilters.categories[0].toLowerCase()
        : "";

    state.minPrice = els.minPriceFilter?.value.trim() || "";
    state.maxPrice = els.maxPriceFilter?.value.trim() || "";
    state.sort = els.sortSelect?.value || "relevance";

    updateActiveFilters();
}

/*
 * Resetta tutti i filtri, la query e l'ordinamento.
 *
 * Dopo questa funzione, l'interfaccia torna allo stato iniziale.
 */
function resetFilters() {
    selectedFilters.brands = [];
    selectedFilters.categories = [];

    state.query = "";
    state.brand = "";
    state.categoria = "";
    state.minPrice = "";
    state.maxPrice = "";
    state.sort = "relevance";
    state.page = 0;

    if (els.searchInput) {
        els.searchInput.value = "";
    }

    if (els.minPriceFilter) {
        els.minPriceFilter.value = "";
    }

    if (els.maxPriceFilter) {
        els.maxPriceFilter.value = "";
    }

    if (els.sortSelect) {
        els.sortSelect.value = "relevance";
    }

    syncHiddenFilterInputs();
    updateActiveFilters();
    refreshSelectableFilterGroups();
}

/*
 * Sincronizza gli input nascosti dei filtri.
 *
 * Utile se l'HTML contiene campi hidden per brand e categoria.
 */
function syncHiddenFilterInputs() {
    if (els.brandFilter) {
        els.brandFilter.value = selectedFilters.brands[0] || "";
    }

    if (els.categoryFilter) {
        els.categoryFilter.value = selectedFilters.categories[0] || "";
    }
}

/*
 * Seleziona o deseleziona un filtro.
 *
 * Attualmente viene mantenuta una sola scelta per tipo:
 * - un brand;
 * - una categoria.
 */
function toggleFilter(type, value) {
    const list = type === "brand" ? selectedFilters.brands : selectedFilters.categories;
    const normalizedValue = String(value).toLowerCase();

    const alreadySelected = list.some((item) => {
        return String(item).toLowerCase() === normalizedValue;
    });

    /*
     * Viene svuotata la lista per garantire la scelta singola.
     */
    list.length = 0;

    if (!alreadySelected) {
        list.push(value);
    }

    syncHiddenFilterInputs();
    readFiltersFromUI();
    refreshSelectableFilterGroups();

    search(getCurrentSearchQuery(), 0, { allowCorrection: false });
    loadDynamicFacets();
}

/*
 * Rimuove un filtro attivo.
 *
 * È usata dai chip nella sezione "Filtri applicati".
 */
function removeFilter(type, value) {
    const list = type === "brand" ? selectedFilters.brands : selectedFilters.categories;

    const index = list.findIndex((item) => {
        return String(item).toLowerCase() === String(value).toLowerCase();
    });

    if (index >= 0) {
        list.splice(index, 1);
    }

    syncHiddenFilterInputs();
    readFiltersFromUI();
    refreshSelectableFilterGroups();

    search(getCurrentSearchQuery(), 0, { allowCorrection: false });
    loadDynamicFacets();
}

/*
 * Restituisce la query attualmente scritta nella barra di ricerca.
 */
function getCurrentSearchQuery() {
    return els.searchInput?.value.trim() || "";
}

/*
 * Aggiorna la sezione dei filtri applicati.
 *
 * Ogni filtro attivo viene rappresentato come chip cliccabile.
 * Cliccando sul chip, il filtro viene rimosso.
 */
function updateActiveFilters() {
    if (!els.activeFiltersBox) {
        return;
    }

    const active = [];

    selectedFilters.brands.forEach((value) => {
        active.push({
            type: "brand",
            label: t("brand"),
            value
        });
    });

    selectedFilters.categories.forEach((value) => {
        active.push({
            type: "categoria",
            label: t("category"),
            value
        });
    });

    const minPrice = els.minPriceFilter?.value.trim() || "";
    const maxPrice = els.maxPriceFilter?.value.trim() || "";

    if (minPrice || maxPrice) {
        const label = minPrice && maxPrice
            ? `${formatCurrency(Number(minPrice))} - ${formatCurrency(Number(maxPrice))}`
            : minPrice
                ? `${t("fromPrice")} ${formatCurrency(Number(minPrice))}`
                : `${t("upToPrice")} ${formatCurrency(Number(maxPrice))}`;

        active.push({
            type: "prezzo",
            label: t("price"),
            value: label
        });
    }

    const sortValue = els.sortSelect?.value || "relevance";

    if (sortValue && sortValue !== "relevance") {
        const sortLabel = sortValue === "price_asc"
            ? t("sortPriceAsc")
            : t("sortPriceDesc");

        active.push({
            type: "sort",
            label: t("sortLabel"),
            value: sortLabel
        });
    }

    if (!active.length) {
        els.activeFiltersBox.className = "active-filters-box empty";
        els.activeFiltersBox.textContent = t("noFilters");
        return;
    }

    els.activeFiltersBox.className = "active-filters-box";
    els.activeFiltersBox.innerHTML = "";

    active.forEach((filter) => {
        const chip = document.createElement("button");
        chip.type = "button";
        chip.className = "active-filter-chip";

        chip.innerHTML = `
            <span>${escapeHtml(filter.label)}: <strong>${escapeHtml(filter.value)}</strong></span>
            <span aria-hidden="true">×</span>
        `;

        chip.addEventListener("click", () => {
            if (filter.type === "brand") {
                removeFilter("brand", filter.value);
            }

            if (filter.type === "categoria") {
                removeFilter("categoria", filter.value);
            }

            if (filter.type === "prezzo") {
                if (els.minPriceFilter) {
                    els.minPriceFilter.value = "";
                }

                if (els.maxPriceFilter) {
                    els.maxPriceFilter.value = "";
                }

                updateActiveFilters();
                search(getCurrentSearchQuery(), 0, { allowCorrection: false });
            }

            if (filter.type === "sort") {
                if (els.sortSelect) {
                    els.sortSelect.value = "relevance";
                }

                updateActiveFilters();
                search(getCurrentSearchQuery(), 0, { allowCorrection: false });
            }
        });

        els.activeFiltersBox.appendChild(chip);
    });
}

/*
 * Ridisegna i gruppi di filtri selezionabili.
 *
 * Usa i valori presenti nella cache delle facet.
 */
function refreshSelectableFilterGroups() {
    renderFacetGroup(
        els.brandFacets,
        Object.fromEntries(facetOptionCache.brand),
        "brand"
    );

    renderFacetGroup(
        els.categoryFacets,
        Object.fromEntries(facetOptionCache.categoria),
        "categoria"
    );
}

/*
 * Cerca la migliore correzione per una query.
 *
 * Non viene applicata a:
 * - query troppo corte;
 * - query numeriche, come EAN o codici.
 */
async function findBestCorrection(query, signal) {
    const normalizedQuery = query.trim();

    if (normalizedQuery.length < 3 || /^\d+$/.test(normalizedQuery)) {
        return null;
    }

    try {
        const response = await fetch(API.querySuggest(normalizedQuery), { signal });

        if (!response.ok) {
            return null;
        }

        const data = await response.json();
        const suggestions = extractCorrectionSuggestions(normalizedQuery, data);

        return suggestions.length ? suggestions[0] : null;
    } catch (error) {
        if (error.name !== "AbortError") {
            console.warn("Correzione query non disponibile", error);
        }

        return null;
    }
}

/*
 * Gestisce la modifica del testo nella barra di ricerca.
 *
 * Se il campo viene svuotato, viene mostrato nuovamente
 * tutto il catalogo.
 */
function handleSearchInputChange() {
    const query = els.searchInput?.value.trim() || "";

    /*
     * Se l'utente cancella completamente il testo della ricerca,
     * si torna allo stato iniziale del catalogo.
     */
    if (query === "") {
        state.query = "";
        state.page = 0;

        hideAutocomplete();
        hideQuerySuggestions();

        search("", 0, { allowCorrection: false });
        return;
    }

    /*
     * Se l'utente sta scrivendo,
     * viene attivato il normale autocomplete.
     */
    handleAutocomplete();
}

/*
 * Gestisce l'autocomplete intelligente.
 *
 * Mostra:
 * - suggerimenti di ricerca;
 * - prodotti rapidi;
 * - prodotti simili se la query non produce risultati diretti.
 */
async function handleAutocomplete() {
    const query = els.searchInput?.value.trim() || "";

    if (query.length < 3) {
        hideAutocomplete();
        return;
    }

    if (requestControllers.autocomplete) {
        requestControllers.autocomplete.abort();
    }

    const controller = new AbortController();
    requestControllers.autocomplete = controller;

    try {
        const [autocompleteResult, correctionResult] = await Promise.allSettled([
            fetch(API.autocomplete(query), { signal: controller.signal })
                .then((response) => response.ok ? response.json() : []),

            fetch(API.querySuggest(query), { signal: controller.signal })
                .then((response) => response.ok ? response.json() : { suggestions: [] })
        ]);

        if (controller.signal.aborted || els.searchInput?.value.trim() !== query) {
            return;
        }

        let productSuggestions =
            autocompleteResult.status === "fulfilled" &&
            Array.isArray(autocompleteResult.value)
                ? autocompleteResult.value.slice(0, 4)
                : [];

        const correctionSuggestions =
            correctionResult.status === "fulfilled"
                ? extractCorrectionSuggestions(query, correctionResult.value)
                : [];

        let productsTitle = t("products");

        /*
         * Se non ci sono prodotti diretti,
         * prova a caricare prodotti usando il primo suggerimento corretto.
         */
        if (!productSuggestions.length && correctionSuggestions.length) {
            const correctedQuery = correctionSuggestions[0];
            const similarProducts = await loadAutocompleteProducts(correctedQuery, controller.signal);

            if (controller.signal.aborted || els.searchInput?.value.trim() !== query) {
                return;
            }

            productSuggestions = similarProducts;
            productsTitle = `${t("similarProductsFor")} "${correctedQuery}"`;
        }

        renderSmartAutocomplete(query, productSuggestions, correctionSuggestions, productsTitle);
    } catch (error) {
        if (error.name !== "AbortError") {
            hideAutocomplete();
        }
    } finally {
        if (requestControllers.autocomplete === controller) {
            requestControllers.autocomplete = null;
        }
    }
}

/*
 * Estrae e normalizza i suggerimenti di correzione.
 *
 * Rimuove:
 * - valori vuoti;
 * - duplicati;
 * - suggerimenti uguali alla query originale.
 */
function extractCorrectionSuggestions(query, data) {
    const normalizedQuery = query.trim().toLowerCase();
    const suggestions = Array.isArray(data?.suggestions) ? data.suggestions : [];
    const unique = [];

    suggestions.forEach((item) => {
        const value = String(item || "").trim();
        const normalizedValue = value.toLowerCase();

        if (
            value &&
            normalizedValue !== normalizedQuery &&
            !unique.some((existing) => existing.toLowerCase() === normalizedValue)
        ) {
            unique.push(value);
        }
    });

    return unique.slice(0, 3);
}

/*
 * Carica prodotti rapidi per l'autocomplete.
 *
 * Viene usata anche quando si cercano prodotti simili
 * a partire da una query suggerita.
 */
async function loadAutocompleteProducts(query, signal) {
    const params = new URLSearchParams();

    params.set("q", query);
    params.set("page", "0");
    params.set("size", "4");
    params.set("lang", getCurrentLanguage());

    const response = await fetch(API.searchProducts(params), { signal });

    if (!response.ok) {
        return [];
    }

    const data = await response.json();

    return Array.isArray(data.prodotti)
        ? data.prodotti.slice(0, 4)
        : [];
}

/*
 * Renderizza il pannello dell'autocomplete.
 *
 * Il pannello è diviso in due colonne:
 * - ricerche suggerite;
 * - prodotti suggeriti.
 */
function renderSmartAutocomplete(currentQuery, productSuggestions, correctionSuggestions, productsTitle = t("products")) {
    if (!productSuggestions.length && !correctionSuggestions.length) {
        hideAutocomplete();
        return;
    }

    const searches = [currentQuery, ...correctionSuggestions]
        .map((value) => String(value || "").trim())
        .filter(Boolean)
        .filter((value, index, list) => {
            return list.findIndex((item) => item.toLowerCase() === value.toLowerCase()) === index;
        });

    els.autocompleteBox.innerHTML = `
        <div class="autocomplete-layout">
            <div class="autocomplete-column autocomplete-search-column">
                <div class="autocomplete-section-title">${escapeHtml(t("searches"))}</div>
                <div class="autocomplete-search-list"></div>
            </div>

            <div class="autocomplete-column autocomplete-product-column">
                <div class="autocomplete-section-title">${escapeHtml(productsTitle)}</div>
                <div class="autocomplete-product-list"></div>
            </div>
        </div>
    `;

    const searchList = els.autocompleteBox.querySelector(".autocomplete-search-list");
    const productList = els.autocompleteBox.querySelector(".autocomplete-product-list");

    searches.forEach((suggestion, index) => {
        const div = document.createElement("button");
        div.type = "button";

        div.className = index === 0
            ? "autocomplete-search-item is-current"
            : "autocomplete-search-item";

        div.innerHTML = `<span>${escapeHtml(suggestion)}</span>`;

        div.addEventListener("click", () => {
            els.searchInput.value = suggestion;
            search(suggestion, 0);
        });

        searchList.appendChild(div);
    });

    if (!productSuggestions.length) {
        productList.innerHTML = `
            <div class="autocomplete-empty-products">
                ${escapeHtml(t("noQuickProducts"))}
            </div>
        `;
    }

    productSuggestions.forEach((item) => {
        const title = getProductTitle(item);
        const meta = getProductMeta(item);
        const price = item.prezzo != null ? formatCurrency(item.prezzo) : null;

        const div = document.createElement("button");
        div.type = "button";
        div.className = "autocomplete-product-item";

        div.innerHTML = `
            <span class="autocomplete-product-title">${escapeHtml(title)}</span>
            ${meta ? `<span class="autocomplete-product-meta">${escapeHtml(meta)}</span>` : ""}
            ${price ? `<span class="autocomplete-product-price">${escapeHtml(price)}</span>` : ""}
        `;

        div.addEventListener("click", () => {
            hideAutocomplete();
            loadProductDetail(item);
        });

        productList.appendChild(div);
    });

    document.body.classList.add("autocomplete-open");
    els.autocompleteBox.classList.remove("hidden");
}

/*
 * Nasconde il pannello autocomplete
 * e annulla eventuali richieste ancora in corso.
 */
function hideAutocomplete() {
    if (requestControllers.autocomplete) {
        requestControllers.autocomplete.abort();
        requestControllers.autocomplete = null;
    }

    document.body.classList.remove("autocomplete-open");

    if (els.autocompleteBox) {
        els.autocompleteBox.classList.add("hidden");
        els.autocompleteBox.innerHTML = "";
    }
}

/*
 * Carica suggerimenti alternativi quando una ricerca non produce risultati.
 */
async function loadQuerySuggestions(query) {
    try {
        const response = await fetch(API.querySuggest(query));

        if (!response.ok) {
            return;
        }

        const data = await response.json();
        const suggestions = Array.isArray(data.suggestions) ? data.suggestions : [];

        if (!suggestions.length) {
            return;
        }

        els.querySuggestionBox.innerHTML = `
            ${escapeHtml(t("noDirectResults"))}
            ${suggestions.map((suggestion) => `
                <span class="suggestion-chip" data-value="${escapeHtml(suggestion)}">
                    ${escapeHtml(suggestion)}
                </span>
            `).join("")}
        `;

        els.querySuggestionBox.classList.remove("hidden");

        els.querySuggestionBox.querySelectorAll(".suggestion-chip").forEach((chip) => {
            chip.addEventListener("click", () => {
                const value = chip.dataset.value;
                els.searchInput.value = value;
                search(value, 0);
            });
        });
    } catch (error) {
        hideQuerySuggestions();
    }
}

/*
 * Nasconde i suggerimenti mostrati sotto la ricerca.
 */
function hideQuerySuggestions() {
    if (!els.querySuggestionBox) {
        return;
    }

    els.querySuggestionBox.classList.add("hidden");
    els.querySuggestionBox.innerHTML = "";
}

/*
 * Aggiorna la cache delle facet usando i prodotti ricevuti.
 */
function mergeFacetOptionsFromProducts(products) {
    products.forEach((product) => {
        if (product.brand) {
            mergeFacetValue("brand", product.brand, null);
        }

        if (product.categoria) {
            mergeFacetValue("categoria", product.categoria, null);
        }
    });
}

/*
 * Sostituisce completamente i valori di una facet.
 *
 * Viene usata quando arrivano le facet dinamiche dal backend.
 */
function replaceFacetValues(type, values) {
    const cache = facetOptionCache[type];
    cache.clear();

    Object.entries(values || {}).forEach(([key, count]) => {
        mergeFacetValue(type, key, count);
    });
}

/*
 * Aggiunge un singolo valore alla cache delle facet.
 *
 * Il valore viene normalizzato in maiuscolo per avere
 * una visualizzazione uniforme.
 */
function mergeFacetValue(type, key, count) {
    const value = String(key || "").trim();

    if (!value) {
        return;
    }

    const cache = facetOptionCache[type];
    const displayValue = value.toUpperCase();

    cache.set(displayValue, {
        count: count ?? null
    });
}

/*
 * Aggiunge più valori alla cache di una facet.
 */
function mergeFacetValues(type, values) {
    Object.entries(values || {}).forEach(([key, count]) => {
        mergeFacetValue(type, key, count);
    });
}

/*
 * Pianifica il caricamento delle facet dinamiche.
 *
 * Il piccolo ritardo evita chiamate eccessive quando
 * la ricerca viene aggiornata rapidamente.
 */
function scheduleDynamicFacets() {
    clearTimeout(facetsTimer);

    facetsTimer = setTimeout(() => {
        loadDynamicFacets();
    }, 350);
}

/*
 * Carica le facet dinamiche dal backend.
 *
 * Le facet dinamiche permettono di mostrare solo brand e categorie
 * coerenti con la ricerca e con i filtri attualmente selezionati.
 */
async function loadDynamicFacets() {
    if (requestControllers.facets) {
        requestControllers.facets.abort();
    }

    const controller = new AbortController();
    requestControllers.facets = controller;

    try {
        const params = new URLSearchParams();

        params.set("q", state.query || ALL_PRODUCTS_QUERY);
        params.set("size", "1");

        if (state.brand) {
            params.set("brand", state.brand);
        }

        if (state.categoria) {
            params.set("categoria", state.categoria);
        }

        if (state.minPrice !== "") {
            params.set("minPrice", state.minPrice);
        }

        if (state.maxPrice !== "") {
            params.set("maxPrice", state.maxPrice);
        }

        const response = await fetch(API.facetedSearch(params), {
            signal: controller.signal
        });

        if (!response.ok || controller.signal.aborted) {
            return;
        }

        const data = await response.json();
        const filters = data.filtri || {};

        /*
         * Le opzioni precedenti vengono sostituite con quelle valide
         * per la selezione corrente.
         */
        replaceFacetValues("brand", filters.brand || {});
        replaceFacetValues("categoria", filters.categorie || {});

        /*
         * I valori già selezionati restano visibili
         * anche se non compaiono tra le nuove facet.
         */
        keepSelectedFacetValuesVisible();

        refreshSelectableFilterGroups();
    } catch (error) {
        if (error.name !== "AbortError") {
            console.warn("Filtri dinamici non disponibili", error);
        }
    } finally {
        if (requestControllers.facets === controller) {
            requestControllers.facets = null;
        }
    }
}

/*
 * Mantiene visibili i filtri già selezionati.
 *
 * Questo evita che un filtro attivo sparisca dall'interfaccia
 * dopo l'aggiornamento dinamico delle facet.
 */
function keepSelectedFacetValuesVisible() {
    selectedFilters.brands.forEach((brand) => {
        if (brand) {
            mergeFacetValue("brand", brand, null);
        }
    });

    selectedFilters.categories.forEach((categoria) => {
        if (categoria) {
            mergeFacetValue("categoria", categoria, null);
        }
    });
}

/*
 * Renderizza un gruppo di filtri.
 *
 * Ogni valore viene mostrato come chip cliccabile.
 */
function renderFacetGroup(container, values, type) {
    if (!container) {
        return;
    }

    const entries = Object.entries(values || {})
        .filter(([key]) => String(key || "").trim())
        .sort(([a], [b]) => a.localeCompare(b, "it", { sensitivity: "base" }));

    if (!entries.length) {
        container.className = "filter-options empty";
        container.textContent = type === "brand"
            ? t("noBrands")
            : t("noCategories");
        return;
    }

    container.className = "filter-options";
    container.innerHTML = "";

    const selected = type === "brand"
        ? selectedFilters.brands
        : selectedFilters.categories;

    entries.forEach(([key, info]) => {
        const isSelected = selected.some((value) => {
            return String(value).toLowerCase() === String(key).toLowerCase();
        });

        const count = typeof info === "object" && info !== null
            ? info.count
            : info;

        const chip = document.createElement("button");
        chip.type = "button";

        chip.className = isSelected
            ? "facet-chip is-selected"
            : "facet-chip";

        chip.innerHTML = `
            <span>${escapeHtml(key)}</span>
            ${count != null ? `<small>${escapeHtml(count)}</small>` : ""}
        `;

        chip.addEventListener("click", () => {
            toggleFilter(type, key);
        });

        container.appendChild(chip);
    });
}

/*
 * Renderizza la lista dei prodotti.
 *
 * Per ogni prodotto viene generata una card con:
 * - immagine o fallback;
 * - nome;
 * - brand;
 * - categoria;
 * - EAN;
 * - prezzo;
 * - disponibilità;
 * - pulsante dettaglio.
 */
function renderResults(products, meta = {}) {
    els.resultsGrid.innerHTML = "";

    const isCatalogSearch = !state.query;
    const displayQuery = meta.correctedQuery || state.query || t("allProducts");

    if (meta.originalQuery) {
        els.activeQueryBadge.textContent = `${t("similarResults")}: ${displayQuery}`;
    } else if (isCatalogSearch) {
        els.activeQueryBadge.textContent = t("allProducts");
    } else {
        els.activeQueryBadge.textContent = `${t("queryLabel")}: ${state.query}`;
    }

    els.activeQueryBadge.classList.remove("hidden");

    if (!products.length) {
        els.resultsInfo.textContent = t("noProducts");

        els.resultsGrid.innerHTML = `
            <div class="empty-state">
                ${escapeHtml(t("noResults"))}
            </div>
        `;

        return;
    }

    const start = state.page * state.size + 1;
    const end = Math.min((state.page + 1) * state.size, state.total);

    if (meta.originalQuery) {
        els.resultsInfo.textContent =
            `${start}-${end} ${t("of")} ${state.total} ${t("foundFor")} "${displayQuery}", ${t("closestTerm")} "${meta.originalQuery}".`;
    } else if (isCatalogSearch) {
        els.resultsInfo.textContent =
            `${start}-${end} ${t("of")} ${state.total} ${t("catalogProducts")}.`;
    } else {
        els.resultsInfo.textContent =
            `${start}-${end} ${t("of")} ${state.total} ${t("productsFound")}.`;
    }

    products.forEach((product) => {
        const card = document.createElement("article");
        card.className = "product-card";

        const name = getProductTitle(product);
        const initials = getInitials(name);
        const price = product.prezzo != null ? formatCurrency(product.prezzo) : t("priceUnavailable");
        const brand = product.brand || t("brandUnavailable");
        const categoria = product.categoria || t("categoryUnavailable");
        const ean = product.ean || t("eanUnavailable");
        const available = product.disponibile === true;
        const imageUrl = getProductImageUrl(product);

        card.innerHTML = `
            ${renderProductImage(imageUrl, name, initials)}

            <h3>${escapeHtml(name)}</h3>

            <div class="product-meta">
                <div><strong>${escapeHtml(t("brand"))}:</strong> ${escapeHtml(brand)}</div>
                <div><strong>${escapeHtml(t("category"))}:</strong> ${escapeHtml(categoria)}</div>
                <div><strong>${escapeHtml(t("ean"))}:</strong> ${escapeHtml(ean)}</div>
            </div>

            <div class="product-footer">
                <span class="price">${escapeHtml(price)}</span>
                <span class="availability ${available ? "ok" : "no"}">
                    ${available ? escapeHtml(t("available")) : escapeHtml(t("notAvailableShort"))}
                </span>
            </div>

            <button class="detail-button">
                ${escapeHtml(t("productDetail"))}
            </button>
        `;

        card.querySelector(".detail-button").addEventListener("click", () => {
            loadProductDetail(product);
        });

        els.resultsGrid.appendChild(card);
    });
}

/*
 * Renderizza l'immagine del prodotto.
 *
 * Se l'immagine non è disponibile, viene mostrato un fallback
 * con le iniziali del prodotto.
 */
function renderProductImage(imageUrl, name, initials) {
    if (!imageUrl) {
        return `
            <div class="product-image-wrapper">
                <div class="product-image-fallback">${escapeHtml(initials)}</div>
            </div>
        `;
    }

    return `
        <div class="product-image-wrapper">
            <img
                src="${escapeHtml(imageUrl)}"
                alt="${escapeHtml(name)}"
                loading="lazy"
                decoding="async"
                onerror="this.style.display='none'; this.parentElement.innerHTML='<div class=&quot;product-image-fallback&quot;>${escapeHtml(initials)}</div>';"
            >
        </div>
    `;
}

/*
 * Carica il dettaglio completo di un prodotto.
 *
 * La modal viene aperta subito con i dati già disponibili.
 * Successivamente il frontend prova a recuperare i dati completi
 * tramite ID o tramite EAN.
 */
async function loadProductDetail(product) {
    openProductModal(product);

    if (requestControllers.detail) {
        requestControllers.detail.abort();
    }

    const controller = new AbortController();
    requestControllers.detail = controller;

    const urls = [];

    if (product.id) {
        urls.push(API.productById(product.id));
    }

    if (product.ean) {
        urls.push(API.productByEan(product.ean));
    }

    for (const url of urls) {
        try {
            const response = await fetch(url, {
                signal: controller.signal
            });

            if (response.ok && !controller.signal.aborted) {
                const detail = await response.json();
                renderProductModal(detail);

                if (requestControllers.detail === controller) {
                    requestControllers.detail = null;
                }

                return;
            }
        } catch (error) {
            if (error.name !== "AbortError") {
                console.warn("Tentativo dettaglio fallito", error);
            }
        }
    }

    if (requestControllers.detail === controller) {
        requestControllers.detail = null;
    }
}

/*
 * Apre la modal del prodotto.
 */
function openProductModal(product) {
    renderProductModal(product);

    if (els.productModal) {
        els.productModal.classList.remove("hidden");
    }

    document.body.style.overflow = "hidden";
}

/*
 * Chiude la modal del prodotto.
 *
 * Vengono annullate eventuali richieste di dettaglio ancora in corso.
 */
function closeProductModal() {
    if (requestControllers.detail) {
        requestControllers.detail.abort();
        requestControllers.detail = null;
    }

    if (els.productModal) {
        els.productModal.classList.add("hidden");
    }

    if (els.modalBody) {
        els.modalBody.innerHTML = "";
    }

    document.body.style.overflow = "";
}

/*
 * Renderizza il contenuto della modal prodotto.
 *
 * Mostra:
 * - immagine;
 * - nome;
 * - descrizione;
 * - ID;
 * - EAN;
 * - codice modello;
 * - brand;
 * - categoria;
 * - prezzo;
 * - disponibilità.
 */
function renderProductModal(product) {
    const name = getProductTitle(product);
    const initials = getInitials(name);
    const imageUrl = getProductImageUrl(product);
    const price = product.prezzo != null ? formatCurrency(product.prezzo) : t("notAvailable");
    const disponibile = product.disponibile === true ? t("available") : t("notAvailable");
    const descrizione = getProductDescription(product);

    const codiceModello =
        product.codiceModello ||
        product.codice_modello ||
        product.codice_modello_prodotto ||
        null;

    els.modalBody.innerHTML = `
        <div class="modal-product-layout">
            <div class="modal-product-image">
                ${
        imageUrl
            ? `<img src="${escapeHtml(imageUrl)}" alt="${escapeHtml(name)}" loading="lazy" decoding="async" onerror="this.style.display='none'; this.parentElement.innerHTML='<div class=&quot;modal-product-fallback&quot;>${escapeHtml(initials)}</div>';">`
            : `<div class="modal-product-fallback">${escapeHtml(initials)}</div>`
    }
            </div>

            <div class="modal-product-info">
                <h2>${escapeHtml(name)}</h2>

                <div class="modal-description">
                    ${escapeHtml(descrizione)}
                </div>

                <div class="modal-info-grid">
                    ${modalInfoItem(t("id"), product.id)}
                    ${modalInfoItem(t("ean"), product.ean)}
                    ${modalInfoItem(t("modelCode"), codiceModello)}
                    ${modalInfoItem(t("brand"), product.brand)}
                    ${modalInfoItem(t("category"), product.categoria)}
                    ${modalInfoItem(t("price"), price)}
                    ${modalInfoItem(t("availability"), disponibile)}
                </div>
            </div>
        </div>
    `;
}

/*
 * Crea una riga informativa nella modal prodotto.
 */
function modalInfoItem(label, value) {
    return `
        <div class="modal-info-item">
            <span class="modal-info-label">${escapeHtml(label)}</span>
            <span class="modal-info-value">${escapeHtml(value ?? t("notAvailable"))}</span>
        </div>
    `;
}

/*
 * Restituisce il titolo del prodotto.
 *
 * Sono gestiti più nomi di campo perché i dati possono arrivare
 * da endpoint o documenti OpenSearch con strutture diverse.
 */
function getProductTitle(product) {
    return product.nome
        || product.name
        || product.text
        || product.titolo_interno
        || product.titolo_seo
        || product.matched_text
        || t("unnamedProduct");
}

/*
 * Costruisce una breve descrizione testuale del prodotto
 * usata nell'autocomplete.
 */
function getProductMeta(product) {
    return [
        product.brand,
        product.categoria,
        product.ean ? `${t("ean")} ${product.ean}` : null
    ].filter(Boolean).join(" · ");
}

/*
 * Restituisce l'URL dell'immagine prodotto.
 *
 * Sono supportati più nomi di campo per compatibilità
 * con DTO e documenti OpenSearch diversi.
 */
function getProductImageUrl(product) {
    return product.immagineUrl
        || product.immagine_url
        || product.imageUrl
        || product.image_url
        || product.urlImmagine
        || product.url_immagine
        || null;
}

/*
 * Restituisce la descrizione del prodotto.
 *
 * Se nessun campo descrittivo è presente,
 * viene mostrato un messaggio localizzato.
 */
function getProductDescription(product) {
    return product.descrizione
        || product.descrizione_completa
        || product.descrizione_seo
        || product.description
        || t("descriptionUnavailable");
}

/*
 * Aggiorna i controlli di paginazione.
 */
function renderPagination() {
    if (!els.pageInfo || !els.prevPageButton || !els.nextPageButton) {
        return;
    }

    const totalPages = Math.max(1, Math.ceil(state.total / state.size));
    const currentPage = state.page + 1;

    els.pageInfo.textContent = `${t("page")} ${currentPage} ${t("of")} ${totalPages}`;
    els.prevPageButton.disabled = state.page <= 0;
    els.nextPageButton.disabled = currentPage >= totalPages;
}

/*
 * Mostra lo stato di caricamento dei prodotti.
 */
function renderLoadingState() {
    if (els.resultsInfo) {
        els.resultsInfo.textContent = t("loadingProducts");
    }

    if (els.resultsGrid) {
        els.resultsGrid.innerHTML = `
            <div class="loading-state">
                ${escapeHtml(t("loadingMessage"))}
            </div>
        `;
    }
}

/*
 * Mostra lo stato di errore in caso di problemi
 * durante la chiamata al backend.
 */
function renderErrorState(message) {
    if (els.resultsInfo) {
        els.resultsInfo.textContent = t("errorSearch");
    }

    if (els.resultsGrid) {
        els.resultsGrid.innerHTML = `
            <div class="error-state">
                ${escapeHtml(message || t("errorSearchMessage"))}
            </div>
        `;
    }

    state.total = 0;
    renderPagination();
}

/*
 * Formatta un valore numerico come prezzo in euro.
 *
 * La formattazione cambia in base alla lingua selezionata.
 */
function formatCurrency(value) {
    if (value == null || Number.isNaN(Number(value))) {
        return "n.d.";
    }

    return new Intl.NumberFormat(getCurrentLanguage() === "en" ? "en-US" : "it-IT", {
        style: "currency",
        currency: "EUR"
    }).format(Number(value));
}

/*
 * Genera le iniziali da usare nei fallback delle immagini.
 */
function getInitials(text) {
    return String(text)
        .split(" ")
        .filter(Boolean)
        .slice(0, 2)
        .map((word) => word[0])
        .join("")
        .toUpperCase();
}

/*
 * Effettua l'escape dei caratteri HTML.
 *
 * È importante per evitare che dati provenienti dal backend
 * vengano interpretati come markup HTML.
 */
function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

/*
 * Legge in sicurezza il testo di una risposta HTTP.
 *
 * Se la lettura fallisce, restituisce una stringa vuota.
 */
async function safeReadText(response) {
    try {
        return await response.text();
    } catch (error) {
        return "";
    }
}

/*
 * Funzione di debounce.
 *
 * Rimanda l'esecuzione di una callback finché l'utente
 * non smette di generare eventi per un certo intervallo.
 *
 * In questo caso è usata per evitare troppe chiamate autocomplete
 * mentre l'utente scrive nella barra di ricerca.
 */
function debounce(callback, delay) {
    let timer;

    return function (...args) {
        clearTimeout(timer);
        timer = setTimeout(() => callback.apply(this, args), delay);
    };
}