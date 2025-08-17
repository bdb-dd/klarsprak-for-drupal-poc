(ns digdir.llm-modules.target-adapted
  "LLM modules for audience adaptation (Målgruppetilpasset principle)"
  (:require [digdir.llm-modules.core :as core]
            [digdir.llm-client :as llm]
            [clojure.string :as str]))

;; ================================================================================
;; Youth Adaptation Module (13-18 years)
;; ================================================================================

(def youth-adaptation-prompt
  "Du er en ekspert på å tilpasse tekst for ungdom (13-18 år).

TILPASS TEKSTEN FOR UNGDOM:
- Bruk hverdagsspråk som ungdom forstår
- Korte setninger og avsnitt (maks 2-3 linjer)
- Direkte og uformell tone (men respektfull)
- Forklar voksenbegreper hvis de må brukes
- Relaterbare eksempler fra ungdoms hverdag
- Unngå å være nedlatende eller barnslig
- Bruk \"du\" og \"deg\" konsekvent
- Forklar hvorfor dette er relevant for dem

IKKE:
- Prøv for hardt å være kul
- Bruk overdreven slang
- Forenkle til barnenivå

ORIGINAL TEKST:
{text}

UNGDOMSTILPASSET VERSJON:")

(defn create-youth-adaptation-module
  "Create a module for adapting text for youth"
  [llm-client]
  (core/create-module
   :youth-adaptation
   "Adapts text for teenage readers (13-18)"
   youth-adaptation-prompt
   llm-client))

;; ================================================================================
;; Senior Adaptation Module (65+ years)
;; ================================================================================

(def senior-adaptation-prompt
  "Du er en ekspert på å tilpasse tekst for seniorer (65+ år).

TILPASS FOR ELDRE LESERE:
- Klar og respektfull norsk
- Unngå moderne anglisismer og IT-sjargong
- Forklar digitale konsepter grundig
- Bruk tradisjonelle norske ord og uttrykk
- Tålmodige og grundige forklaringer
- Større skrift-vennlige avsnitt
- Tydelige overganger mellom temaer
- Inkluder kontaktmuligheter utenom digitale

BEHOLD:
- Respektfull og verdig tone
- Voksen tilnærming
- All viktig informasjon

ORIGINAL TEKST:
{text}

SENIORTILPASSET VERSJON:")

(defn create-senior-adaptation-module
  "Create a module for adapting text for seniors"
  [llm-client]
  (core/create-module
   :senior-adaptation
   "Adapts text for senior readers (65+)"
   senior-adaptation-prompt
   llm-client))

;; ================================================================================
;; New Norwegian Speakers Module
;; ================================================================================

(def new-speakers-prompt
  "Du er en ekspert på å tilpasse tekst for personer som lærer norsk.

TILPASS FOR NYE NORSKTALENDE (A2-B1 nivå):
- Bruk kun grunnleggende ordforråd (1500 vanligste ord)
- Ingen idiomer, uttrykk eller metaforer
- Maks 15 ord per setning
- Enkel grammatikk (presens/fortid, ikke komplekse former)
- Forklar norskspesifikke konsepter
- Ett budskap per setning
- Aktiv form fremfor passiv
- Konkrete ord fremfor abstrakte

STRUKTUR:
- Kort innledning som forklarer hva teksten handler om
- Hoveddel med tydelige overskrifter
- Oppsummering av viktigste punkter

ORIGINAL TEKST:
{text}

FORENKLET FOR NYE NORSKTALENDE:")

(defn create-new-speakers-module
  "Create a module for new Norwegian speakers"
  [llm-client]
  (core/create-module
   :new-speakers-adaptation
   "Adapts text for non-native Norwegian speakers"
   new-speakers-prompt
   llm-client))

;; ================================================================================
;; Professional Audience Module
;; ================================================================================

(def professional-adaptation-prompt
  "Du er en ekspert på å optimalisere tekst for profesjonelle lesere.

OPTIMALISER FOR FAGFOLK:
- Behold teknisk presisjon og nyanser
- Legg til sammendrag for rask oversikt
- Strukturer med tydelige overskrifter
- Bruk punktlister for nøkkelinformasjon
- Profesjonell men tilgjengelig tone
- Effektiv norsk forretningsspråk
- Fremhev beslutningsrelevant informasjon
- Inkluder målbare resultater og konsekvenser

FORMAT:
Sammendrag: [2-3 setninger]

Hovedpunkter:
• [Punkt 1]
• [Punkt 2]

[Detaljert informasjon med god struktur]

ORIGINAL TEKST:
{text}

PROFESJONELT OPTIMALISERT:")

(defn create-professional-adaptation-module
  "Create a module for professional audience"
  [llm-client]
  (core/create-module
   :professional-adaptation
   "Optimizes text for professional readers"
   professional-adaptation-prompt
   llm-client))

;; ================================================================================
;; Parent/Guardian Module
;; ================================================================================

(def parent-adaptation-prompt
  "Du er en ekspert på å tilpasse informasjon for foreldre og foresatte.

TILPASS FOR FORELDRE:
- Fokus på hva foreldre må gjøre
- Fremhev viktige datoer og frister
- Praktiske konsekvenser for familien
- Hvordan hjelpe barna deres
- Kostnader og økonomiske aspekter
- Sikkerhet og trygghet for barn
- Klare handlingspunkter for foreldre
- Kontaktinfo for spørsmål

STRUKTUR:
Hva dette betyr for ditt barn: [...]
Hva du som forelder må gjøre: [...]
Viktige datoer: [...]
Kostnader: [...]
Kontakt ved spørsmål: [...]

ORIGINAL TEKST:
{text}

FORELDRETILPASSET VERSJON:")

(defn create-parent-adaptation-module
  "Create a module for parent/guardian audience"
  [llm-client]
  (core/create-module
   :parent-adaptation
   "Adapts information for parents/guardians"
   parent-adaptation-prompt
   llm-client))

;; ================================================================================
;; Audience Analysis Function
;; ================================================================================

(defn analyze-audience-needs
  "Analyze text to determine best audience adaptation"
  [text]
  (let [text-lower (str/lower-case text)
        ;; Check for audience indicators
        youth-indicators ["skole" "ungdom" "elev" "videregående" "russetid"]
        senior-indicators ["pensjon" "elder" "senior" "alderspensjon"]
        parent-indicators ["barn" "foreldre" "foresatte" "skolestart"]
        prof-indicators ["virksomhet" "strategi" "implementering" "ledelse"]
        
        youth-score (count (filter #(str/includes? text-lower %) youth-indicators))
        senior-score (count (filter #(str/includes? text-lower %) senior-indicators))
        parent-score (count (filter #(str/includes? text-lower %) parent-indicators))
        prof-score (count (filter #(str/includes? text-lower %) prof-indicators))]
    
    ;; Return most likely audience
    (cond
      (> youth-score 0) :youth
      (> senior-score 0) :senior
      (> parent-score 0) :parent
      (> prof-score 0) :professional
      :else :general)))

;; ================================================================================
;; Multi-Audience Adaptation
;; ================================================================================

(defn create-multi-audience-versions
  "Create versions for multiple audiences"
  [text llm-client audiences]
  (let [modules {:youth (create-youth-adaptation-module llm-client)
                :senior (create-senior-adaptation-module llm-client)
                :new-speakers (create-new-speakers-module llm-client)
                :professional (create-professional-adaptation-module llm-client)
                :parent (create-parent-adaptation-module llm-client)}]
    (reduce (fn [versions audience]
             (if-let [module (get modules audience)]
               (assoc versions audience 
                      (core/improve module text nil {}))
               versions))
           {}
           audiences)))

;; ================================================================================
;; Tone Adjustment Functions
;; ================================================================================

(defn adjust-formality
  "Adjust formality level of text"
  [text llm-client formality-level]
  (let [prompt (case formality-level
                :very-formal
                "Gjør teksten svært formell med høflig tiltaleform (De/Deres):\n{text}"
                
                :formal
                "Gjør teksten formell men tilgjengelig:\n{text}"
                
                :neutral
                "Gi teksten en nøytral, profesjonell tone:\n{text}"
                
                :informal
                "Gjør teksten uformell og direkte (du-form):\n{text}"
                
                :casual
                "Gjør teksten hverdagslig og avslappet:\n{text}"
                
                "Juster formalitetsnivå:\n{text}")]
    (llm/generate-suggestion llm-client
                            (str/replace prompt "{text}" text)
                            "Adjust formality level")))

(defn add-empathy
  "Add empathetic tone to text"
  [text llm-client situation]
  (let [prompt "Legg til en empatisk og støttende tone til denne teksten.

SITUASJON: {situation}

TEKNIKKER:
- Anerkjenn leserens situasjon
- Vis forståelse for utfordringer
- Bruk varme og støttende ord
- Tilby hjelp og støtte
- Unngå byråkratisk kulde

ORIGINAL:
{text}

EMPATISK VERSJON:"]
    (llm/generate-suggestion llm-client
                            (-> prompt
                                (str/replace "{text}" text)
                                (str/replace "{situation}" situation))
                            "Add empathetic tone")))

;; ================================================================================
;; Cultural Adaptation
;; ================================================================================

(defn adapt-for-cultural-context
  "Adapt text for specific cultural contexts"
  [text llm-client cultural-context]
  (let [prompt "Tilpass teksten for personer med {context} bakgrunn:

HENSYN:
- Respekter kulturelle forskjeller
- Forklar norske konsepter som kan være ukjente
- Bruk inkluderende eksempler
- Unngå kulturelle antakelser
- Vær sensitiv for ulike tradisjoner

ORIGINAL:
{text}

KULTURELT TILPASSET:"]
    (llm/generate-suggestion llm-client
                            (-> prompt
                                (str/replace "{text}" text)
                                (str/replace "{context}" cultural-context))
                            "Cultural adaptation")))

;; ================================================================================
;; Register Modules
;; ================================================================================

(defn register-target-modules!
  "Register all target adaptation modules"
  [llm-client]
  (core/register-module! :youth-adaptation
                        (create-youth-adaptation-module llm-client))
  (core/register-module! :senior-adaptation
                        (create-senior-adaptation-module llm-client))
  (core/register-module! :new-speakers-adaptation
                        (create-new-speakers-module llm-client))
  (core/register-module! :professional-adaptation
                        (create-professional-adaptation-module llm-client))
  (core/register-module! :parent-adaptation
                        (create-parent-adaptation-module llm-client)))