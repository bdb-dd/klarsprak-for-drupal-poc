(ns digdir.iso-compliance
  "ISO 24495-1 Plain Language compliance analysis
   Implements the four core principles: Find, Understand, Use, Target-adapted"
  (:require [clojure.string :as str]
            [digdir.text-quality :as tq]))

;; ================================================================================
;; Core ISO 24495-1 Principles
;; ================================================================================

(defn analyze-findability
  "Analyze how easily readers can find information (Finne)"
  [text]
  (let [lines (str/split-lines text)
        paragraphs (str/split text #"\n\n+")
        ;; Check for headings (lines that are shorter and possibly capitalized)
        potential-headings (filter #(and (< (count %) 80)
                                         (not (str/ends-with? % "."))
                                         (not (str/blank? %)))
                                  lines)
        heading-ratio (/ (count potential-headings) (max 1 (count paragraphs)))
        ;; Check for structure indicators
        has-lists? (or (str/includes? text "•")
                      (str/includes? text "-")
                      (re-find #"\n\d+\." text))
        ;; Information density - words per paragraph
        avg-paragraph-length (/ (tq/count-words text) (max 1 (count paragraphs)))
        ;; Score calculation
        score (cond-> 0
                (> heading-ratio 0.2) (+ 25)
                (> heading-ratio 0.4) (+ 15)
                has-lists? (+ 20)
                (< avg-paragraph-length 100) (+ 20)
                (< avg-paragraph-length 50) (+ 20))]
    {:score (min 100 score)
     :metrics {:heading-ratio heading-ratio
               :has-lists has-lists?
               :avg-paragraph-length avg-paragraph-length
               :paragraph-count (count paragraphs)}
     :issues (cond-> []
               (< heading-ratio 0.2) (conj "Too few headings for document structure")
               (> avg-paragraph-length 150) (conj "Paragraphs are too long")
               (not has-lists?) (conj "Consider using lists for better scannability"))}))

(defn analyze-understandability
  "Analyze how easily readers can understand information (Forstå)"
  [text]
  (let [sentences (str/split text #"[.!?]+")
        words (str/split text #"\s+")
        ;; Sentence complexity
        avg-sentence-length (/ (count words) (max 1 (count sentences)))
        long-sentences (filter #(> (tq/count-words %) 25) sentences)
        ;; Word complexity
        complex-words (filter #(> (count %) 12) words)
        complex-ratio (/ (count complex-words) (max 1 (count words)))
        ;; Technical terms (simple detection)
        technical-patterns ["implementer" "fasilitere" "optimalisere" "effektivisere"
                           "systematisere" "koordinere" "synergier" "parametere"]
        technical-count (reduce + (map #(count (re-seq (re-pattern %) 
                                                       (str/lower-case text))) 
                                       technical-patterns))
        ;; Readability score
        lix-score (+ avg-sentence-length (* complex-ratio 100))
        ;; Calculate score
        score (cond-> 100
                (> avg-sentence-length 20) (- 15)
                (> avg-sentence-length 25) (- 15)
                (> complex-ratio 0.2) (- 20)
                (> complex-ratio 0.3) (- 10)
                (> technical-count 5) (- 15)
                (> lix-score 40) (- 10)
                (> lix-score 50) (- 10))]
    {:score (max 0 score)
     :metrics {:avg-sentence-length avg-sentence-length
               :complex-word-ratio complex-ratio
               :lix-score lix-score
               :technical-term-count technical-count
               :long-sentence-count (count long-sentences)}
     :issues (cond-> []
               (> avg-sentence-length 20) (conj "Sentences are too long on average")
               (> complex-ratio 0.25) (conj "Too many complex words")
               (> technical-count 3) (conj "Contains technical jargon")
               (> lix-score 50) (conj "Text is difficult to read (high LIX score)"))}))

(defn analyze-usability
  "Analyze how easily readers can use the information (Bruke)"
  [text]
  (let [;; Action words that indicate instructions
        action-patterns ["skal" "må" "bør" "kan" "gjør" "klikk" "velg" "send"
                        "fyll" "kontakt" "ring" "skriv" "last ned" "åpne"]
        action-count (reduce + (map #(count (re-seq (re-pattern (str "\\b" % "\\b"))
                                                    (str/lower-case text)))
                                    action-patterns))
        ;; Check for clear instructions
        has-numbered-steps? (boolean (re-find #"\n\d+\." text))
        has-bullet-points? (or (str/includes? text "•") 
                              (str/includes? text "-"))
        ;; Check for contact information patterns
        has-contact? (or (re-find #"\d{8}" text) ; Phone number
                        (re-find #"@" text) ; Email
                        (re-find #"www\." text)) ; Website
        ;; Check for deadlines/time references
        time-patterns ["frist" "innen" "før" "etter" "dagen" "uken" "måneden"]
        has-time-info? (boolean (some #(str/includes? (str/lower-case text) %) 
                                      time-patterns))
        ;; Calculate score
        score (cond-> 40  ; Base score
                (> action-count 3) (+ 20)
                has-numbered-steps? (+ 20)
                has-bullet-points? (+ 10)
                has-contact? (+ 15)
                has-time-info? (+ 15))]
    {:score (min 100 score)
     :metrics {:action-word-count action-count
               :has-numbered-steps has-numbered-steps?
               :has-bullet-points has-bullet-points?
               :has-contact-info has-contact?
               :has-time-references has-time-info?}
     :issues (cond-> []
               (< action-count 2) (conj "Lacks clear action words")
               (and (not has-numbered-steps?) 
                    (not has-bullet-points?)) (conj "Consider using lists for instructions")
               (not has-contact?) (conj "Missing contact information"))}))

(defn analyze-target-adaptation
  "Analyze if text is adapted to target audience (Målgruppetilpasset)"
  [text]
  (let [words (str/split (str/lower-case text) #"\s+")
        ;; Formality indicators
        formal-patterns ["herved" "således" "følgelig" "imidlertid" "deres" "vårt"]
        informal-patterns ["du" "deg" "din" "ditt" "dine"]
        formal-count (reduce + (map #(count (filter (fn [w] (= w %)) words)) 
                                    formal-patterns))
        informal-count (reduce + (map #(count (filter (fn [w] (= w %)) words)) 
                                     informal-patterns))
        ;; Consistency check
        mixed-style? (and (> formal-count 0) (> informal-count 0))
        ;; Professional jargon
        jargon-patterns ["virksomhet" "foretak" "implementering" "strategi" 
                        "synergi" "optimalisering" "effektivisering"]
        jargon-count (reduce + (map #(count (re-seq (re-pattern %) text)) 
                                    jargon-patterns))
        ;; Abbreviations without explanation
        abbrev-pattern #"\b[A-Z]{2,}\b"
        abbreviations (set (re-seq abbrev-pattern text))
        ;; Calculate appropriateness score
        score (cond-> 70  ; Base score
                mixed-style? (- 20)
                (> jargon-count 5) (- 15)
                (> jargon-count 10) (- 15)
                (> (count abbreviations) 3) (- 10)
                (> (count abbreviations) 5) (- 10))]
    {:score (max 0 score)
     :metrics {:formal-word-count formal-count
               :informal-word-count informal-count
               :mixed-style mixed-style?
               :jargon-count jargon-count
               :unexplained-abbreviations (count abbreviations)}
     :issues (cond-> []
               mixed-style? (conj "Inconsistent tone - mixing formal and informal")
               (> jargon-count 3) (conj "Contains professional jargon")
               (> (count abbreviations) 2) (conj (str "Unexplained abbreviations: " 
                                                      (str/join ", " abbreviations))))}))

(defn calculate-iso-compliance
  "Calculate overall ISO 24495-1 compliance score"
  [text]
  (let [findability (analyze-findability text)
        understandability (analyze-understandability text)
        usability (analyze-usability text)
        target-adaptation (analyze-target-adaptation text)
        ;; Weighted average (all principles equally important)
        overall-score (/ (+ (:score findability)
                           (:score understandability)
                           (:score usability)
                           (:score target-adaptation))
                        4)
        ;; Compliance level
        compliance-level (cond
                          (>= overall-score 85) :excellent
                          (>= overall-score 70) :good
                          (>= overall-score 50) :acceptable
                          :else :needs-improvement)]
    {:overall-score overall-score
     :compliance-level compliance-level
     :principles {:find findability
                  :understand understandability
                  :use usability
                  :target-adapted target-adaptation}
     :summary {:total-issues (+ (count (:issues findability))
                                (count (:issues understandability))
                                (count (:issues usability))
                                (count (:issues target-adaptation)))
               :critical-issues (filter #(or (< (:score findability) 50)
                                            (< (:score understandability) 50))
                                       [findability understandability])
               :recommendation (case compliance-level
                                :excellent "Text meets ISO 24495-1 standards excellently"
                                :good "Text is well-aligned with ISO 24495-1 standards"
                                :acceptable "Text partially meets ISO 24495-1 standards"
                                :needs-improvement "Significant improvements needed for ISO 24495-1 compliance")}}))

;; ================================================================================
;; Advanced Metrics
;; ================================================================================

(defn calculate-fog-index
  "Gunning Fog Index adapted for Norwegian"
  [text]
  (let [sentences (str/split text #"[.!?]+")
        words (str/split text #"\s+")
        complex-words (filter #(> (tq/count-syllables %) 3) words)
        avg-sentence-length (/ (count words) (max 1 (count sentences)))
        complex-percentage (/ (* 100 (count complex-words)) (max 1 (count words)))]
    (* 0.4 (+ avg-sentence-length complex-percentage))))

(defn analyze-cohesion
  "Analyze text cohesion and flow"
  [text]
  (let [sentences (str/split text #"[.!?]+")
        ;; Transition words that improve flow
        transitions ["derfor" "dermed" "således" "men" "imidlertid" "dog"
                    "dessuten" "videre" "først" "deretter" "til slutt"
                    "for eksempel" "med andre ord" "kort sagt"]
        transition-count (reduce + (map #(if (some (fn [t] 
                                                     (str/includes? (str/lower-case %) t))
                                                   transitions) 1 0)
                                        sentences))
        transition-ratio (/ transition-count (max 1 (count sentences)))
        ;; Pronoun usage for coherence
        pronouns ["den" "det" "de" "dem" "denne" "dette" "disse" "han" "hun"]
        pronoun-count (reduce + (map #(count (re-seq (re-pattern (str "\\b" % "\\b"))
                                                     (str/lower-case text)))
                                     pronouns))
        ;; Score based on cohesion indicators
        score (* 100 (min 1 (+ (* transition-ratio 2) 
                               (/ pronoun-count (* 10 (max 1 (count sentences)))))))]
    {:score score
     :transition-ratio transition-ratio
     :pronoun-density (/ pronoun-count (max 1 (count sentences)))
     :flow-quality (cond
                    (>= score 80) :excellent
                    (>= score 60) :good
                    (>= score 40) :fair
                    :else :poor)}))