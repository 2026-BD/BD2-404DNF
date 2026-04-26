import re

GUID_RE = re.compile(r'\{[A-Za-z0-9\-]+\}\s*$')

TEXT_COLUMNS = {
    "DSART",
    "DSASP",
    "NOTE",
    "CARATTERISTICHE",
    "SPECIFICHE",
    "SEO_TITLE",
    "SEO_DESCRIPTION",
    "SEO_KEYWORDS",
    "CustomDescription",
    "CustomSEOBody",
}

def normalize_field(value):
    """
    Normalizza un campo generico:
    - converte in stringa
    - rimuove newline e carriage return
    - compatta gli spazi multipli
    """
    if value is None:
        return ""

    value = str(value)
    value = value.replace('\r', ' ').replace('\n', ' ')
    value = re.sub(r' +', ' ', value).strip()
    return value

def clean_html(text):
    """
    Pulisce l'HTML da un campo testuale:
    - rimuove commenti HTML
    - rimuove tag HTML
    - rimuove newline residui
    - compatta spazi multipli
    """
    if text is None:
        return ""

    text = str(text)
    text = re.sub(r'<!--.*?-->', ' ', text, flags=re.DOTALL) 
    text = re.sub(r'<[^>]+>', ' ', text) 
    text = text.replace('\r', ' ').replace('\n', ' ') 
    text = re.sub(r' +', ' ', text).strip()
    return text

def repair_record(parts, header_cols, expected_cols):
    """
    Se un record ha più colonne del previsto, prova a ricomporlo
    assumendo che l'eccesso sia finito dentro CARATTERISTICHE.

    Strategia:
    - preserva tutte le colonne a sinistra di CARATTERISTICHE
    - preserva tutte le colonne finali a destra
    - unisce il blocco centrale in un unico campo CARATTERISTICHE
    """

    if len(parts) == expected_cols:
        return parts

    if len(parts) < expected_cols:
        return parts

    if "CARATTERISTICHE" not in header_cols:
        return parts

    idx_car = header_cols.index("CARATTERISTICHE")
    tail_needed = expected_cols - idx_car - 1

    if tail_needed < 0:
        return parts

    if len(parts) <= idx_car + tail_needed:
        return parts

    left = parts[:idx_car]
    right = parts[-tail_needed:] if tail_needed > 0 else []
    middle = parts[idx_car: len(parts) - tail_needed] if tail_needed > 0 else parts[idx_car:]

    merged = " ".join(p for p in middle if p is not None)
    return left + [merged] + right

def clean_fields(parts, header_cols):
    """
    Pulisce tutti i campi:
    - normalizza sempre ogni campo
    - rimuove HTML solo nei campi testuali
    """
    cleaned = []

    for col_name, value in zip(header_cols, parts):
        value = normalize_field(value)

        if col_name in TEXT_COLUMNS:
            value = clean_html(value)

        cleaned.append(value)

    return cleaned

def process_file(file_input, file_output):
    with open(file_input, "r", encoding="cp1252", errors="replace") as fin:
        header = fin.readline().rstrip("\r\n")
        header_cols = header.split("\t")
        expected_cols = len(header_cols)

        with open(file_output, "w", encoding="utf-8") as fout:
            clean_header = [normalize_field(col) for col in header_cols] # Scrive intestazione pulita
            fout.write("\t".join(clean_header) + "\n")

            buffer_lines = []

            for raw_line in fin:
                line = raw_line.rstrip("\r\n")

                # Salta righe vuote fuori da un record
                if not line.strip() and not buffer_lines:
                    continue

                buffer_lines.append(line)

                # Il record finisce solo quando trovo il GUID finale
                if GUID_RE.search(line):
                    raw_record = "\n".join(buffer_lines)
                    buffer_lines = []

                    parts = raw_record.split("\t")

                    # Se serve, prova a riparare il record
                    if len(parts) != expected_cols:
                        parts = repair_record(parts, header_cols, expected_cols)

                    # I campi vengono puliti e scritti
                    if len(parts) == expected_cols:
                        parts = clean_fields(parts, header_cols)
                        fout.write("\t".join(parts) + "\n")

            if buffer_lines:
                raw_record = "\n".join(buffer_lines)
                parts = raw_record.split("\t")

                if len(parts) != expected_cols:
                    parts = repair_record(parts, header_cols, expected_cols)

                if len(parts) == expected_cols:
                    parts = clean_fields(parts, header_cols)
                    fout.write("\t".join(parts) + "\n")

    print(f"Elaborazione completata. File creato: {file_output}")

# --- ESECUZIONE ---
file_input = "D1.txt"
file_output = "D1_corretto.txt"

process_file(file_input, file_output)