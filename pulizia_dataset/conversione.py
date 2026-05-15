import json
import html
import re

INPUT_FILE = "catalogo_multilingua.json"
OUTPUT_FILE = "catalogo_multilingua.ndjson"
INDEX_NAME = "catalogo_prodotti"

def clean_text(value):
    if value is None:
        return ""

    value = str(value)

    # Decodifica entità HTML
    value = html.unescape(value)

    # Compatta spazi multipli
    value = re.sub(r"\s+", " ", value).strip()
    return value

def to_int(value):
    try:
        return int(str(value).strip())
    except:
        return 0

def to_float(value):
    try:
        return float(str(value).strip().replace(",", "."))
    except:
        return 0.0

def split_keywords(value):
    """
    Divide campi come tag o categorie usando separatori comuni.

    Esempio:
    "GEW, 2, QUA6" -> ["GEW", "2", "QUA6"]
    """
    if not value:
        return []

    value = clean_text(value)
    parts = re.split(r"[,;/|]+", value)

    return [p.strip() for p in parts if p.strip()]


def extract_title_terms(title):
    """
    Estrae parole significative dal titolo.

    Serve per permettere suggerimenti anche da parole interne.
    Esempio:
    "LAVATRICE INDESIT 7KG" -> ["LAVATRICE", "INDESIT", "7KG"]
    """
    if not title:
        return []

    stopwords = {
        "per", "con", "del", "della", "dello", "degli", "delle",
        "alla", "allo", "alle", "agli", "nel", "nella", "nei",
        "nelle", "da", "di", "a", "e", "ed", "il", "lo", "la",
        "i", "gli", "le", "un", "uno", "una",

        "the", "of", "for", "and", "with", "to", "in"
    }

    words = re.split(r"[\s\-_/.,;:()\"'’]+", title)

    result = []

    for word in words:
        word = word.strip()

        if len(word) < 3:
            continue

        if word.lower() in stopwords:
            continue

        result.append(word)

    return result


def add_unique(values):
    """
    Rimuove valori vuoti e duplicati mantenendo l'ordine originale.
    """
    seen = set()
    result = []

    for value in values:
        value = clean_text(value)

        if not value:
            continue

        key = value.lower()

        if key not in seen:
            seen.add(key)
            result.append(value)

    return result


def calculate_weight(doc):
    """
    Calcola un peso semplice per il completion suggester.
    I prodotti più visualizzati, acquistati o votati possono comparire prima.
    """
    acquisti = to_int(doc.get("acquisti", 0))
    visualizzazioni = to_int(doc.get("visualizzazioni", 0))
    voti = to_int(doc.get("voti", 0))

    weight = 1

    if acquisti > 100:
        weight += 3
    elif acquisti > 20:
        weight += 2

    if visualizzazioni > 1000:
        weight += 2

    if voti > 20:
        weight += 1

    return weight

# Caricamento dati
with open(INPUT_FILE, "r", encoding="utf-8") as f:
    data = json.load(f)

with open(OUTPUT_FILE, "w", encoding="utf-8") as out:
    for doc in data:
        # 1. Pulizia dei campi principale
        id_prodotto = clean_text(doc.get("id", ""))
        codice_modello = clean_text(doc.get("codice_modello", ""))
        ean = clean_text(doc.get("ean", ""))

        titolo = clean_text(doc.get("titolo_interno", ""))
        titolo_inglese = clean_text(doc.get("titolo_inglese", ""))
        titolo_seo = clean_text(doc.get("titolo_seo", ""))

        descrizione_seo = clean_text(doc.get("descrizione_seo", ""))
        descrizione_completa = clean_text(doc.get("descrizione_completa", ""))
        descrizione_inglese = clean_text(doc.get("descrizione_inglese", ""))

        tag = clean_text(doc.get("tag", ""))
        brand = clean_text(doc.get("brand", ""))
        categoria = clean_text(doc.get("categoria", ""))
        grado_ip = clean_text(doc.get("grado_ip", ""))

        immagine_url = clean_text(doc.get("immagine_url", ""))
        brand_img = clean_text(doc.get("brand_img", ""))

        # Costruzione campo suggest per autocomplete
        suggest_candidates = []

        # Titoli principali
        suggest_candidates.append(titolo)
        suggest_candidates.append(titolo_seo)
        suggest_candidates.append(titolo_inglese)

        # Brand, categoria e codici
        suggest_candidates.append(brand)
        suggest_candidates.append(categoria)
        suggest_candidates.append(codice_modello)
        suggest_candidates.append(ean)

        # Combinazioni utili per autocomplete
        if brand and titolo:
            suggest_candidates.append(f"{brand} {titolo}")

        if categoria and titolo:
            suggest_candidates.append(f"{categoria} {titolo}")

        # Tag separati
        suggest_candidates.extend(split_keywords(tag))

        # Parole interne significative dei titoli
        suggest_candidates.extend(extract_title_terms(titolo))
        suggest_candidates.extend(extract_title_terms(titolo_seo))
        suggest_candidates.extend(extract_title_terms(titolo_inglese))

        # Rimozione duplicati
        suggest_inputs = add_unique(suggest_candidates)

        # Campo dedicato alla query suggestion avanzata
        # Non usa descrizioni lunghe, per evitare suggerimenti rumorosi.
        query_suggest_text = " ".join(
            add_unique([
                titolo,
                titolo_seo,
                titolo_inglese,
                brand,
                categoria,
                tag,
                *split_keywords(tag),
                *extract_title_terms(titolo),
                *extract_title_terms(titolo_seo),
                *extract_title_terms(titolo_inglese)
            ])
        )

        cleaned = {
            "id": id_prodotto,
            "codice_modello": codice_modello,
            "ean": ean,
            "titolo_interno": titolo,
            "titolo_inglese": titolo_inglese,
            "titolo_seo": titolo_seo,
            "descrizione_seo": descrizione_seo,
            "tag": tag,
            "disponibilita": to_int(doc.get("disponibilita", 0)),
            "brand": brand,
            "categoria": categoria,
            "grado_ip": grado_ip,
            "moduli_din": to_int(doc.get("moduli_din", 0)),
            "visualizzazioni": to_int(doc.get("visualizzazioni", 0)),
            "voti": to_int(doc.get("voti", 0)),
            "acquisti": to_int(doc.get("acquisti", 0)),
            "immagine_url": immagine_url,
            "prezzo": to_float(doc.get("prezzo", 0.0)),
            "brand_img": brand_img,
            "descrizione_completa": descrizione_completa,
            "descrizione_inglese": descrizione_inglese,

            # Campo per query suggestion avanzata
            "query_suggest_text": query_suggest_text,

            # Campo per l'Autocomplete
            "suggest": {
                "input": suggest_inputs,
                "weight": calculate_weight(doc)
            }
        }

        # Metadati per la Bulk API
        action = {
            "index": {
                "_index": INDEX_NAME
            }
        }

        if id_prodotto:
            action["index"]["_id"] = id_prodotto

        out.write(json.dumps(action, ensure_ascii=False) + "\n")
        out.write(json.dumps(cleaned, ensure_ascii=False) + "\n")

print(f"Creato file {OUTPUT_FILE}.")