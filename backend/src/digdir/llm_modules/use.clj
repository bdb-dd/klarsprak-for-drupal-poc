(ns digdir.llm-modules.use
  "LLM modules for improving text actionability (Bruke principle)"
  (:require [digdir.llm-modules.core :as core]
            [digdir.llm-client :as llm]
            [clojure.string :as str]))

;; ================================================================================
;; Instruction Clarification Module
;; ================================================================================

(def instruction-clarification-prompt
  "Du er en ekspert på å lage klare, handlingsrettede instruksjoner.

KRAV FOR INSTRUKSJONER:
1. Bruk imperativ (bydeform): \"Klikk\", \"Send\", \"Fyll ut\"
2. Nummerer alle steg i riktig rekkefølge
3. Kun én handling per steg
4. Legg til tidsestimat eller frist der relevant
5. Inkluder hva som skjer etter hvert steg
6. Spesifiser hva brukeren trenger før de starter

FORMAT:
Før du begynner trenger du:
- [liste over forutsetninger]

Slik gjør du:
1. [Handling] → [Resultat]
2. [Handling] → [Resultat]
...

Tidsfrist: [hvis relevant]
Hjelp: [kontaktinfo hvis relevant]

ORIGINAL TEKST:
{text}

KLARE INSTRUKSJONER:")

(defn create-instruction-clarification-module
  "Create a module for clarifying instructions"
  [llm-client]
  (core/create-module
   :instruction-clarification
   "Transforms text into clear, actionable instructions"
   instruction-clarification-prompt
   llm-client))

;; ================================================================================
;; Process Visualization Module
;; ================================================================================

(def process-visualization-prompt
  "Du er en ekspert på å beskrive prosesser tydelig.

LAG EN KLAR PROSESSBESKRIVELSE MED:

Forutsetninger:
- Hva må være på plass først
- Hvilke dokumenter/informasjon trengs
- Hvem kan utføre prosessen

Steg-for-steg prosedyre:
1. [Steg med klart resultat]
2. [Steg med klart resultat]
...

Beslutningspunkter:
- Hvis [situasjon], så [handling]
- Hvis [annen situasjon], så [annen handling]

Forventet resultat:
- Hva oppnår brukeren
- Hvor lang tid tar det
- Hva er neste steg

Kontakt for hjelp:
- [Kontaktinformasjon]

PROSESS SOM SKAL BESKRIVES:
{text}

STRUKTURERT PROSESSBESKRIVELSE:")

(defn create-process-visualization-module
  "Create a module for structuring processes clearly"
  [llm-client]
  (core/create-module
   :process-visualization
   "Structures processes for easy following"
   process-visualization-prompt
   llm-client))

;; ================================================================================
;; Call-to-Action Enhancement Module
;; ================================================================================

(def cta-enhancement-prompt
  "Du er en ekspert på å lage effektive oppfordringer til handling.

LAG KLARE HANDLINGSOPPFORDRINGER:
- Start med sterk handlingsverb
- Spesifiser nøyaktig hva som skal gjøres
- Inkluder når det skal gjøres
- Forklar hva som skjer etterpå
- Legg til hvordan få hjelp ved behov

FORMAT FOR OPPFORDRING:
[VERB] [HVA] [NÅR]
→ Dette gir deg: [fordel/resultat]
→ Neste steg: [hva skjer etterpå]
→ Trenger du hjelp? [kontakt/ressurs]

KONTEKST:
{text}

FORBEDREDE HANDLINGSOPPFORDRINGER:")

(defn create-cta-enhancement-module
  "Create a module for enhancing calls-to-action"
  [llm-client]
  (core/create-module
   :cta-enhancement
   "Creates clear, compelling calls-to-action"
   cta-enhancement-prompt
   llm-client))

;; ================================================================================
;; Form Filling Assistance Module
;; ================================================================================

(def form-assistance-prompt
  "Du er en ekspert på å lage hjelpetekster for skjemafelt.

FOR HVERT FELT, LAG:
1. Hva informasjonen brukes til
2. Format som kreves (eks: DD.MM.ÅÅÅÅ)
3. Eksempel på korrekt utfylling
4. Vanlige feil å unngå
5. Hvor man finner informasjonen

FORMAT:
Felt: [Feltnavn]
- Hva: [Forklaring av formål]
- Format: [Spesifikke krav]
- Eksempel: [Konkret eksempel]
- Tips: [Hjelpsom informasjon]

SKJEMAFELT SOM TRENGER FORKLARING:
{text}

HJELPETEKSTER:")

(defn create-form-assistance-module
  "Create a module for form filling assistance"
  [llm-client]
  (core/create-module
   :form-assistance
   "Creates helpful descriptions for form fields"
   form-assistance-prompt
   llm-client))

;; ================================================================================
;; Contact Information Optimizer Module
;; ================================================================================

(def contact-optimizer-prompt
  "Du er en ekspert på å presentere kontaktinformasjon effektivt.

ORGANISER KONTAKTINFORMASJON:

For hver kontaktmetode, inkluder:
- Hva denne kontakten er best for
- Åpningstider/tilgjengelighet
- Forventet svartid
- Språk som tilbys

FORMAT:
📞 Telefon: [nummer]
   - Best for: [type henvendelser]
   - Åpent: [tider]
   - Svartid: [forventning]

✉️ E-post: [adresse]
   - Best for: [type henvendelser]
   - Svartid: [forventning]

🏢 Besøksadresse: [adresse]
   - Åpent: [tider]
   - Husk: [viktig info]

KONTAKTINFORMASJON SOM SKAL STRUKTURERES:
{text}

OPTIMALISERT KONTAKTINFORMASJON:")

(defn create-contact-optimizer-module
  "Create a module for optimizing contact information"
  [llm-client]
  (core/create-module
   :contact-optimizer
   "Structures contact information effectively"
   contact-optimizer-prompt
   llm-client))

;; ================================================================================
;; Action Planning Module
;; ================================================================================

(def action-planning-prompt
  "Du er en ekspert på å lage handlingsplaner fra informasjon.

OPPGAVE: Lag en konkret handlingsplan basert på teksten.

HANDLINGSPLAN FORMAT:
📋 Hva du må gjøre:
1. [Første handling] - Frist: [dato/tid]
2. [Andre handling] - Frist: [dato/tid]
...

📎 Dette trenger du:
- [Dokument/informasjon]
- [Annet som trengs]

⏱️ Tidsplan:
- Start: [når]
- Forventet ferdig: [når]
- Kritiske frister: [liste]

✅ Suksesskriterier:
- [Hva som viser at du er ferdig]

❓ Hvis problemer:
- [Hvem kontakte]
- [Alternativ løsning]

INFORMASJON:
{text}

HANDLINGSPLAN:")

(defn create-action-planning-module
  "Create a module for generating action plans"
  [llm-client]
  (core/create-module
   :action-planning
   "Generates concrete action plans from information"
   action-planning-prompt
   llm-client))

;; ================================================================================
;; Combined Use Enhancement
;; ================================================================================

(defn enhance-actionability
  "Apply multiple actionability improvements to text"
  [text llm-client & {:keys [clarify-instructions
                             visualize-process
                             enhance-cta
                             optimize-contact
                             create-action-plan]
                      :or {clarify-instructions true
                           visualize-process false
                           enhance-cta true
                           optimize-contact false
                           create-action-plan false}}]
  (let [modules (cond-> []
                  clarify-instructions
                  (conj (create-instruction-clarification-module llm-client))
                  
                  visualize-process
                  (conj (create-process-visualization-module llm-client))
                  
                  enhance-cta
                  (conj (create-cta-enhancement-module llm-client))
                  
                  optimize-contact
                  (conj (create-contact-optimizer-module llm-client))
                  
                  create-action-plan
                  (conj (create-action-planning-module llm-client)))]
    
    ;; Apply modules in sequence
    (reduce (fn [current-text module]
             (let [improved (core/improve module current-text nil {})]
               (or improved current-text)))
           text
           modules)))

;; ================================================================================
;; Specialized Action Functions
;; ================================================================================

(defn create-step-by-step-guide
  "Convert general information into step-by-step guide"
  [text llm-client]
  (let [guide-prompt "Lag en steg-for-steg guide fra denne informasjonen:

FORMAT:
# [Tittel på guiden]

## Dette trenger du:
- [Liste]

## Steg-for-steg:
1. [Detaljert steg]
   💡 Tips: [hvis relevant]
2. [Neste steg]
   ⚠️ Viktig: [hvis relevant]

## Vanlige problemer:
❌ Problem: [beskrivelse]
✅ Løsning: [hvordan fikse]

## Ferdig! Hva nå?
[Neste steg etter fullføring]

INFORMASJON:
{text}

STEG-FOR-STEG GUIDE:"]
    (llm/generate-suggestion llm-client
                            (str/replace guide-prompt "{text}" text)
                            "Create step-by-step guide")))

(defn create-checklist
  "Convert requirements or tasks into a checklist"
  [text llm-client]
  (let [checklist-prompt "Lag en sjekkliste fra denne informasjonen:

FORMAT:
# Sjekkliste: [Tittel]

## Før du starter:
☐ [Forutsetning 1]
☐ [Forutsetning 2]

## Hovedoppgaver:
☐ [Oppgave 1] - Frist: [hvis relevant]
  ↳ [Underoppgave hvis nødvendig]
☐ [Oppgave 2] - Frist: [hvis relevant]

## Dokumenter/bevis:
☐ [Dokument 1]
☐ [Dokument 2]

## Kvalitetssjekk:
☐ Er alle felt fylt ut korrekt?
☐ Er alle dokumenter vedlagt?
☐ Er frister overholdt?

INFORMASJON:
{text}

SJEKKLISTE:"]
    (llm/generate-suggestion llm-client
                            (str/replace checklist-prompt "{text}" text)
                            "Create checklist")))

(defn create-quick-reference
  "Create a quick reference card from detailed information"
  [text llm-client]
  (let [reference-prompt "Lag et hurtigreferansekort fra denne informasjonen:

FORMAT:
📌 HURTIGREFERANSE: [Tittel]

🎯 Hovedpunkter:
• [Viktigste punkt]
• [Nest viktigste]
• [Tredje punkt]

📞 Kontakt:
• [Primær kontakt]
• Hastesaker: [hvis relevant]

🔗 Nyttige lenker:
• [Lenke 1]: [beskrivelse]
• [Lenke 2]: [beskrivelse]

⏰ Viktige frister:
• [Frist 1]
• [Frist 2]

💡 Husk:
• [Viktig påminnelse]

DETALJERT INFORMASJON:
{text}

HURTIGREFERANSE:"]
    (llm/generate-suggestion llm-client
                            (str/replace reference-prompt "{text}" text)
                            "Create quick reference")))

;; ================================================================================
;; Register Modules
;; ================================================================================

(defn register-use-modules!
  "Register all use/actionability modules"
  [llm-client]
  (core/register-module! :instruction-clarification
                        (create-instruction-clarification-module llm-client))
  (core/register-module! :process-visualization
                        (create-process-visualization-module llm-client))
  (core/register-module! :cta-enhancement
                        (create-cta-enhancement-module llm-client))
  (core/register-module! :form-assistance
                        (create-form-assistance-module llm-client))
  (core/register-module! :contact-optimizer
                        (create-contact-optimizer-module llm-client))
  (core/register-module! :action-planning
                        (create-action-planning-module llm-client)))