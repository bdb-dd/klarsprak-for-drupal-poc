(ns digdir.norwegian-analyzer
  "Norwegian language-specific analysis for klarspråk compliance"
  (:require [clojure.string :as str]))

;; ================================================================================
;; Norwegian Language Patterns
;; ================================================================================

(def norwegian-bureaucratic-terms
  "Common bureaucratic terms in Norwegian that should be simplified"
  {"angående" "om"
   "anmode" "be"
   "anvende" "bruke"
   "avsende" "sende"
   "bedrift" "firma"
   "benytte" "bruke"
   "beramme" "fastsette"
   "dersom" "hvis"
   "effektuere" "gjøre"
   "erverve" "få"
   "etterfølgende" "senere"
   "etterspørre" "spørre om"
   "evaluere" "vurdere"
   "eventuelt" "kanskje"
   "fasilitere" "legge til rette for"
   "foranledige" "føre til"
   "foreligge" "finnes"
   "forespørsel" "spørsmål"
   "forestå" "lede"
   "foreta" "gjøre"
   "forevise" "vise"
   "forut for" "før"
   "således" "slik"
   "henvendelse" "spørsmål"
   "herved" "med dette"
   "hva angår" "om"
   "igangsette" "starte"
   "implementere" "gjennomføre"
   "inneha" "ha"
   "innhente" "få"
   "inneværende" "denne"
   "iverksette" "starte"
   "kommunisere" "snakke med"
   "meddele" "fortelle"
   "nærværende" "denne"
   "optimalisere" "forbedre"
   "påbegynne" "begynne"
   "påberope" "vise til"
   "redegjøre" "forklare"
   "rekvirere" "bestille"
   "retningsgivende" "veiledende"
   "tilkjennegi" "si"
   "tilsende" "sende"
   "tilstille" "sende"
   "utarbeide" "lage"
   "utbedring" "forbedring"
   "utføre" "gjøre"
   "vedrørende" "om"
   "videreformidle" "fortelle videre"
   "virksomhet" "bedrift"})

(def norwegian-passive-indicators
  "Patterns indicating passive voice in Norwegian"
  {:s-passive #"\b\w+es\b"  ; behandles, sendes, etc.
   :bli-passive ["blir" "ble" "blitt" "bli"]
   :modal-passive ["kan behandles" "skal sendes" "må gjøres" "bør vurderes"]})

