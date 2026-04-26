import json
import html
import re

INPUT_FILE = "catalogo_multilingua.json"
OUTPUT_FILE = "catalogo_multilingua.ndjson"
INDEX_NAME = "catalogo_prodotti"

def clean_text(value):
    if value is None:
        return ""
    if not isinstance(value, str):
        return value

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
        return float(str(value).strip())
    except:
        return 0.0

# Caricamento dati
with open(INPUT_FILE, "r", encoding="utf-8") as f:
    data = json.load(f)

with open(OUTPUT_FILE, "w", encoding="utf-8") as out:
    for doc in data:
        # 1. Pulizia dei campi base
        titolo = clean_text(doc.get("titolo_interno", ""))
        brand = clean_text(doc.get("brand", ""))
        
        suggest_inputs = [titolo]
        if brand and brand not in titolo:
            suggest_inputs.append(f"{brand} {titolo}")

        cleaned = {
            "id": clean_text(doc.get("id", "")),
            "codice_modello": clean_text(doc.get("codice_modello", "")),
            "ean": clean_text(doc.get("ean", "")),
            "titolo_interno": titolo,
            "titolo_inglese": clean_text(doc.get("titolo_inglese", "")),
            "titolo_seo": clean_text(doc.get("titolo_seo", "")),
            "descrizione_seo": clean_text(doc.get("descrizione_seo", "")),
            "tag": clean_text(doc.get("tag", "")),
            "disponibilita": to_int(doc.get("disponibilita", 0)),
            "brand": brand,
            "categoria": clean_text(doc.get("categoria", "")),
            "grado_ip": clean_text(doc.get("grado_ip", "")),
            "moduli_din": to_int(doc.get("moduli_din", 0)),
            "visualizzazioni": to_int(doc.get("visualizzazioni", 0)),
            "voti": to_int(doc.get("voti", 0)),
            "acquisti": to_int(doc.get("acquisti", 0)),
            "immagine_url": clean_text(doc.get("immagine_url", "")),
            "prezzo": to_float(doc.get("prezzo", 0.0)),
            "brand_img": clean_text(doc.get("brand_img", "")),
            "descrizione_completa": clean_text(doc.get("descrizione_completa", "")),
            "descrizione_inglese": clean_text(doc.get("descrizione_inglese", "")),
            # Campo per l'Autocomplete
            "suggest": {
                "input": suggest_inputs,
                "weight": 1 
            }
        }

        # Metadati per la Bulk API
        doc_id = cleaned["id"] if cleaned["id"] else None
        action = {"index": {"_index": INDEX_NAME}}
        if doc_id:
            action["index"]["_id"] = doc_id

        out.write(json.dumps(action, ensure_ascii=False) + "\n")
        out.write(json.dumps(cleaned, ensure_ascii=False) + "\n")

print(f"Creato file {OUTPUT_FILE}.")