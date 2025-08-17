(ns digdir.suggestion-engine-test
  (:require [clojure.test :refer :all]
            [digdir.suggestion-engine :as suggestions]
            [digdir.norwegian-analyzer :as norwegian]))

(deftest test-suggest-word-replacements
  (testing "Word replacement suggestions"
    (let [bureaucratic-text "Vi må iverksette tiltak angående virksomhetens implementering."
          english-text "Vi må leverage stakeholder feedback for deadline."]
      
      (testing "Suggests Norwegian bureaucratic replacements"
        (let [result (suggestions/suggest-word-replacements bureaucratic-text)]
          (is (seq result))
          (is (some #(= (:original %) "iverksette") result))
          (is (some #(= (:replacement %) "starte") result))
          (is (every? #(= (:priority %) :high) result))))
      
      (testing "Suggests replacements for English jargon"
        (let [result (suggestions/suggest-word-replacements english-text)]
          (is (some #(= (:original %) "leverage") result))
          (is (some #(= (:original %) "stakeholder") result))
          (is (some #(= (:original %) "feedback") result)))))))

(deftest test-split-long-sentence
  (testing "Long sentence splitting"
    (let [long-sentence "Dette er en veldig lang setning som fortsetter og fortsetter med mange ord og den blir bare lengre og lengre uten noen pauser eller punktum som gjør den vanskelig å lese."
          short-sentence "Dette er kort."]
      
      (testing "Suggests splitting long sentences"
        (let [result (suggestions/split-long-sentence long-sentence)]
          (is (some? result))
          (is (= (:type result) :sentence-split))
          (is (= (:priority result) :high))
          (is (clojure.string/includes? (:replacement result) "."))))
      
      (testing "Does not split short sentences"
        (let [result (suggestions/split-long-sentence short-sentence)]
          (is (nil? result)))))))

(deftest test-suggest-structure-improvements
  (testing "Structure improvement suggestions"
    (let [long-paragraph (str "Dette er et veldig langt avsnitt som bare fortsetter "
                             (apply str (repeat 30 "med mange ord "))
                             "og aldri tar slutt.")
          no-headings (str "Første avsnitt her.\n\n"
                          "Andre avsnitt her.\n\n"
                          "Tredje avsnitt her.\n\n"
                          "Fjerde avsnitt her.")]
      
      (testing "Suggests splitting long paragraphs"
        (let [result (suggestions/suggest-structure-improvements long-paragraph)]
          (is (some #(= (:type %) :paragraph-split) result))))
      
      (testing "Suggests adding headings for long texts"
        (let [result (suggestions/suggest-structure-improvements no-headings)]
          (is (some #(= (:type %) :add-headings) result)))))))

(deftest test-generate-suggestions
  (testing "Comprehensive suggestion generation"
    (let [complex-text "Virksomheten må implementere omfattende retningslinjer angående effektivisering av arbeidsprosessene som fasiliterer optimal ressursutnyttelse."
          analysis-results {:readability {:lix-score 65}}]
      
      (testing "Generates multiple types of suggestions"
        (let [result (suggestions/generate-suggestions complex-text analysis-results)]
          (is (> (get-in result [:summary :total]) 0))
          (is (seq (:suggestions result)))
          (is (contains? (get-in result [:summary :by-type]) :word-replacement))))
      
      (testing "Prioritizes suggestions correctly"
        (let [result (suggestions/generate-suggestions complex-text analysis-results)
              suggestions (:suggestions result)]
          (when (> (count suggestions) 1)
            (let [priorities (map :priority suggestions)]
              (is (= priorities (sort-by #(case % :high 0 :medium 1 :low 2) priorities))))))))))

(deftest test-apply-word-replacements
  (testing "Applying word replacements"
    (let [text "Vi må iverksette tiltak angående virksomheten."
          suggestions [{:type :word-replacement
                       :original "iverksette"
                       :replacement "starte"}
                      {:type :word-replacement
                       :original "angående"
                       :replacement "om"}]]
      
      (testing "Replaces words correctly"
        (let [result (suggestions/apply-word-replacements text suggestions)]
          (is (clojure.string/includes? result "starte"))
          (is (clojure.string/includes? result "om"))
          (is (not (clojure.string/includes? result "iverksette")))
          (is (not (clojure.string/includes? result "angående"))))))))

(deftest test-simplify-text
  (testing "Automatic text simplification"
    (let [complex-text "Vi må iverksette tiltak angående virksomhetens implementering."]
      
      (testing "Simplifies text automatically"
        (let [result (suggestions/simplify-text complex-text)]
          (is (not= (:original result) (:simplified result)))
          (is (> (:changes-made result) 0))
          (is (seq (:suggestions-applied result))))))))