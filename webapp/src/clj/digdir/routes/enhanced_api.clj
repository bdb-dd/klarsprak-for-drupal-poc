(ns digdir.routes.enhanced-api
  "Enhanced API endpoints for klarspråk analysis"
  (:require [compojure.core :refer [defroutes GET POST]]
            [digdir.text-quality :as text-quality]
            [digdir.iso-compliance :as iso]
            [digdir.norwegian-analyzer :as norwegian]
            [digdir.suggestion-engine :as suggestions]
            [digdir.llm-client :as llm]
            [digdir.shared.llm-client :as shared-llm]
            [clojure.tools.logging :as log]))

;; ================================================================================
;; LLM Client Access
;; ================================================================================

;; Use shared LLM client instance from shared namespace
(defn get-llm-client []
  (shared-llm/get-client))

;; ================================================================================
;; Handler Functions
;; ================================================================================

(defn iso-compliance-handler
  "Full ISO 24495-1 compliance analysis"
  [request]
  (let [body (:body request)
        text (get body :text "")
        include-suggestions (get body :include-suggestions false)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [;; Run ISO compliance analysis
              iso-analysis (iso/calculate-iso-compliance text)
              ;; Run Norwegian analysis
              norwegian-analysis (norwegian/analyze-norwegian-text text)
              ;; Generate heuristic suggestions
              heuristic-suggestions (when include-suggestions
                                     (suggestions/generate-suggestions text norwegian-analysis))
              ;; Combine results
              result {:iso-compliance iso-analysis
                      :norwegian-analysis norwegian-analysis
                      :timestamp (System/currentTimeMillis)}
              ;; Add suggestions if requested
              result (if include-suggestions
                      (assoc result :suggestions heuristic-suggestions)
                      result)]
          {:status 200
           :body result})
        (catch Exception e
          (log/error e "Error in ISO compliance analysis")
          {:status 500
           :body {:error "Failed to analyze text"
                  :message (.getMessage e)}})))))

(defn audience-analysis-handler
  "Analyze text appropriateness for target audience"
  [request]
  (let [body (:body request)
        text (get body :text "")
        target-audience (get body :audience :general)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [;; Analyze target adaptation
              adaptation-analysis (iso/analyze-target-adaptation text)
              ;; Calculate readability
              lix-score (norwegian/calculate-lix-score text)
              ;; Determine audience suitability
              suitability (case target-audience
                          :youth (if (< (:lix-score lix-score) 35) :excellent :needs-adjustment)
                          :elderly (if (< (:lix-score lix-score) 40) :good :needs-adjustment)
                          :professional (if (< (:lix-score lix-score) 60) :appropriate :too-complex)
                          :general (if (< (:lix-score lix-score) 45) :good :needs-simplification))]
          {:status 200
           :body {:audience target-audience
                  :suitability suitability
                  :adaptation-score (:score adaptation-analysis)
                  :readability lix-score
                  :issues (:issues adaptation-analysis)
                  :recommendations (case suitability
                                   :needs-adjustment ["Tilpass språket bedre til målgruppen"
                                                     "Forenkle setninger og ordvalg"]
                                   :needs-simplification ["Bruk enklere ord"
                                                         "Kort ned setningene"]
                                   :too-complex ["Reduser fagterminologi"
                                               "Forklar tekniske begreper"]
                                   [])}})
        (catch Exception e
          (log/error e "Error in audience analysis")
          {:status 500
           :body {:error "Failed to analyze audience appropriateness"
                  :message (.getMessage e)}})))))

(defn structure-validation-handler
  "Validate document structure"
  [request]
  (let [body (:body request)
        text (get body :text "")]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [;; Analyze findability
              findability (iso/analyze-findability text)
              ;; Analyze cohesion
              cohesion (iso/analyze-cohesion text)
              ;; Structure suggestions
              structure-suggestions (suggestions/suggest-structure-improvements text)]
          {:status 200
           :body {:structure-score (:score findability)
                  :findability findability
                  :cohesion cohesion
                  :suggestions structure-suggestions
                  :validation {:has-good-structure (>= (:score findability) 70)
                              :has-good-flow (>= (:score cohesion) 60)
                              :needs-headings (some #(= (:type %) :add-headings) 
                                                   structure-suggestions)
                              :needs-lists (some #(= (:type %) :convert-to-list)
                                               structure-suggestions)}}})
        (catch Exception e
          (log/error e "Error in structure validation")
          {:status 500
           :body {:error "Failed to validate structure"
                  :message (.getMessage e)}})))))

(defn ml-suggestions-handler
  "Generate ML-powered improvement suggestions"
  [request]
  (let [body (:body request)
        text (get body :text "")
        suggestion-type (get body :type :general)
        target-audience (get body :audience :general)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (if-not (shared-llm/client-available?)
        {:status 503
         :body {:error "LLM service not configured"}}
        (try
          (let [result (case suggestion-type
                        :passive-to-active
                        (llm/convert-passive-to-active (get-llm-client) text)
                        
                        :simplify
                        (llm/simplify-bureaucratic-text (get-llm-client) text)
                        
                        :adapt-audience
                        (llm/adapt-for-audience (get-llm-client) text target-audience)
                        
                        :summary
                        (llm/create-summary (get-llm-client) text 100)
                        
                        :general
                        (llm/improve-clarity (get-llm-client) text []))]
            {:status 200
             :body {:original text
                    :suggestion result
                    :type suggestion-type
                    :cost-estimate (llm/estimate-cost text :openai)}})
          (catch Exception e
            (log/error e "Error generating ML suggestions")
            {:status 500
             :body {:error "Failed to generate suggestions"
                    :message (.getMessage e)}}))))))

