(ns digdir.iso-compliance-test
  (:require [clojure.test :refer :all]
            [digdir.iso-compliance :as iso]))

(deftest test-analyze-findability
  (testing "Findability analysis"
    (let [good-text "# Overskrift\n\nDette er første avsnitt.\n\n## Underoverskrift\n\n- Punkt 1\n- Punkt 2\n\nKonklusjon her."
          poor-text "Dette er en lang tekst uten struktur som bare fortsetter og fortsetter uten noen form for organisering eller overskrifter som gjør det vanskelig å finne informasjon."]
      
      (testing "Well-structured text scores high"
        (let [result (iso/analyze-findability good-text)]
          (is (> (:score result) 70))
          (is (true? (get-in result [:metrics :has-lists])))
          (is (> (get-in result [:metrics :heading-ratio]) 0.2))))
      
      (testing "Poorly structured text scores low"
        (let [result (iso/analyze-findability poor-text)]
          (is (< (:score result) 50))
          (is (false? (get-in result [:metrics :has-lists])))
          (is (seq (:issues result))))))))

(deftest test-analyze-understandability
  (testing "Understandability analysis"
    (let [simple-text "Dette er en enkel tekst. Den har korte setninger. Ordene er lette å forstå."
          complex-text "Implementeringen av den komprehensive metodologien fasiliterer optimal systematisering av virksomhetens strategiske synergieffekter."]
      
      (testing "Simple text scores high"
        (let [result (iso/analyze-understandability simple-text)]
          (is (> (:score result) 70))
          (is (< (get-in result [:metrics :avg-sentence-length]) 15))
          (is (< (get-in result [:metrics :complex-word-ratio]) 0.2))))
      
      (testing "Complex text scores low"
        (let [result (iso/analyze-understandability complex-text)]
          (is (< (:score result) 50))
          (is (> (get-in result [:metrics :complex-word-ratio]) 0.3))
          (is (seq (:issues result))))))))

(deftest test-analyze-usability
  (testing "Usability analysis"
    (let [actionable-text "1. Klikk på lenken\n2. Fyll ut skjemaet\n3. Send inn før fristen 1. mai\n\nKontakt oss på telefon 12345678."
          vague-text "Informasjon om prosessen finnes tilgjengelig ved behov."]
      
      (testing "Actionable text scores high"
        (let [result (iso/analyze-usability actionable-text)]
          (is (> (:score result) 70))
          (is (true? (get-in result [:metrics :has-numbered-steps])))
          (is (true? (get-in result [:metrics :has-contact-info])))
          (is (> (get-in result [:metrics :action-word-count]) 2))))
      
      (testing "Vague text scores low"
        (let [result (iso/analyze-usability vague-text)]
          (is (< (:score result) 60))
          (is (< (get-in result [:metrics :action-word-count]) 2))
          (is (seq (:issues result))))))))

(deftest test-analyze-target-adaptation
  (testing "Target adaptation analysis"
    (let [consistent-informal "Du kan sende søknaden din på nettet. Vi svarer deg innen tre dager."
          mixed-style "Du kan sende søknaden. Virksomheten vil deretter foreta en vurdering."
          jargon-heavy "Virksomhetens implementering av strategiske synergier optimaliserer effektiviteten."]
      
      (testing "Consistent informal style scores well"
        (let [result (iso/analyze-target-adaptation consistent-informal)]
          (is (> (:score result) 60))
          (is (false? (get-in result [:metrics :mixed-style])))))
      
      (testing "Mixed style is detected"
        (let [result (iso/analyze-target-adaptation mixed-style)]
          (is (true? (get-in result [:metrics :mixed-style])))
          (is (some #(clojure.string/includes? % "Inconsistent") (:issues result)))))
      
      (testing "Jargon-heavy text scores low"
        (let [result (iso/analyze-target-adaptation jargon-heavy)]
          (is (< (:score result) 60))
          (is (> (get-in result [:metrics :jargon-count]) 2)))))))

(deftest test-calculate-iso-compliance
  (testing "Overall ISO compliance calculation"
    (let [good-text "# Søknad om støtte\n\nDu kan søke om støtte til prosjektet ditt.\n\n## Slik søker du\n\n1. Logg inn med BankID\n2. Fyll ut skjemaet\n3. Send inn søknaden\n\nVi behandler søknaden innen 14 dager.\n\nKontakt: post@example.no"
          poor-text "Implementeringen av virksomhetens strategiske parametere."]
      
      (testing "Good text achieves high compliance"
        (let [result (iso/calculate-iso-compliance good-text)]
          (is (> (:overall-score result) 60))
          (is (contains? #{:good :acceptable :excellent} (:compliance-level result)))))
      
      (testing "Poor text has low compliance"
        (let [result (iso/calculate-iso-compliance poor-text)]
          (is (< (:overall-score result) 50))
          (is (= :needs-improvement (:compliance-level result)))
          (is (> (get-in result [:summary :total-issues]) 0))))
      
      (testing "All four principles are evaluated"
        (let [result (iso/calculate-iso-compliance good-text)]
          (is (contains? (:principles result) :find))
          (is (contains? (:principles result) :understand))
          (is (contains? (:principles result) :use))
          (is (contains? (:principles result) :target-adapted)))))))