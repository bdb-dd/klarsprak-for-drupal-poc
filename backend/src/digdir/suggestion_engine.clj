(ns digdir.suggestion-engine
  "Heuristic-based suggestion engine for text improvements"
  (:require [clojure.string :as str]
            [digdir.norwegian-analyzer :as norwegian]))

;; ================================================================================
;; Suggestion Types
;; ================================================================================

(defn create-suggestion
  "Create a standardized suggestion structure"
  [type original replacement reason priority]
  {:type type
   :original original
   :replacement replacement
   :reason reason
   :priority priority  ; :high, :medium, :low
   :confidence :high})  ; Heuristic suggestions have high confidence

;; ================================================================================
;; Word-Level Suggestions
;; ================================================================================

(defn suggest-word-replacements
  "Suggest simpler word replacements"
  [text]
  (let [lower-text (str/lower-case text)
        suggestions (atom [])
        ;; Check Norwegian bureaucratic terms
        _ (doseq [[complex simple] norwegian/norwegian-bureaucratic-terms]
            (when (str/includes? lower-text complex)
              (swap! suggestions conj
                     (create-suggestion
                      :word-replacement
                      complex
                      simple
                      "Forenkle byråkratisk språk"
                      :high))))
        ;; English business jargon that sneaks into Norwegian
        english-jargon {"leverage" "bruke"
                       "implement" "gjennomføre"
                       "facilitate" "legge til rette for"
                       "stakeholder" "interessent"
                       "deadline" "frist"
                       "feedback" "tilbakemelding"
                       "workshop" "arbeidsgruppe"}
        _ (doseq [[eng nor] english-jargon]
            (when (str/includes? lower-text eng)
              (swap! suggestions conj
                     (create-suggestion
                      :word-replacement
                      eng
                      nor
                      "Bruk norsk i stedet for engelsk"
                      :medium))))]
    @suggestions))

;; ================================================================================
;; Sentence-Level Suggestions
;; ================================================================================