(defn comprehensive-report-handler
  "Generate comprehensive klarspråk report"
  [request]
  (let [body (:body request)
        text (get body :text "")
        include-llm (get body :include-llm false)
        target-audience (get body :audience :general)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [;; Run all analyses
              iso-compliance (iso/calculate-iso-compliance text)
              norwegian-analysis (norwegian/analyze-norwegian-text text)
              heuristic-suggestions (suggestions/generate-suggestions text norwegian-analysis)
              ;; Optional LLM suggestions
              llm-suggestions (when (and include-llm (shared-llm/client-available?))
                               (try
                                 (log/info "Using shared LLM client for comprehensive report")
                                 (let [client (get-llm-client)
                                       text-sample (subs text 0 (min 500 (count text)))]
                                   (log/info "Client type:" (type client))
                                   {:simplified (llm/simplify-bureaucratic-text client text-sample)
                                    :audience-adapted (llm/adapt-for-audience client
                                                                             text-sample
                                                                             target-audience)})
                                 (catch Exception e
                                   (log/error "LLM suggestions failed" e)
                                   (log/error "Exception details:" (.getMessage e))
                                   nil)))
              ;; Calculate overall score
              overall-score (/ (+ (get-in iso-compliance [:overall-score])
                                 (get-in norwegian-analysis [:overall-score]))
                              2)
              ;; Generate report
              report {:summary {:overall-score overall-score
                              :compliance-level (cond
                                                 (>= overall-score 85) :excellent
                                                 (>= overall-score 70) :good
                                                 (>= overall-score 50) :acceptable
                                                 :else :needs-improvement)
                              :total-issues (+ (get-in iso-compliance [:summary :total-issues])
                                             (count (get-in norwegian-analysis [:top-issues])))
                              :word-count (count (clojure.string/split text #"\s+"))
                              :sentence-count (count (clojure.string/split text #"[.!?]+"))}
                     :iso-compliance iso-compliance
                     :norwegian-clarity norwegian-analysis
                     :suggestions {:heuristic heuristic-suggestions
                                  :llm llm-suggestions}
                     :top-priorities (take 5 (sort-by :priority 
                                                     (:suggestions heuristic-suggestions)))
                     :generated-at (java.util.Date.)}]
          {:status 200
           :body report})
        (catch Exception e
          (log/error e "Error generating comprehensive report")
          {:status 500
           :body {:error "Failed to generate report"
                  :message (.getMessage e)}})))))

(defn batch-analysis-handler
  "Analyze multiple texts in batch"
  [request]
  (let [body (:body request)
        texts (get body :texts [])
        analysis-type (get body :analysis-type :basic)]
    (if (empty? texts)
      {:status 400
       :body {:error "At least one text is required"}}
      (if (> (count texts) 10)
        {:status 400
         :body {:error "Maximum 10 texts per batch"}}
        (try
          (let [results (mapv (fn [text]
                               (try
                                 (case analysis-type
                                   :basic
                                   {:text (subs text 0 (min 50 (count text)))
                                    :score (:score (norwegian/calculate-lix-score text))
                                    :status :success}
                                   
                                   :iso
                                   {:text (subs text 0 (min 50 (count text)))
                                    :iso-score (:overall-score (iso/calculate-iso-compliance text))
                                    :status :success}
                                   
                                   :full
                                   {:text (subs text 0 (min 50 (count text)))
                                    :iso-score (:overall-score (iso/calculate-iso-compliance text))
                                    :lix-score (:lix-score (norwegian/calculate-lix-score text))
                                    :status :success})
                                 (catch Exception e
                                   {:text (subs text 0 (min 50 (count text)))
                                    :status :error
                                    :error (.getMessage e)})))
                             texts)]
            {:status 200
             :body {:batch-id (java.util.UUID/randomUUID)
                    :total-texts (count texts)
                    :successful (count (filter #(= (:status %) :success) results))
                    :failed (count (filter #(= (:status %) :error) results))
                    :results results}})
          (catch Exception e
            (log/error e "Error in batch analysis")
            {:status 500
             :body {:error "Failed to process batch"
                    :message (.getMessage e)}}))))))

;; ================================================================================
;; Routes Definition
;; ================================================================================

(defroutes enhanced-routes
  ;; ISO compliance endpoints
  (POST "/api/v1/iso-compliance/check" request
    (iso-compliance-handler request))
  
  ;; Audience analysis
  (POST "/api/v1/audience/analyze" request
    (audience-analysis-handler request))
  
  ;; Structure validation
  (POST "/api/v1/structure/validate" request
    (structure-validation-handler request))
  
  ;; ML-powered suggestions
  (POST "/api/v1/ml/suggest" request
    (ml-suggestions-handler request))
  
  ;; Comprehensive report
  (POST "/api/v1/report/generate" request
    (comprehensive-report-handler request))
  
  ;; Batch processing
  (POST "/api/v1/batch/analyze" request
    (batch-analysis-handler request))
  
  ;; Health check for enhanced features
  (GET "/api/v1/health/enhanced" []
    {:status 200
     :body {:status "healthy"
            :features {:iso-compliance true
                      :norwegian-analysis true
                      :suggestions true
                      :llm-enabled (shared-llm/client-available?)}
            :version "2.0.0"}}))