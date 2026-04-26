import re
import json
import random

import csv

file_input = 'D1_corretto.txt'
file_output = 'pulizia_catalogo.json'
file_prezzi = 'Prezzi.txt'


colonne_da_tenere = {
    'CDART': 'id',
    'CDFOR': 'codice_modello',
    'CDEAN': 'ean',                 
    'DSART': 'titolo_interno',
    'DSENG': 'titolo_inglese',
    'SEO_TITLE': 'titolo_seo',
    'DSASP': 'descrizione_tecnica',
    'CARATTERISTICHE': 'caratteristiche_html',
    'SEO_DESCRIPTION': 'descrizione_seo',
    'SEO_KEYWORDS': 'tag',
    'EXAVA': 'disponibilita',
    'ABFOR': 'brand',
    'ABGRP': 'categoria',
    'DegreeProtection': 'grado_ip',
    'DinPlacesUnit': 'moduli_din',
    'Views': 'visualizzazioni',
    'Votes': 'voti',
    'Buyed': 'acquisti',
    'ImageURL': 'immagine_url'
}

# FUNZIONI DI PULIZIA 

def estrai_ip(valore_esistente, testo_unito):
    
    # Estrae il grado di protezione IP (es. IP40, IP65)
    # Se il gestionale aveva già la colonna compilata (valore_esistente), usa quella e non cerca
    
    if valore_esistente: return valore_esistente
    # Cerca "IP" seguito (con o senza spazi) da 2 numeri o una X (es. IP40, IP 55, IPX4)
    match = re.search(r'IP\s*-?\s*([0-9X]{2})', str(testo_unito), re.IGNORECASE)
    if match: return "IP" + match.group(1).upper()
    return ""

def estrai_moduli(valore_esistente, testo_unito):

    # Estrae il numero di Moduli DIN (es. '3 moduli' o 'moduli 12').
    # Come per l'IP, cerca prima se il dato esiste già in una colonna dedicata.

    if valore_esistente: return valore_esistente
    # Cerca "3 moduli", "1 modulo", "moduli 4", "moduli N° 12"
    match = re.search(r'(\d+)\s*modul[io]|modul[io][\s:°N]*(\d+)', str(testo_unito), re.IGNORECASE)
    if match: 
        return match.group(1) if match.group(1) else match.group(2)
    return ""

def rimuovi_html(testo):
    
    # Ripulisce le descrizioni eliminando tutti i tag HTML 
    
    if not testo: return ""
    pulito = re.sub(r'<.*?>', ' ', str(testo))
    return " ".join(pulito.split())

# PRE-CARICAMENTO PREZZI IN MEMORIA

nuovi_prezzi = {}
try:
    with open(file_prezzi, 'r', encoding='utf-8') as f_prezzi:
        lettore = csv.DictReader(f_prezzi, delimiter='\t') 
        for riga in lettore:
            id_prodotto = riga.get('cdart', '').strip() 
            prezzo_str = riga.get('prntve', '0')
            try:
                prezzo_float = float(str(prezzo_str).replace(',', '.').replace('€', '').strip())
                nuovi_prezzi[id_prodotto] = prezzo_float
            except ValueError:
                pass
    
except FileNotFoundError:
    print(f"ATTENZIONE: File '{file_prezzi}' non trovato. I prezzi non verranno aggiornati.")


# MOTORE DI ELABORAZIONE
catalogo = [] # Vengono salvati i prodotti prima di essere esportati in Json
prodotti_scartati = 0
prodotti_aggiornati = 0

