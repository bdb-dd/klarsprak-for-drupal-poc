(ns digdir.norwegian-analyzer-test
  (:require [clojure.test :refer :all]
            [digdir.norwegian-analyzer :as norwegian]))

(deftest test-detect-bureaucratic-language
  (testing "Bureaucratic language detection"
    (let [bureaucratic-text "Vi må iverksette tiltak angående virksomhetens implementering."
          simple-text "Vi må starte tiltak om bedriftens gjennomføring."]
      
      (testing "Detects bureaucratic terms"
        (let [result (norwegian/detect-bureaucratic-language bureaucratic-text)]
          (is (> (:total-count result) 2))
          (is (contains? (:found-terms result) "iverksette"))
          (is (contains? (:found-terms result) "angående"))
          (is (< (:score result) 90))))
      
      (testing "Simple text scores high"
        (let [result (norwegian/detect-bureaucratic-language simple-text)]
          (is (= (:total-count result) 0))
          (is (= (:severity result) :none))
          (is (= (:score result) 100)))))))

(deftest test-detect-passive-voice
  (testing "Passive voice detection"
    (let [passive-text "Søknaden behandles av saksbehandler. Vedtak blir fattet senere."
          active-text "Saksbehandler behandler søknaden. Vi fatter vedtak senere."]
      
      (testing "Detects passive constructions"
        (let [result (norwegian/detect-passive-voice passive-text)]
          (is (> (:total-passive-constructions result) 0))
          (is (> (:s-passive-count result) 0))
          (is (> (:bli-passive-count result) 0))
          (is (< (:score result) 100))))
      
      (testing "Active voice scores high"
        (let [result (norwegian/detect-passive-voice active-text)]
          (is (= (:total-passive-constructions result) 0))
          (is (= (:severity result) :none))
          (is (= (:score result) 100)))))))

(deftest test-analyze-compound-words
  (testing "Compound word analysis"
    (let [complex-compounds "Arbeidsmiljølovgivningen og personopplysningsbeskyttelsesforordningen gjelder."
          simple-text "Loven om arbeidsmiljø og regler for personvern gjelder."]
      
      (testing "Detects complex compounds"
        (let [result (norwegian/analyze-compound-words complex-compounds)]
          (is (> (:total-long-words result) 0))
          (is (seq (:complex-compounds result)))
          (is (< (:score result) 100))))
      
      (testing "Simple text scores well"
        (let [result (norwegian/analyze-compound-words simple-text)]
          (is (= (:severity result) :none))
          (is (>= (:score result) 95)))))))

(deftest test-detect-nominalization
  (testing "Nominalization detection"
    (let [nominalized-text "Implementeringen av beslutningen krever evaluering og optimalisering."
          verb-text "Vi implementerer beslutningen og må evaluere og optimalisere."]
      
      (testing "Detects nominalizations"
        (let [result (norwegian/detect-nominalization nominalized-text)]
          (is (> (:nominalization-count result) 2))
          (is (seq (:examples result)))
          (is (< (:score result) 100))))
      
      (testing "Verb-focused text scores better"
        (let [result (norwegian/detect-nominalization verb-text)]
          (is (< (:nominalization-count result) 2))
          (is (> (:score result) 90)))))))

(deftest test-calculate-lix-score
  (testing "LIX score calculation"
    (let [simple-text "Dette er lett å lese. Korte ord. Enkle setninger."
          complex-text "Implementeringen av de komprehensive retningslinjene nødvendiggjør omfattende koordinering mellom departementer."]
      
      (testing "Simple text has low LIX"
        (let [result (norwegian/calculate-lix-score simple-text)]
          (is (< (:lix-score result) 40))
          (is (= (:difficulty-level result) "Lett (ungdomsbøker)"))
          (is (true? (:recommended-for-public result)))
          (is (> (:score result) 60))))
      
      (testing "Complex text has high LIX"
        (let [result (norwegian/calculate-lix-score complex-text)]
          (is (> (:lix-score result) 50))
          (is (false? (:recommended-for-public result)))
          (is (< (:score result) 50)))))))

(deftest test-analyze-norwegian-text
  (testing "Comprehensive Norwegian analysis"
    (let [good-text "Vi hjelper deg med søknaden. Send den til oss på e-post."
          poor-text "Virksomheten må implementere retningslinjene angående effektivisering."]
      
      (testing "Good Norwegian text scores high"
        (let [result (norwegian/analyze-norwegian-text good-text)]
          (is (> (:overall-score result) 70))
          (is (contains? #{:excellent :good} (:clarity-level result)))
          (is (< (count (:recommendations result)) 2))))
      
      (testing "Poor Norwegian text scores low"
        (let [result (norwegian/analyze-norwegian-text poor-text)]
          (is (< (:overall-score result) 70))
          (is (seq (:recommendations result)))
          (is (seq (:top-issues result)))))
      
      (testing "All analyses are included"
        (let [result (norwegian/analyze-norwegian-text good-text)
              analyses (:analyses result)]
          (is (contains? analyses :bureaucratic-language))
          (is (contains? analyses :passive-voice))
          (is (contains? analyses :compound-words))
          (is (contains? analyses :nominalizations))
          (is (contains? analyses :sentence-structure))
          (is (contains? analyses :readability)))))))