(ns digdir.routes.llm-api
  "API endpoints for LLM-powered text improvements"
  (:require [compojure.core :refer [defroutes POST GET]]
            [digdir.llm-modules.orchestrator :as orchestrator]
            [digdir.llm-modules.core :as core]
            [digdir.llm-client :as llm]
            [digdir.iso-compliance :as iso]
            [clojure.tools.logging :as log]
            [environ.core :refer [env]]))

;; ================================================================================
;; LLM Client Initialization
;; ================================================================================

(defonce llm-client
  (delay
    (let [client (llm/create-multi-provider-client
                  (env :openai-api-key)
                  (env :anthropic-api-key))]
      (when client
        (orchestrator/initialize-all-modules! client))
      client)))

;; ================================================================================
;; Handler Functions
;; ================================================================================

(defn quick-improve-handler
  "Quick improvement focusing on critical issues"
  [request]
  (let [body (:body request)
        text (get body :text "")]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (if-not @llm-client
        {:status 503
         :body {:error "LLM service not configured"}}
        (try
          (let [start-time (System/currentTimeMillis)
                improved (orchestrator/quick-improve text @llm-client)
                validation (orchestrator/validate-improvement text improved)
                execution-time (- (System/currentTimeMillis) start-time)]
            {:status 200
             :body {:original text
                    :improved improved
                    :validation validation
                    :execution-time-ms execution-time
                    :improvement-type "quick"}})
          (catch Exception e
            (log/error e "Error in quick improve")
            {:status 500
             :body {:error "Failed to improve text"
                    :message (.getMessage e)}}))))))

(defn comprehensive-improve-handler
  "Comprehensive improvement using all relevant modules"
  [request]
  (let [body (:body request)
        text (get body :text "")
        target-audience (get body :audience nil)
        preserve-formality (get body :preserve-formality false)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (if-not @llm-client
        {:status 503
         :body {:error "LLM service not configured"}}
        (try
          (let [start-time (System/currentTimeMillis)
                improved (orchestrator/comprehensive-improve 
                         text @llm-client
                         :target-audience target-audience
                         :preserve-formality preserve-formality)
                validation (orchestrator/validate-improvement text improved)
                execution-time (- (System/currentTimeMillis) start-time)]
            {:status 200
             :body {:original text
                    :improved improved
                    :validation validation
                    :execution-time-ms execution-time
                    :improvement-type "comprehensive"
                    :target-audience target-audience}})
          (catch Exception e
            (log/error e "Error in comprehensive improve")
            {:status 500
             :body {:error "Failed to improve text"
                    :message (.getMessage e)}}))))))

(defn targeted-improve-handler
  "Improve specific aspect of text"
  [request]
  (let [body (:body request)
        text (get body :text "")
        aspect (keyword (get body :aspect "understanding"))
        target-audience (get body :audience nil)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (if-not @llm-client
        {:status 503
         :body {:error "LLM service not configured"}}
        (try
          (let [improved (orchestrator/targeted-improve text @llm-client aspect 
                                                       :target-audience target-audience)
                validation (orchestrator/validate-improvement text improved)]
            {:status 200
             :body {:original text
                    :improved improved
                    :validation validation
                    :aspect aspect
                    :audience target-audience}})
          (catch Exception e
            (log/error e "Error in targeted improve")
            {:status 500
             :body {:error "Failed to improve text"
                    :message (.getMessage e)}}))))))

(defn progressive-improve-handler
  "Progressively improve text until target score reached"
  [request]
  (let [body (:body request)
        text (get body :text "")
        target-score (get body :target-score 80)
        min-improvement (get body :min-improvement 5)]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (if-not @llm-client
        {:status 503
         :body {:error "LLM service not configured"}}
        (try
          (let [result (orchestrator/progressive-improvement
                       text @llm-client
                       :target-score target-score
                       :min-improvement min-improvement)]
            {:status 200
             :body result})
          (catch Exception e
            (log/error e "Error in progressive improve")
            {:status 500
             :body {:error "Failed to improve text"
                    :message (.getMessage e)}}))))))

(defn get-recommendations-handler
  "Get improvement recommendations for text"
  [request]
  (let [body (:body request)
        text (get body :text "")]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [recommendations (orchestrator/get-improvement-recommendations text)]
          {:status 200
           :body recommendations})
        (catch Exception e
          (log/error e "Error getting recommendations")
          {:status 500
           :body {:error "Failed to get recommendations"
                  :message (.getMessage e)}})))))