(def norwegian-complex-compounds
  "Regex patterns for detecting overly complex compound words"
  [#"\b\w{20,}\b"  ; Words with 20+ characters
   #"\b\w+\w+\w+\w+\b"])  ; Potential multi-part compounds

;; ================================================================================
;; Analysis Functions
;; ================================================================================

(defn detect-bureaucratic-language
  "Detect and count bureaucratic terms in Norwegian text"
  [text]
  (let [lower-text (str/lower-case text)
        found-terms (atom {})
        ;; Check each bureaucratic term
        _ (doseq [[complex simple] norwegian-bureaucratic-terms]
            (let [pattern (re-pattern (str "\\b" complex "\\b"))
                  matches (re-seq pattern lower-text)]
              (when (seq matches)
                (swap! found-terms assoc complex {:count (count matches)
                                                  :suggestion simple}))))
        total-count (reduce + (map #(:count (val %)) @found-terms))]
    {:found-terms @found-terms
     :total-count total-count
     :severity (cond
                (= total-count 0) :none
                (<= total-count 3) :low
                (<= total-count 10) :medium
                :else :high)
     :score (max 0 (- 100 (* total-count 5)))}))

(defn detect-passive-voice
  "Detect passive voice constructions in Norwegian"
  [text]
  (let [sentences (str/split text #"[.!?]+")
        lower-text (str/lower-case text)
        ;; S-passive detection (words ending in -es)
        s-passive-words (re-seq #"\b\w+es\b" lower-text)
        s-passive-count (count s-passive-words)
        ;; Bli-passive detection
        bli-passive-count (reduce + (map #(count (re-seq (re-pattern (str "\\b" % "\\b")) 
                                                         lower-text))
                                         (:bli-passive norwegian-passive-indicators)))
        ;; Modal passive detection
        modal-passive-count (reduce + (map #(if (str/includes? lower-text %) 1 0)
                                           (:modal-passive norwegian-passive-indicators)))
        total-passive (+ s-passive-count bli-passive-count modal-passive-count)
        passive-ratio (/ total-passive (max 1 (count sentences)))]
    {:s-passive-count s-passive-count
     :bli-passive-count bli-passive-count
     :modal-passive-count modal-passive-count
     :total-passive-constructions total-passive
     :passive-ratio passive-ratio
     :sentences-with-passive (min (count sentences) total-passive)
     :severity (cond
                (< passive-ratio 0.1) :none
                (< passive-ratio 0.3) :low
                (< passive-ratio 0.5) :medium
                :else :high)
     :score (max 0 (- 100 (* passive-ratio 100)))}))

(defn analyze-compound-words
  "Analyze Norwegian compound words for complexity"
  [text]
  (let [words (str/split text #"\s+")
        ;; Find very long words (potential complex compounds)
        long-compounds (filter #(>= (count %) 20) words)
        ;; Find moderately long compounds
        moderate-compounds (filter #(and (>= (count %) 15) (< (count %) 20)) words)
        ;; Common Norwegian compound patterns that are acceptable
        acceptable-patterns ["kommune" "departement" "forvaltning" "tjeneste"]
        ;; Filter out acceptable compounds
        complex-compounds (remove #(some (fn [pattern] (str/includes? (str/lower-case %) pattern))
                                        acceptable-patterns)
                                 long-compounds)
        total-words (count words)
        compound-ratio (/ (+ (count complex-compounds) 
                            (* 0.5 (count moderate-compounds)))
                         (max 1 total-words))]
    {:complex-compounds complex-compounds
     :moderate-compounds (take 5 moderate-compounds)  ; Sample for review
     :total-long-words (+ (count long-compounds) (count moderate-compounds))
     :compound-ratio compound-ratio
     :severity (cond
                (< compound-ratio 0.02) :none
                (< compound-ratio 0.05) :low
                (< compound-ratio 0.1) :medium
                :else :high)
     :score (max 0 (- 100 (* compound-ratio 500)))}))

(defn detect-nominalization
  "Detect excessive nominalization in Norwegian"
  [text]
  (let [;; Common nominalization suffixes in Norwegian
        nominalization-patterns [#"\b\w+ing\b" #"\b\w+else\b" #"\b\w+sjon\b" 
                                #"\b\w+het\b" #"\b\w+skap\b"]
        nominalizations (atom [])
        ;; Find all nominalizations
        _ (doseq [pattern nominalization-patterns]
            (let [matches (re-seq pattern (str/lower-case text))]
              (swap! nominalizations concat matches)))
        total-words (count (str/split text #"\s+"))
        nominalization-count (count @nominalizations)
        nominalization-ratio (/ nominalization-count (max 1 total-words))]
    {:nominalization-count nominalization-count
     :examples (take 10 (distinct @nominalizations))
     :nominalization-ratio nominalization-ratio
     :severity (cond
                (< nominalization-ratio 0.05) :none
                (< nominalization-ratio 0.1) :low
                (< nominalization-ratio 0.15) :medium
                :else :high)
     :score (max 0 (- 100 (* nominalization-ratio 200)))}))

(defn analyze-sentence-structure
  "Analyze Norwegian sentence structure complexity"
  [text]
  (let [sentences (str/split text #"[.!?]+")
        ;; Subordinate clause indicators
        subordinate-indicators ["som" "der" "når" "hvis" "fordi" "mens" "selv om"
                               "etter at" "før" "siden" "dersom" "såfremt"]
        ;; Count sentences with multiple clauses
        complex-sentences (filter (fn [sent]
                                   (let [lower-sent (str/lower-case sent)]
                                     (>= (reduce + (map #(if (str/includes? lower-sent %) 1 0)
                                                       subordinate-indicators))
                                        2)))
                                 sentences)
        ;; Sentences starting with subordinate clauses (less direct)
        inverted-sentences (filter (fn [sent]
                                    (let [trimmed (str/trim (str/lower-case sent))]
                                      (some #(str/starts-with? trimmed %) subordinate-indicators)))
                                  sentences)
        complexity-ratio (/ (count complex-sentences) (max 1 (count sentences)))
        inversion-ratio (/ (count inverted-sentences) (max 1 (count sentences)))]
    {:total-sentences (count sentences)
     :complex-sentences (count complex-sentences)
     :inverted-sentences (count inverted-sentences)
     :complexity-ratio complexity-ratio
     :inversion-ratio inversion-ratio
     :severity (cond
                (< complexity-ratio 0.2) :none
                (< complexity-ratio 0.4) :low
                (< complexity-ratio 0.6) :medium
                :else :high)
     :score (max 0 (- 100 (* complexity-ratio 50) (* inversion-ratio 30)))}))

(defn calculate-lix-score
  "Calculate LIX readability score for Norwegian text"
  [text]
  (let [sentences (str/split text #"[.!?]+")
        words (str/split text #"\s+")
        long-words (filter #(> (count %) 6) words)
        sentence-count (max 1 (count sentences))
        word-count (max 1 (count words))
        long-word-percentage (* 100 (/ (count long-words) word-count))
        avg-sentence-length (/ word-count sentence-count)
        lix (+ avg-sentence-length long-word-percentage)]
    {:lix-score lix
     :avg-sentence-length avg-sentence-length
     :long-word-percentage long-word-percentage
     :difficulty-level (cond
                        (< lix 30) "Meget lett (barnebøker)"
                        (< lix 40) "Lett (ungdomsbøker)"
                        (< lix 50) "Middels (aviser)"
                        (< lix 60) "Vanskelig (offisielle tekster)"
                        :else "Meget vanskelig (faglige tekster)")
     :recommended-for-public (< lix 50)
     :score (max 0 (- 100 (max 0 (- lix 40))))}))

;; ================================================================================
;; Comprehensive Norwegian Analysis
;; ================================================================================

(defn analyze-norwegian-text
  "Comprehensive Norwegian language analysis"
  [text]
  (let [bureaucratic (detect-bureaucratic-language text)
        passive (detect-passive-voice text)
        compounds (analyze-compound-words text)
        nominalizations (detect-nominalization text)
        structure (analyze-sentence-structure text)
        lix (calculate-lix-score text)
        ;; Calculate overall Norwegian clarity score
        overall-score (/ (+ (:score bureaucratic)
                           (:score passive)
                           (:score compounds)
                           (:score nominalizations)
                           (:score structure)
                           (:score lix))
                        6)]
    {:overall-score overall-score
     :clarity-level (cond
                     (>= overall-score 85) :excellent
                     (>= overall-score 70) :good
                     (>= overall-score 50) :acceptable
                     :else :needs-improvement)
     :analyses {:bureaucratic-language bureaucratic
                :passive-voice passive
                :compound-words compounds
                :nominalizations nominalizations
                :sentence-structure structure
                :readability lix}
     :top-issues (vec (take 3 (sort-by :severity 
                                       (filter #(not= (:severity %) :none)
                                              [bureaucratic passive compounds 
                                               nominalizations structure]))))
     :recommendations (cond-> []
                       (= (:severity bureaucratic) :high) 
                       (conj "Replace bureaucratic terms with simpler alternatives")
                       
                       (= (:severity passive) :high)
                       (conj "Use more active voice constructions")
                       
                       (= (:severity compounds) :high)
                       (conj "Break down complex compound words")
                       
                       (= (:severity nominalizations) :high)
                       (conj "Use more verbs instead of nominalizations")
                       
                       (= (:severity structure) :high)
                       (conj "Simplify sentence structure")
                       
                       (> (:lix-score lix) 50)
                       (conj "Reduce text complexity for better public understanding"))}))