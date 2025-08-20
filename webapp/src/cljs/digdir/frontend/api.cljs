(ns digdir.frontend.api
  "HTTP client integration with backend Plain Language API"
  (:require [cljs-http.client :as http]
            [cljs.core.async :refer [<!]]
            [cognitect.transit :as transit]
            [clojure.string :as str])
  (:require-macros [cljs.core.async.macros :refer [go]]))

;; ================================================================================
;; Configuration
;; ================================================================================

(def default-backend-url 
  "Use relative URLs so they work in both dev and production"
  "")

(def request-timeout 90000) ; 90 seconds

;; ================================================================================
;; HTTP Utilities
;; ================================================================================

(defn make-request
  "Make HTTP request with common configuration"
  [method url body]
  (let [config {:timeout request-timeout
                :headers {"Content-Type" "application/json"
                          "Accept" "application/json"}
                :with-credentials false}
        config (if body 
                 (assoc config :json-params body)
                 config)]
    (case method
      :get (http/get url config)
      :post (http/post url config)
      :put (http/put url config)
      :delete (http/delete url config))))

(defn extract-response
  "Extract response data or error from HTTP response"
  [response]
  (if (:success response)
    {:success true 
     :data (:body response)}
    {:success false 
     :error (or (get-in response [:body :error])
                (get-in response [:body :message])
                (:error-text response)
                "Unknown error occurred")}))

;; ================================================================================
;; Basic API Endpoints
;; ================================================================================

(defn basic-analysis
  "Perform basic plain language analysis"
  [text & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/plain-language/analyze")
                                      {:text text :language "no"}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn readability-score
  "Get readability score for text"
  [text & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/readability/score")
                                      {:text text}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn get-suggestions
  "Get improvement suggestions for text"
  [text settings & {:keys [backend-url] :or {backend-url (or (:backend-url settings) default-backend-url)}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/suggestions")
                                      {:text text}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

;; ================================================================================
;; Enhanced API Endpoints (v1)
;; ================================================================================

(defn iso-analysis
  "Perform ISO 24495-1 compliance analysis"
  [text audience & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v1/iso-compliance/check")
                                      {:text text 
                                       :include-suggestions true
                                       :audience audience}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn audience-analysis
  "Analyze text appropriateness for target audience"
  [text audience & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v1/audience/analyze")
                                      {:text text :audience audience}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn structure-validation
  "Validate document structure"
  [text & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v1/structure/validate")
                                      {:text text}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn ml-suggestions
  "Generate ML-powered improvement suggestions"
  [text suggestion-type audience & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v1/ml/suggest")
                                      {:text text 
                                       :type suggestion-type
                                       :audience audience}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn comprehensive-analysis
  "Generate comprehensive klarspråk report"
  [text settings & {:keys [backend-url] :or {backend-url (or (:backend-url settings) default-backend-url)}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v1/report/generate")
                                      {:text text
                                       :include-llm (:include-llm? settings false)
                                       :audience (:target-audience settings :general)}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

;; ================================================================================
;; LLM API Endpoints (v2)
;; ================================================================================

(defn quick-improve
  "Quick improvement focusing on critical issues"
  [text & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v2/improve/quick")
                                      {:text text}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn comprehensive-improve
  "Comprehensive improvement using all relevant modules"
  [text audience preserve-formality & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v2/improve/comprehensive")
                                      {:text text
                                       :audience audience
                                       :preserve-formality preserve-formality}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn targeted-improve
  "Improve specific aspect of text"
  [text aspect & {:keys [audience backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [payload (cond-> {:text text :aspect (name aspect)}
                      audience (assoc :audience (name audience)))
            response (<! (make-request :post
                                      (str backend-url "/api/v2/improve/targeted")
                                      payload))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn progressive-improve
  "Progressively improve text until target score reached"
  [text target-score min-improvement & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v2/improve/progressive")
                                      {:text text
                                       :target-score target-score
                                       :min-improvement min-improvement}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn get-improvement-recommendations
  "Get improvement recommendations for text"
  [text & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v2/recommendations")
                                      {:text text}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn apply-module
  "Apply specific LLM module to text"
  [text module-id options & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v2/module/apply")
                                      {:text text
                                       :module-id (name module-id)
                                       :options options}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn list-modules
  "List all available LLM improvement modules"
  [& {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :get
                                      (str backend-url "/api/v2/modules")
                                      nil))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

;; ================================================================================
;; Batch Operations
;; ================================================================================

(defn batch-analyze
  "Analyze multiple texts in batch"
  [texts analysis-type & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v1/batch/analyze")
                                      {:texts texts :analysis-type analysis-type}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

(defn batch-improve
  "Process multiple texts with improvement strategy"
  [texts strategy options & {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :post
                                      (str backend-url "/api/v2/batch/improve")
                                      {:texts texts 
                                       :strategy strategy
                                       :options options}))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

;; ================================================================================
;; Health Checks
;; ================================================================================

(defn health-check
  "Check backend service health"
  [& {:keys [backend-url] :or {backend-url default-backend-url}}]
  (go
    (try
      (let [response (<! (make-request :get
                                      (str backend-url "/api/v2/health")
                                      nil))]
        (extract-response response))
      (catch :default e
        {:success false :error (str "Network error: " (.-message e))}))))

;; ================================================================================
;; Suggestion Application
;; ================================================================================

(defn apply-suggestion
  "Apply a suggestion to improve text"
  [text suggestion settings]
  (let [backend-url (or (:backend-url settings) default-backend-url)]
    (go
      (try
        ;; For now, we'll use the ML suggestions endpoint
        ;; In a real implementation, this would be more sophisticated
        (let [response (<! (ml-suggestions text :general (:target-audience settings) 
                                          :backend-url backend-url))]
          (if (:success response)
            {:success true 
             :data {:improved-text (get-in response [:data :suggestion])}}
            response))
        (catch :default e
          {:success false :error (str "Network error: " (.-message e))})))))