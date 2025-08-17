(ns digdir.llm-modules.cross-cutting
  "Cross-cutting LLM modules that apply across all ISO principles"
  (:require [digdir.llm-modules.core :as core]
            [digdir.llm-client :as llm]
            [clojure.string :as str]))

;; ================================================================================
;; Bureaucratic to Plain Language Converter
;; ================================================================================

(def bureaucratic-converter-prompt
  "Du er en ekspert på å forvandle byråkratisk språk til klarspråk.

OPPGAVE: Gjør om byråkratisk tekst til klart, enkelt norsk.

ERSTATT:
- Formelle/gammeldagse ord → hverdagsord
- Lange sammensatte ord → kortere alternativer
- Passive formuleringer → aktive
- Abstrakte begreper → konkrete
- Fagsjargong → vanlige uttrykk

EKSEMPLER:
- \"iverksette\" → \"starte\"
- \"virksomheten\" → \"bedriften\" eller \"vi\"
- \"implementere\" → \"gjennomføre\"
- \"angående\" → \"om\"
- \"benytte\" → \"bruke\"
- \"tilsendes\" → \"vi sender\"

BEHOLD:
- All faktainformasjon
- Juridisk nøyaktighet der det kreves
- Respektfull tone

BYRÅKRATISK TEKST:
{text}

KLARSPRÅK VERSJON:")

(defn create-bureaucratic-converter-module
  "Create a module for converting bureaucratic language"
  [llm-client]
  (core/create-module
   :bureaucratic-converter
   "Transforms bureaucratic language to plain language"
   bureaucratic-converter-prompt
   llm-client))

;; ================================================================================
;; Passive to Active Voice Converter
;; ================================================================================

(def passive-to-active-prompt
  "Du er en ekspert på å gjøre om passiv til aktiv form i norsk.

IDENTIFISER OG KONVERTER:
1. S-passiv (behandles, sendes) → aktiv form
2. Bli-passiv (blir behandlet) → aktiv form
3. Modal passiv (kan behandles) → aktiv form

TEKNIKKER:
- Finn det logiske subjektet (hvem gjør handlingen)
- Hvis subjekt mangler, bruk \"vi\", \"du\" eller konkret aktør
- Behold formalitetsnivå der det passer

EKSEMPLER:
- \"Søknaden behandles\" → \"Vi behandler søknaden\"
- \"Svar vil bli sendt\" → \"Vi sender svar\"
- \"Dette må gjøres\" → \"Du må gjøre dette\"
- \"Dokumentet skal underskrives\" → \"Du skal underskrive dokumentet\"

PASSIV TEKST:
{text}

AKTIV FORM:")

(defn create-passive-to-active-module
  "Create a module for converting passive to active voice"
  [llm-client]
  (core/create-module
   :passive-to-active
   "Converts passive voice to active voice"
   passive-to-active-prompt
   llm-client))

;; ================================================================================
;; Gender-Neutral Language Module
;; ================================================================================

(def gender-neutral-prompt
  "Du er en ekspert på kjønnsnøytralt språk i norsk.

GJØR SPRÅKET KJØNNSNØYTRALT:
- Erstatt kjønnede yrkestitler med nøytrale
- Bruk inkluderende pronomen
- Balanser eksempler mellom kjønn
- Unngå stereotyper

ERSTATT:
- \"lege/leginne\" → \"lege\"
- \"sykepleierske\" → \"sykepleier\"
- \"formann\" → \"leder\"
- \"mannskap\" → \"personell\"
- \"han/hun\" → \"vedkommende\" eller omskriv

BEHOLD:
- Naturlig norsk språkflyt
- Klarhet i kommunikasjonen

TEKST:
{text}

KJØNNSNØYTRAL VERSJON:")

(defn create-gender-neutral-module
  "Create a module for gender-neutral language"
  [llm-client]
  (core/create-module
   :gender-neutral
   "Ensures gender-inclusive language"
   gender-neutral-prompt
   llm-client))

;; ================================================================================
;; Cultural Sensitivity Module
;; ================================================================================

(def cultural-sensitivity-prompt
  "Du er en ekspert på kulturelt sensitivt språk.

TILPASS FOR KULTURELT MANGFOLD:
- Fjern kulturelle antakelser
- Bruk inkluderende eksempler
- Respekter ulike tradisjoner
- Forklar norske konsepter som kan være ukjente
- Vær sensitiv for religiøse/kulturelle forskjeller

VURDER:
- Er eksemplene relevante for alle?
- Forutsettes kjennskap til norsk kultur?
- Er språket inkluderende?
- Respekteres ulike bakgrunner?

ORIGINAL TEKST:
{text}

KULTURELT SENSITIV VERSJON:")

(defn create-cultural-sensitivity-module
  "Create a module for cultural sensitivity"
  [llm-client]
  (core/create-module
   :cultural-sensitivity
   "Ensures cultural appropriateness"
   cultural-sensitivity-prompt
   llm-client))

;; ================================================================================
;; Legal Compliance Module
;; ================================================================================

(def legal-compliance-prompt
  "Du er en ekspert på juridisk klarspråk.

FORENKLE JURIDISK TEKST MENS DU:
- Beholder juridisk nøyaktighet
- Sikrer alle påkrevde elementer er med
- Forklarer juridiske termer
- Markerer plikter og rettigheter tydelig

STRUKTUR:
Dine rettigheter:
• [Rett 1]
• [Rett 2]

Dine plikter:
• [Plikt 1]
• [Plikt 2]

Viktige frister:
• [Frist 1]
• [Frist 2]

JURIDISK TEKST:
{text}

JURIDISK KORREKT KLARSPRÅK:")

(defn create-legal-compliance-module
  "Create a module for legal text simplification"
  [llm-client]
  (core/create-module
   :legal-compliance
   "Simplifies legal text while maintaining accuracy"
   legal-compliance-prompt
   llm-client))

;; ================================================================================
;; Document Summarization Module
;; ================================================================================

(def summarization-prompt
  "Du er en ekspert på å lage klare sammendrag.

LAG SAMMENDRAG MED:
- Maksimalt {max-words} ord
- Hovedbudskapet først
- Viktigste punkter som kulepunkter
- Handling som kreves av leseren
- Kritiske frister eller datoer

FORMAT:
**Hovedbudskap:** [1-2 setninger]

**Viktige punkter:**
• [Punkt 1]
• [Punkt 2]
• [Punkt 3]

**Dette må du gjøre:** [hvis relevant]

**Frist:** [hvis relevant]

FULL TEKST:
{text}

SAMMENDRAG:")

(defn create-summarization-module
  "Create a module for document summarization"
  [llm-client]
  (core/create-module
   :summarization
   "Creates clear, concise summaries"
   summarization-prompt
   llm-client))

;; ================================================================================
;; Plain Language Certification Module
;; ================================================================================

(defn certify-plain-language
  "Check if text meets plain language standards"
  [text llm-client]
  (let [certification-prompt "Evaluer om denne teksten møter klarspråkskrav:

SJEKKLISTE:
☐ Enkle, vanlige ord
☐ Korte setninger (under 20 ord)
☐ Aktiv form
☐ Logisk struktur
☐ Tydelige overskrifter
☐ Konkret språk
☐ Handlingsrettet
☐ Tilpasset målgruppe

For hver punkt, gi:
- Status: ✅ Oppfylt / ⚠️ Delvis / ❌ Ikke oppfylt
- Kommentar: [kort forklaring]

TEKST:
{text}

EVALUERING:"]
    (llm/generate-suggestion llm-client
                            (str/replace certification-prompt "{text}" text)
                            "Certify plain language compliance")))

;; ================================================================================
;; Automated Improvement Pipeline
;; ================================================================================

(defn create-improvement-pipeline
  "Create a complete improvement pipeline"
  [llm-client]
  (let [modules [(create-bureaucratic-converter-module llm-client)
                (create-passive-to-active-module llm-client)
                (create-gender-neutral-module llm-client)]]
    (fn [text options]
      (reduce (fn [current-text module]
               (let [improved (core/improve-with-cache module current-text nil options)]
                 (or improved current-text)))
             text
             modules))))

;; ================================================================================
;; Emergency Simplification
;; ================================================================================

(defn emergency-simplify
  "Aggressive simplification for critical communications"
  [text llm-client]
  (let [emergency-prompt "KRITISK MELDING - Gjør denne teksten EKSTREMT enkel:

KRAV:
- Maks 10 ord per setning
- Kun de 1000 vanligste ordene
- Kun hovedbudskap
- Store bokstaver for VIKTIG info
- Tydelige handlinger

EKSEMPEL:
Original: \"Personer som er berørt av hendelsen bes vennligst evakuere...\"
Forenklet: \"GÅ UT NÅ. Ikke bruk heis. Gå til samleplass.\"

TEKST:
{text}

EKSTREMT FORENKLET:"]
    (llm/generate-suggestion llm-client
                            (str/replace emergency-prompt "{text}" text)
                            "Emergency simplification")))

;; ================================================================================
;; Multi-Format Output Module
;; ================================================================================

(defn create-multi-format-output
  "Create multiple format versions of text"
  [text llm-client formats]
  (let [format-prompts {:email "Format som profesjonell e-post med emne, hilsen og signatur"
                       :sms "Format som SMS (maks 160 tegn)"
                       :web "Format for nettside med overskrifter og avsnitt"
                       :social "Format for sosiale medier (kort og engasjerende)"
                       :print "Format for utskrift med tydelig struktur"
                       :voice "Format for opplesning (naturlig talespråk)"}]
    (reduce (fn [outputs format]
             (if-let [prompt (get format-prompts format)]
               (assoc outputs format
                      (llm/generate-suggestion llm-client
                                             (str prompt "\n\nTEKST:\n" text)
                                             (str "Format as " (name format))))
               outputs))
           {}
           formats)))

;; ================================================================================
;; Register Cross-Cutting Modules
;; ================================================================================

(defn register-cross-cutting-modules!
  "Register all cross-cutting modules"
  [llm-client]
  (core/register-module! :bureaucratic-converter
                        (create-bureaucratic-converter-module llm-client))
  (core/register-module! :passive-to-active
                        (create-passive-to-active-module llm-client))
  (core/register-module! :gender-neutral
                        (create-gender-neutral-module llm-client))
  (core/register-module! :cultural-sensitivity
                        (create-cultural-sensitivity-module llm-client))
  (core/register-module! :legal-compliance
                        (create-legal-compliance-module llm-client))
  (core/register-module! :summarization
                        (create-summarization-module llm-client)))