with open(file_input, 'r', encoding='utf-8') as f:
    intestazione_grezza = f.readline().strip('\n').split('\t')
    intestazione = [col.strip() for col in intestazione_grezza]
    numero_colonne_atteso = len(intestazione)

    mappa_indici = {col: i for i, col in enumerate(intestazione) if col in colonne_da_tenere}

    riga_corrente = ""
    colonne_correnti = 0
    prodotti_letti = 0

    # Lettura riga per riga del file
    for linea in f:
        linea_pulita = linea.strip('\n')
        
        # Se inizia a leggere un nuovo prodotto
        if riga_corrente == "":
            riga_corrente = linea_pulita
            colonne_correnti = linea_pulita.count('\t') + 1 # Conta quante colonne ci sono

        # Se la riga precedente era spezzata, unisce il pezzo nuovo a quello vecchio    
        else:
            riga_corrente += " " + linea_pulita
            colonne_correnti += linea_pulita.count('\t')

        # Se abbiamo raggiunto o superato il numero di colonne dell'intestazione, abbiamo l'intero prodotto
        if colonne_correnti >= numero_colonne_atteso:
            elementi = riga_corrente.split('\t')
            
            # Assegnazione dei valori
            prodotto = {}
            for col_orig, nuovo_nome in colonne_da_tenere.items():
                # Se la colonna esiste nella mappa ed è presente nella riga
                if col_orig in mappa_indici and mappa_indici[col_orig] < len(elementi):
                    # Salvia il valore nel dizionario col suo nuovo nome (es. 'id': '123')
                    prodotto[nuovo_nome] = elementi[mappa_indici[col_orig]].strip()
                else:
                    # Se il dato manca, lascia il campo vuoto
                    prodotto[nuovo_nome] = ""

                    # Se l'ID è vuoto o non esiste, scartiamo direttamente il prodotto
                if not prodotto.get('id') or prodotto['id'] == "":
                    prodotti_scartati += 1
                    riga_corrente = ""
                    colonne_correnti = 0
                    continue 
                
                id_prodotto_corrente = prodotto.get('id', '')

            # Cerca nel listino, se non c'è metti 0.0
            prodotto['prezzo'] = nuovi_prezzi.get(prodotto['id'], 0.0)
            
            # URL immagine prodotto
            # Se la colonna immagine è vuota, costruisce l'URL dinamicamente usando l'ID
            if not prodotto['immagine_url']:
                # Usa il CDART estratto
                id_prodotto = prodotto.get('id', '')
                if id_prodotto:
                    prodotto['immagine_url'] = f"https://cdn.dibiasi.it/{id_prodotto}.webp"
            
            # URL immagine Brand
            brand_codice = prodotto.get('brand', '')
            if brand_codice:
                # Usiamo .upper() per assicurarci che '4bx' diventi '4BX'
                prodotto['brand_img'] = f"https://cdn.dibiasi.it/static_content/abfor/{brand_codice.upper()}.webp"
            else:
                prodotto['brand_img'] = ""

            # FASE DI ESTRAZIONE AVANZATA
            titolo_raw = prodotto['titolo_interno']
            tecnica_raw = prodotto['descrizione_tecnica']
            
            html_raw = prodotto.get('caratteristiche_html', '')
        
            testo_completo_ricerca = f"{titolo_raw} {tecnica_raw} {html_raw}"
            
            prodotto['grado_ip'] = estrai_ip(prodotto['grado_ip'], testo_completo_ricerca)
            prodotto['moduli_din'] = estrai_moduli(prodotto['moduli_din'], testo_completo_ricerca)
            
           
            testo_html_pulito = rimuovi_html(html_raw)
            testo_tec_pulito = rimuovi_html(tecnica_raw)
            prodotto['descrizione_completa'] = (testo_tec_pulito + " " + testo_html_pulito).strip()
            
            del prodotto['caratteristiche_html']
            del prodotto['descrizione_tecnica']

            # FASE AUTO-COMPLETAMENTO
            # Se la SEO manca, usa il titolo interno e la descrizione 
            if not prodotto['titolo_seo']: prodotto['titolo_seo'] = prodotto['titolo_interno']
            if not prodotto['descrizione_seo']: prodotto['descrizione_seo'] = prodotto['descrizione_completa']

            # I Tag vengono generati unendo Brand, Modello e Categoria
            if not prodotto['tag']: 
                prodotto['tag'] = ", ".join(filter(None, [prodotto['brand'], prodotto['codice_modello'], prodotto['categoria']]))
                
            
            # GENERAZIONE METRICHE RANDOM
            # Visualizzazioni: numero casuale tra 50 e 5000
            prodotto['visualizzazioni'] = random.randint(50, 5000)
            
            # Acquisti: solo una parte delle visualizzazioni (tra 0 e 10%)
            prodotto['acquisti'] = random.randint(0, int(prodotto['visualizzazioni'] * 0.1))
            
            # Voti: basati sugli acquisti (non più di 100 per prodotto)
            max_voti = min(prodotto['acquisti'], 100)
            prodotto['voti'] = random.randint(0, max_voti)
            
            
            # VALORI RANDOM DISPONIBILITÀ (Convertita in 1 e 0)
            valore_exava = prodotto.get('disponibilita', '').upper()
            
            if valore_exava == 'N' or valore_exava == '':
                # Diamo una probabilità del 30% di diventare disponibile (1)
                if random.random() < 0.30: 
                    prodotto['disponibilita'] = 1
                else:
                    prodotto['disponibilita'] = 0
            else:
                # Se era già Y o S, diventa 1, altrimenti si mette a 0
                prodotto['disponibilita'] = 1 if valore_exava in ['Y', 'S'] else 0
                
            # SALVATAGGIO PRODOTTO
            catalogo.append(prodotto)
            prodotti_letti += 1


            riga_corrente = ""
            colonne_correnti = 0

with open(file_output, 'w', encoding='utf-8') as f:
    # Salva la lista nel file JSON
    json.dump(catalogo, f, ensure_ascii=False, indent=4)