(defn apply-module-handler
  "Apply specific LLM module to text"
  [request]
  (let [body (:body request)
        text (get body :text "")
        module-id (keyword (get body :module-id ""))
        options (get body :options {})]
    (if (or (empty? text) (empty? module-id))
      {:status 400
       :body {:error "Text and module-id are required"}}
      (if-not @llm-client
        {:status 503
         :body {:error "LLM service not configured"}}
        (if-let [module (core/get-module module-id)]
          (try
            (let [improved (core/improve-with-cache module text nil options)
                  validation (core/validate module text improved)
                  impact (core/measure-impact module text improved)]
              {:status 200
               :body {:original text
                      :improved improved
                      :validation validation
                      :impact impact
                      :module-id module-id}})
            (catch Exception e
              (log/error e "Error applying module" module-id)
              {:status 500
               :body {:error "Failed to apply module"
                      :message (.getMessage e)}}))
          {:status 404
           :body {:error "Module not found"
                  :available-modules (core/list-modules)}})))))

(defn batch-improve-handler
  "Process multiple texts with improvement strategy"
  [request]
  (let [body (:body request)
        texts (get body :texts [])
        strategy (keyword (get body :strategy :quick))
        options (get body :options {})]
    (if (empty? texts)
      {:status 400
       :body {:error "At least one text is required"}}
      (if (> (count texts) 10)
        {:status 400
         :body {:error "Maximum 10 texts per batch"}}
        (if-not @llm-client
          {:status 503
           :body {:error "LLM service not configured"}}
          (try
            (let [results (orchestrator/batch-improve texts @llm-client strategy options)]
              {:status 200
               :body {:batch-id (java.util.UUID/randomUUID)
                      :strategy strategy
                      :total-texts (count texts)
                      :results results}})
            (catch Exception e
              (log/error e "Error in batch improve")
              {:status 500
               :body {:error "Failed to process batch"
                      :message (.getMessage e)}})))))))

(defn list-modules-handler
  "List all available LLM improvement modules"
  [request]
  {:status 200
   :body {:modules (core/list-modules)
          :categories {:understand [:sentence-simplification 
                                   :technical-term-explanation
                                   :concept-clarification
                                   :context-addition
                                   :readability-optimization]
                      :use [:instruction-clarification
                           :process-visualization
                           :cta-enhancement
                           :form-assistance
                           :contact-optimizer
                           :action-planning]
                      :target [:youth-adaptation
                              :senior-adaptation
                              :new-speakers-adaptation
                              :professional-adaptation
                              :parent-adaptation]
                      :cross-cutting [:bureaucratic-converter
                                    :passive-to-active
                                    :gender-neutral
                                    :cultural-sensitivity
                                    :legal-compliance
                                    :summarization]}
          :total (count (core/list-modules))}})

(defn module-stats-handler
  "Get performance statistics for modules"
  [request]
  (let [module-id (keyword (get-in request [:params :module-id]))]
    (if module-id
      (if-let [stats (core/get-module-stats module-id)]
        {:status 200
         :body stats}
        {:status 404
         :body {:error "No statistics available for module"}})
      {:status 200
       :body {:modules (map (fn [id]
                            (merge {:module-id id}
                                  (core/get-module-stats id)))
                           (core/list-modules))}})))

;; ================================================================================
;; Routes Definition
;; ================================================================================

(defroutes llm-routes
  ;; Quick improvements
  (POST "/api/v2/improve/quick" request
    (quick-improve-handler request))
  
  ;; Comprehensive improvements
  (POST "/api/v2/improve/comprehensive" request
    (comprehensive-improve-handler request))
  
  ;; Targeted improvements
  (POST "/api/v2/improve/targeted" request
    (targeted-improve-handler request))
  
  ;; Progressive improvements
  (POST "/api/v2/improve/progressive" request
    (progressive-improve-handler request))
  
  ;; Get recommendations
  (POST "/api/v2/recommendations" request
    (get-recommendations-handler request))
  
  ;; Apply specific module
  (POST "/api/v2/module/apply" request
    (apply-module-handler request))
  
  ;; Batch processing
  (POST "/api/v2/batch/improve" request
    (batch-improve-handler request))
  
  ;; List available modules
  (GET "/api/v2/modules" request
    (list-modules-handler request))
  
  ;; Module performance statistics
  (GET "/api/v2/modules/stats" request
    (module-stats-handler request))
  
  (GET "/api/v2/modules/:module-id/stats" request
    (module-stats-handler request))
  
  ;; Health check
  (GET "/api/v2/health" []
    {:status 200
     :body {:status "healthy"
            :llm-enabled (boolean @llm-client)
            :modules-loaded (count (core/list-modules))
            :version "2.0.0"}}))