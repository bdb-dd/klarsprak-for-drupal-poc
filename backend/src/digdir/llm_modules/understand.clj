(ns digdir.llm-modules.understand
  "LLM modules for improving text understanding (Forstå principle)"
  (:require [digdir.llm-modules.core :as core]
            [digdir.llm-client :as llm]
            [clojure.string :as str]))

;; ================================================================================
;; Sentence Simplification Module
;; ================================================================================

(def sentence-simplification-prompt
  "Du er en ekspert på klarspråk. Forenkle følgende setninger for bedre forståelse:

KRAV:
- Maksimalt 20 ord per setning
- Bruk enkle setningsstrukturer (subjekt-verb-objekt)
- Behold all viktig informasjon
- Bruk norsk klarspråk
- Legg til bindeord der det trengs for flyt
- Unngå innviklede leddsetninger

TEKST SOM SKAL FORENKLES:
{text}

FORENKLET VERSJON:")

(defn create-sentence-simplification-module
  "Create a module for simplifying complex sentences"
  [llm-client]
  (core/create-module
   :sentence-simplification
   "Simplifies complex sentences while preserving meaning"
   sentence-simplification-prompt
   llm-client))

;; ================================================================================
;; Technical Term Explanation Module
;; ================================================================================

(def technical-term-explanation-prompt
  "Du er en ekspert på å forklare tekniske termer på en enkel måte.

OPPGAVE:
1. Identifiser alle tekniske eller spesialiserte termer i teksten
2. Gi enkle norske forklaringer i parentes etter hver term
3. Foreslå hverdagslige alternativer der det er mulig
4. Behold den opprinnelige termen, men gjør den forståelig

FORMAT:
- Teknisk term (enkel forklaring)
- Eller erstatt med enklere ord der det passer

TEKST:
{text}

TEKST MED FORKLARINGER:")

(defn create-technical-term-module
  "Create a module for explaining technical terms"
  [llm-client]
  (core/create-module
   :technical-term-explanation
   "Explains technical terms and suggests simpler alternatives"
   technical-term-explanation-prompt
   llm-client))

;; ================================================================================
;; Concept Clarification Module
;; ================================================================================

(def concept-clarification-prompt
  "Du er en ekspert på å gjøre abstrakte konsepter konkrete og forståelige.

OPPGAVE:
- Gjør abstrakte konsepter mer konkrete
- Legg til praktiske eksempler fra hverdagen
- Bruk analogier som folk kjenner til
- Erstatt abstrakte ord med konkrete
- Behold norsk kulturell kontekst

EKSEMPEL PÅ FORBEDRING:
Abstrakt: \"Implementere en helhetlig strategi\"
Konkret: \"Lage en plan som dekker alle områder\"

ABSTRAKT TEKST:
{text}

KONKRET OG FORSTÅELIG VERSJON:")

(defn create-concept-clarification-module
  "Create a module for making abstract concepts concrete"
  [llm-client]
  (core/create-module
   :concept-clarification
   "Makes abstract concepts more concrete with examples"
   concept-clarification-prompt
   llm-client))

;; ================================================================================
;; Context Addition Module
;; ================================================================================

(def context-addition-prompt
  "Du er en ekspert på å legge til nødvendig kontekst for bedre forståelse.

OPPGAVE:
- Identifiser hva slags bakgrunnskunnskap som tas for gitt
- Legg til korte forklaringer der det trengs
- Forklar hvorfor denne informasjonen er viktig
- Forklar årsak-virkning-sammenhenger
- Bruk norsk klarspråk

RETNINGSLINJER:
- Ikke overdrive med forklaringer
- Kun legg til det som er nødvendig for forståelse
- Hold forklaringene korte (1-2 setninger)

TEKST SOM TRENGER KONTEKST:
{text}

TEKST MED NØDVENDIG KONTEKST:")

(defn create-context-addition-module
  "Create a module for adding missing context"
  [llm-client]
  (core/create-module
   :context-addition
   "Adds necessary context for better understanding"
   context-addition-prompt
   llm-client))

;; ================================================================================
;; Readability Optimization Module
;; ================================================================================

(def readability-optimization-prompt
  "Du er en ekspert på å optimalisere tekst for lesbarhet.

MÅL: LIX-score under {target-lix} (standard: 40)

TEKNIKKER:
- Bruk korte, vanlige ord (maks 12 bokstaver)
- Korte setninger (maks 15-20 ord)
- Aktiv stemme fremfor passiv
- Konkrete ord fremfor abstrakte
- Unngå fagsjargong

BEHOLD:
- All faktainformasjon
- Nøyaktighet i budskapet
- Norsk språkstil

ORIGINAL TEKST:
{text}

OPTIMALISERT FOR LESBARHET:")

(defn create-readability-optimization-module
  "Create a module for optimizing readability to target LIX score"
  [llm-client]
  (core/create-module
   :readability-optimization
   "Optimizes text for specific readability level"
   readability-optimization-prompt
   llm-client))

;; ================================================================================
;; Combined Understanding Enhancement
;; ================================================================================

(defn enhance-understanding
  "Apply multiple understanding improvements to text"
  [text llm-client & {:keys [simplify-sentences 
                             explain-terms 
                             clarify-concepts
                             add-context
                             target-lix]
                      :or {simplify-sentences true
                           explain-terms true
                           clarify-concepts false
                           add-context false
                           target-lix 40}}]
  (let [modules (cond-> []
                  simplify-sentences 
                  (conj (create-sentence-simplification-module llm-client))
                  
                  explain-terms
                  (conj (create-technical-term-module llm-client))
                  
                  clarify-concepts
                  (conj (create-concept-clarification-module llm-client))
                  
                  add-context
                  (conj (create-context-addition-module llm-client)))]
    
    ;; Apply modules in sequence
    (reduce (fn [current-text module]
             (let [improved (core/improve module current-text nil 
                                         {:target-lix target-lix})]
               (or improved current-text)))
           text
           modules)))

;; ================================================================================
;; Specialized Simplification Functions
;; ================================================================================

(defn simplify-legal-text
  "Specialized simplification for legal/regulatory text"
  [text llm-client]
  (let [legal-prompt "Du er en ekspert på å forenkle juridisk språk til klarspråk.

VIKTIG:
- Behold juridisk nøyaktighet
- Forklar juridiske termer i parentes
- Bruk aktiv form der det er mulig
- Strukturer med punktlister for vilkår
- Marker plikter og rettigheter tydelig

JURIDISK TEKST:
{text}

FORENKLET VERSJON (juridisk korrekt men lettere å forstå):"]
    (llm/generate-suggestion llm-client 
                            (str/replace legal-prompt "{text}" text)
                            "Simplify legal text while maintaining accuracy")))

(defn simplify-medical-text
  "Specialized simplification for medical/health text"
  [text llm-client]
  (let [medical-prompt "Du er en ekspert på å forklare medisinsk informasjon enkelt.

OPPGAVE:
- Forklar medisinske termer med hverdagslige ord
- Behold medisinske termer men legg til forklaring
- Bruk analogier for kroppsfunksjoner
- Fokuser på hva pasienten trenger å vite
- Unngå unødvendig skremming

MEDISINSK TEKST:
{text}

PASIENTVENNLIG VERSJON:"]
    (llm/generate-suggestion llm-client
                            (str/replace medical-prompt "{text}" text)
                            "Simplify medical text for patients")))

(defn simplify-technical-instructions
  "Specialized simplification for technical instructions"
  [text llm-client]
  (let [instruction-prompt "Du er en ekspert på å forenkle tekniske instruksjoner.

FORMAT:
1. Ett steg per setning
2. Start med verb (gjør dette)
3. Forklar tekniske termer første gang
4. Legg til \"tips\" eller \"merk\" for viktige detaljer
5. Bruk \"hvis... så...\" for feilsøking

TEKNISKE INSTRUKSJONER:
{text}

FORENKLEDE INSTRUKSJONER:"]
    (llm/generate-suggestion llm-client
                            (str/replace instruction-prompt "{text}" text)
                            "Simplify technical instructions")))

;; ================================================================================
;; Register Modules
;; ================================================================================

(defn register-understanding-modules!
  "Register all understanding modules"
  [llm-client]
  (core/register-module! :sentence-simplification 
                        (create-sentence-simplification-module llm-client))
  (core/register-module! :technical-term-explanation
                        (create-technical-term-module llm-client))
  (core/register-module! :concept-clarification
                        (create-concept-clarification-module llm-client))
  (core/register-module! :context-addition
                        (create-context-addition-module llm-client))
  (core/register-module! :readability-optimization
                        (create-readability-optimization-module llm-client)))