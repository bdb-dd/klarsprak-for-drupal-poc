(ns digdir.text-quality
  "Text quality analysis tools for plain language compliance"
  (:require [clojure.string :as str]))

;; Plain language guidelines based on Norwegian government standards
(def plain-language-rules
  {:max-sentence-length 25  ;; words
   :max-word-length 15      ;; characters
   :avoid-words ["utilize" "implement" "leverage" "facilitate" "optimize"
                 "paradigm" "synergy" "stakeholder" "bandwidth" "ecosystem"
                 "holistic" "proactive" "robust" "scalable" "seamless"
                 "cutting-edge" "best-of-breed" "enterprise" "solution"]
   :prefer-active-voice true
   :max-paragraph-sentences 4})

(defn count-words [text]
  (if (str/blank? text)
    0
    (count (str/split text #"\s+"))))

(defn count-syllables [word]
  ;; Simple approximation for syllable counting
  (let [vowels #{\a \e \i \o \u \y \æ \ø \å}
        clean-word (str/lower-case word)
        vowel-groups (re-seq #"[aeiouyæøå]+" clean-word)]
    (max 1 (count vowel-groups))))

(defn calculate-readability-score [text]
  "Calculate a simple readability score (lower is better)"
  (let [sentences (str/split text #"[.!?]+")
        words (str/split text #"\s+")
        avg-sentence-length (/ (count words) (max 1 (count sentences)))
        avg-word-length (/ (reduce + (map count words)) (max 1 (count words)))
        complex-words (count (filter #(> (count-syllables %) 3) words))
        complexity-ratio (/ complex-words (max 1 (count words)))]
    {:score (+ (* avg-sentence-length 1.5)
               (* avg-word-length 2.0)
               (* complexity-ratio 100))
     :avg-sentence-length avg-sentence-length
     :avg-word-length avg-word-length
     :complex-word-ratio complexity-ratio}))

(defn check-plain-language [text]
  "Check text against plain language guidelines"
  (let [sentences (str/split text #"[.!?]+")
        words (str/split (str/lower-case text) #"\s+")
        issues []
        ;; Check sentence length
        long-sentences (filter #(> (count-words %) (:max-sentence-length plain-language-rules)) sentences)
        issues (if (seq long-sentences)
                 (conj issues {:type :long-sentences
                               :count (count long-sentences)
                               :examples (take 3 long-sentences)})
                 issues)
        ;; Check for complex words
        avoid-words-found (filter (set (:avoid-words plain-language-rules)) words)
        issues (if (seq avoid-words-found)
                 (conj issues {:type :complex-words
                               :words (distinct avoid-words-found)
                               :count (count avoid-words-found)})
                 issues)
        ;; Check passive voice (simple heuristic)
        passive-indicators ["is being" "was being" "has been" "have been"
                            "will be" "being" "been" "be used" "be implemented"]
        passive-count (count (filter #(some (fn [indicator]
                                              (str/includes? (str/lower-case %) indicator))
                                            passive-indicators)
                                     sentences))
        issues (if (> passive-count 0)
                 (conj issues {:type :passive-voice
                               :count passive-count
                               :percentage (/ passive-count (max 1 (count sentences)))})
                 issues)]
    {:issues issues
     :readability (calculate-readability-score text)
     :statistics {:sentences (count sentences)
                  :words (count words)
                  :avg-sentence-length (/ (count words) (max 1 (count sentences)))}}))

(defn suggest-simplifications [text]
  "Suggest specific simplifications for complex text"
  (let [suggestions []
        ;; Word replacements
        replacements {"utilize" "use"
                      "implement" "do"
                      "leverage" "use"
                      "facilitate" "help"
                      "optimize" "improve"
                      "functionality" "function"
                      "methodology" "method"
                      "prerequisite" "requirement"
                      "subsequently" "then"
                      "commence" "start"
                      "terminate" "end"
                      "endeavor" "try"}
        ;; Check each replacement
        suggestions (reduce-kv
                     (fn [acc complex simple]
                       (if (str/includes? (str/lower-case text) complex)
                         (conj acc {:type :word-replacement
                                    :from complex
                                    :to simple})
                         acc))
                     suggestions
                     replacements)]
    suggestions))