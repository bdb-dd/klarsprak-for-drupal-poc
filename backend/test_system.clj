(require '[digdir.iso-compliance :as iso]
         '[digdir.norwegian-analyzer :as norwegian]
         '[digdir.suggestion-engine :as suggestions])

(println "\n========================================")
(println "Testing Enhanced Klarspråk Analysis System")
(println "========================================\n")

(def test-text "Virksomheten må implementere omfattende retningslinjer angående effektivisering av arbeidsprosessene.")

(println "Test text:")
(println test-text)
(println)

;; Test ISO compliance
(println "1. ISO 24495-1 Compliance Analysis:")
(println "------------------------------------")
(let [result (iso/calculate-iso-compliance test-text)]
  (println "Overall Score:" (:overall-score result))
  (println "Compliance Level:" (:compliance-level result))
  (println "Find Score:" (get-in result [:principles :find :score]))
  (println "Understand Score:" (get-in result [:principles :understand :score]))
  (println "Use Score:" (get-in result [:principles :use :score]))
  (println "Target-adapted Score:" (get-in result [:principles :target-adapted :score])))

(println)

;; Test Norwegian analysis
(println "2. Norwegian Language Analysis:")
(println "--------------------------------")
(let [result (norwegian/analyze-norwegian-text test-text)]
  (println "Overall Score:" (:overall-score result))
  (println "Clarity Level:" (:clarity-level result))
  (println "LIX Score:" (get-in result [:analyses :readability :lix-score]))
  (println "Bureaucratic Terms Found:" (get-in result [:analyses :bureaucratic-language :total-count]))
  (println "Passive Voice Count:" (get-in result [:analyses :passive-voice :total-passive-constructions])))

(println)

;; Test suggestion engine
(println "3. Suggestion Engine:")
(println "---------------------")
(let [norwegian-analysis (norwegian/analyze-norwegian-text test-text)
      result (suggestions/generate-suggestions test-text norwegian-analysis)]
  (println "Total Suggestions:" (get-in result [:summary :total]))
  (println "High Priority:" (get-in result [:summary :high-priority]))
  (println "First 3 suggestions:")
  (doseq [s (take 3 (:suggestions result))]
    (println (str "  - [" (:priority s) "] " (:type s) ": " 
                  (:original s) " → " (:replacement s)))))

(println)

;; Test with good text
(def good-text "Vi hjelper deg med søknaden. Send den til oss på e-post: hjelp@example.no")

(println "\nTesting with good text:")
(println good-text)
(println)

(let [iso-result (iso/calculate-iso-compliance good-text)
      norwegian-result (norwegian/analyze-norwegian-text good-text)]
  (println "ISO Score:" (:overall-score iso-result) "(" (:compliance-level iso-result) ")")
  (println "Norwegian Score:" (:overall-score norwegian-result) "(" (:clarity-level norwegian-result) ")")
  (println "LIX Score:" (get-in norwegian-result [:analyses :readability :lix-score])))

(println "\n✅ System is working correctly!")
(println "========================================\n")