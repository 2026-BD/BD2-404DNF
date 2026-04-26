import json
import re

file_json_italiano = 'pulizia_catalogo.json'
file_txt_inglese = 'D2.txt'
file_output = 'catalogo_multilingua.json'

def rimuovi_html(testo):
    # Se la cella è vuota, restituisce una stringa vuota per evitare errori
    if not testo: return ""
    # Rimuove tutti i tag HTML
    pulito = re.sub(r'<.*?>', ' ', str(testo))
    pulito = pulito.replace('\\/', '/')
    # Rimuove gli spazi doppi o multipli
    return " ".join(pulito.split())

print(" Fase 1: Estrazione Titoli e Descrizioni dal file Inglese...")

dizionario_ing = {}

try:
    with open(file_txt_inglese, 'r', encoding='latin1') as f:
        intestazione = [col.strip() for col in f.readline().strip('\n').split('\t')]
        
        # Verifichiamo la presenza delle colonne necessarie
        colonne_necessarie = ['CDART', 'DSENG', 'CAENG']
        for col in colonne_necessarie:
            if col not in intestazione:
                print(f" Errore: Colonna '{col}' non trovata nel file inglese.")
                exit()
            
        idx_id = intestazione.index('CDART')
        idx_titolo = intestazione.index('DSENG')
        idx_desc = intestazione.index('CAENG')
        
        # LETTURA RIGA PER RIGA
        for linea in f:
            elementi = linea.strip('\n').split('\t')
            if len(elementi) > max(idx_id, idx_titolo, idx_desc):
                prod_id = elementi[idx_id].strip()
                titol_eng_raw = elementi[idx_titolo].strip()
                desc_eng_raw = elementi[idx_desc].strip()
                
                # Se l'ID del prodotto esiste 
                if prod_id:
                    # Salviamo i dati nel nostro dizionario, passandoli prima dalla funzione di pulizia
                    dizionario_ing[prod_id] = {
                        'titolo': rimuovi_html(titol_eng_raw),
                        'descrizione': rimuovi_html(desc_eng_raw)
                    }
                    
    print(f" Caricate {len(dizionario_ing)} traduzioni.")

except FileNotFoundError:
    print(f" Errore: File '{file_txt_inglese}' non trovato.")
    exit()

print("\n Fase 2: Integrazione nel database principale...")

with open(file_json_italiano, 'r', encoding='utf-8') as f:
    catalogo = json.load(f)

contatore = 0
# Analizziamo ogni singolo prodotto all'interno del catalogo
for prodotto in catalogo:
    prod_id = prodotto.get('id')
    
    # Se l' ID esiste nel dizionario delle traduzioni creato
    if prod_id in dizionario_ing:
        # Crea una nuova chiave 'titolo_inglese' e incolla il titolo pulito dal dizionario
        prodotto['titolo_inglese'] = dizionario_ing[prod_id]['titolo']
        
        # Crea un'altra chiave e incolla la descrizione pulita
        prodotto['descrizione_inglese'] = dizionario_ing[prod_id]['descrizione']
        
        contatore += 1
    else:
        # Se l'ID non c'è nel file inglese lascia i campi vuoti
        prodotto['titolo_inglese'] = ""
        prodotto['descrizione_inglese'] = ""

print(f" Arricchiti {contatore} prodotti con dati in inglese.")

print("\n Fase 3: Salvataggio file finale...")

# crea un nuovo file e ci scrive dentro tutto il catalogo
with open(file_output, 'w', encoding='utf-8') as f:
    json.dump(catalogo, f, ensure_ascii=False, indent=4)

print("Lavoro Completato")