(defn split-long-sentence
  "Suggest splitting a long sentence"
  [sentence]
  (let [words (str/split sentence #"\s+")
        word-count (count words)]
    (when (> word-count 25)
      (let [;; Find natural breaking points
            conjunctions ["og" "men" "eller" "samt" "for" "så"]
            ;; Look for conjunction around the middle
            mid-point (/ word-count 2)
            split-suggestions (atom [])]
        ;; Try to find a good split point
        (doseq [conj conjunctions]
          (let [conj-pattern (re-pattern (str "\\s+" conj "\\s+"))
                parts (str/split sentence conj-pattern 2)]
            (when (= (count parts) 2)
              (let [part1 (str/trim (first parts))
                    part2 (str/trim (second parts))]
                (when (and (> (count (str/split part1 #"\s+")) 5)
                          (> (count (str/split part2 #"\s+")) 5))
                  (swap! split-suggestions clojure.core/conj
                         {:split-at conj
                          :part1 (str part1 ".")
                          :part2 (str (str/capitalize (first part2)) 
                                     (subs part2 1))}))))))
        (when (seq @split-suggestions)
          (let [best-split (first @split-suggestions)]
            (create-suggestion
             :sentence-split
             sentence
             (str (:part1 best-split) " " (:part2 best-split))
             (str "Del opp lang setning (opprinnelig " word-count " ord)")
             :high)))))))

(defn suggest-sentence-improvements
  "Analyze sentences and suggest improvements"
  [text]
  (let [sentences (str/split text #"(?<=[.!?])\s+")
        suggestions (atom [])]
    (doseq [sentence sentences]
      ;; Check for long sentences
      (when-let [split-suggestion (split-long-sentence sentence)]
        (swap! suggestions conj split-suggestion))
      
      ;; Check for passive voice and suggest active alternatives
      (when (or (re-find #"\bblir?\s+\w+t\b" (str/lower-case sentence))
               (re-find #"\b\w+es\b" (str/lower-case sentence)))
        (swap! suggestions conj
               (create-suggestion
                :passive-to-active
                sentence
                nil  ; Will need LLM for specific rewrite
                "Vurder å bruke aktiv form"
                :medium)))
      
      ;; Check for sentences starting with subordinate clauses
      (let [subordinate-starters ["når" "hvis" "dersom" "selv om" "etter at" 
                                  "før" "siden" "fordi"]]
        (when (some #(str/starts-with? (str/lower-case (str/trim sentence)) %)
                   subordinate-starters)
          (swap! suggestions conj
                 (create-suggestion
                  :sentence-reorder
                  sentence
                  nil  ; Will need context-aware rewrite
                  "Start setningen med hovedbudskapet"
                  :low)))))
    @suggestions))

;; ================================================================================
;; Structure-Level Suggestions
;; ================================================================================

(defn suggest-structure-improvements
  "Suggest structural improvements for the text"
  [text]
  (let [paragraphs (str/split text #"\n\n+")
        suggestions (atom [])]
    
    ;; Check for very long paragraphs
    (doseq [para paragraphs]
      (let [word-count (count (str/split para #"\s+"))]
        (when (> word-count 150)
          (swap! suggestions conj
                 (create-suggestion
                  :paragraph-split
                  (str (subs para 0 (min 50 (count para))) "...")
                  nil
                  (str "Del opp langt avsnitt (" word-count " ord)")
                  :medium)))))
    
    ;; Check for lack of headings
    (when (and (> (count paragraphs) 3)
              (not (re-find #"^#{1,6}\s+" text))  ; Markdown headings
              (not (re-find #"^\d+\.\s+" text)))  ; Numbered headings
      (swap! suggestions conj
             (create-suggestion
              :add-headings
              nil
              nil
              "Legg til overskrifter for bedre struktur"
              :high)))
    
    ;; Check for missing lists
    (let [list-candidates (filter #(re-find #"(først|andre|tredje|for det første|dessuten|videre|til slutt)" 
                                           (str/lower-case %))
                                 paragraphs)]
      (when (seq list-candidates)
        (swap! suggestions conj
               (create-suggestion
                :convert-to-list
                nil
                nil
                "Vurder å bruke punktlister for opplistinger"
                :medium))))
    
    @suggestions))

;; ================================================================================
;; Readability Suggestions
;; ================================================================================

(defn suggest-readability-improvements
  "Suggest improvements based on readability metrics"
  [text lix-score]
  (let [suggestions (atom [])]
    
    (when (> lix-score 50)
      (swap! suggestions conj
             (create-suggestion
              :reduce-complexity
              nil
              nil
              (str "Teksten er for kompleks (LIX: " (format "%.1f" lix-score) 
                   "). Forenkle språket.")
              :high)))
    
    ;; Check for unexplained abbreviations
    (let [abbrevs (re-seq #"\b[A-Z]{2,}\b" text)
          unique-abbrevs (set abbrevs)]
      (when (> (count unique-abbrevs) 3)
        (swap! suggestions conj
               (create-suggestion
                :explain-abbreviations
                (str/join ", " (take 5 unique-abbrevs))
                nil
                "Forklar forkortelser ved første gangs bruk"
                :medium))))
    
    ;; Check for number formatting
    (let [large-numbers (re-seq #"\b\d{7,}\b" text)]
      (when (seq large-numbers)
        (swap! suggestions conj
               (create-suggestion
                :format-numbers
                (first large-numbers)
                nil
                "Formater store tall med mellomrom for bedre lesbarhet"
                :low))))
    
    @suggestions))

;; ================================================================================
;; Main Suggestion Generator
;; ================================================================================

(defn generate-suggestions
  "Generate all heuristic-based suggestions for text improvement"
  [text analysis-results]
  (let [;; Collect suggestions from different analyzers
        word-suggestions (suggest-word-replacements text)
        sentence-suggestions (suggest-sentence-improvements text)
        structure-suggestions (suggest-structure-improvements text)
        readability-suggestions (suggest-readability-improvements 
                                text 
                                (get-in analysis-results [:readability :lix-score] 50))
        
        ;; Combine all suggestions
        all-suggestions (concat word-suggestions
                               sentence-suggestions
                               structure-suggestions
                               readability-suggestions)
        
        ;; Sort by priority
        sorted-suggestions (sort-by (fn [s] 
                                     (case (:priority s)
                                       :high 0
                                       :medium 1
                                       :low 2))
                                   all-suggestions)]
    
    {:suggestions sorted-suggestions
     :summary {:total (count sorted-suggestions)
               :high-priority (count (filter #(= (:priority %) :high) sorted-suggestions))
               :medium-priority (count (filter #(= (:priority %) :medium) sorted-suggestions))
               :low-priority (count (filter #(= (:priority %) :low) sorted-suggestions))
               :by-type (frequencies (map :type sorted-suggestions))}
     :actionable-count (count (filter :replacement sorted-suggestions))
     :requires-llm-count (count (filter #(nil? (:replacement %)) sorted-suggestions))}))

;; ================================================================================
;; Text Transformation Functions
;; ================================================================================

(defn apply-word-replacements
  "Apply all word replacement suggestions to text"
  [text suggestions]
  (reduce (fn [txt suggestion]
           (if (= (:type suggestion) :word-replacement)
             (str/replace txt 
                         (re-pattern (str "\\b" (:original suggestion) "\\b"))
                         (:replacement suggestion))
             txt))
         text
         suggestions))

(defn simplify-text
  "Apply automatic simplifications to text"
  [text]
  (let [suggestions (suggest-word-replacements text)
        simplified (apply-word-replacements text suggestions)]
    {:original text
     :simplified simplified
     :changes-made (count suggestions)
     :suggestions-applied suggestions}))

;; ================================================================================
;; Priority Filtering
;; ================================================================================

(defn filter-suggestions-by-priority
  "Filter suggestions by priority level"
  [suggestions priority-levels]
  (filter #(contains? (set priority-levels) (:priority %)) suggestions))

(defn get-critical-suggestions
  "Get only the most critical suggestions"
  [text analysis-results]
  (let [all-suggestions (:suggestions (generate-suggestions text analysis-results))]
    (filter-suggestions-by-priority all-suggestions [:high])))