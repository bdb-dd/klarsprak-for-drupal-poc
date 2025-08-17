(ns digdir.llm-modules.core
  "Core infrastructure for LLM improvement modules"
  (:require [digdir.llm-client :as llm]
            [digdir.iso-compliance :as iso]
            [digdir.norwegian-analyzer :as norwegian]
            [clojure.string :as str]
            [clojure.tools.logging :as log]))

;; ================================================================================
;; Protocol Definition
;; ================================================================================

(defprotocol ImprovementModule
  "Protocol for text improvement modules"
  (improve [this text context options]
    "Improve text according to module's purpose")
  (validate [this original improved]
    "Validate that improvement maintains meaning")
  (measure-impact [this original improved]
    "Measure the improvement's impact on metrics"))

;; ================================================================================
;; Base Module Implementation
;; ================================================================================

(defrecord BaseModule [name description prompt-template llm-client]
  ImprovementModule
  
  (improve [this text context options]
    (let [prompt (str/replace prompt-template "{text}" text)
          prompt (if context
                  (str/replace prompt "{context}" context)
                  prompt)
          ;; Add any additional options to prompt
          prompt (reduce-kv (fn [p k v]
                             (str/replace p (str "{" (name k) "}") (str v)))
                           prompt
                           options)]
      (try
        (llm/generate-suggestion llm-client prompt "Improve according to klarspråk principles")
        (catch Exception e
          (log/error e "Failed to generate improvement" name)
          nil))))
  
  (validate [this original improved]
    ;; Basic validation - ensure key information is preserved
    (let [original-words (set (str/split (str/lower-case original) #"\s+"))
          improved-words (set (str/split (str/lower-case improved) #"\s+"))
          ;; Check for critical information preservation
          numbers-preserved? (= (set (re-seq #"\d+" original))
                               (set (re-seq #"\d+" improved)))
          ;; Check that we haven't lost too much content
          content-preserved? (> (/ (count improved-words) 
                                  (max 1 (count original-words))) 
                               0.5)]
      {:valid? (and numbers-preserved? content-preserved?)
       :numbers-preserved? numbers-preserved?
       :content-preserved? content-preserved?
       :word-reduction (- (count original-words) (count improved-words))}))
  
  (measure-impact [this original improved]
    ;; Measure improvement using ISO metrics
    (let [original-iso (iso/calculate-iso-compliance original)
          improved-iso (iso/calculate-iso-compliance improved)
          original-lix (:lix-score (norwegian/calculate-lix-score original))
          improved-lix (:lix-score (norwegian/calculate-lix-score improved))]
      {:iso-improvement (- (:overall-score improved-iso) 
                          (:overall-score original-iso))
       :lix-improvement (- original-lix improved-lix)
       :original-scores {:iso (:overall-score original-iso)
                        :lix original-lix}
       :improved-scores {:iso (:overall-score improved-iso)
                        :lix improved-lix}
       :success? (or (> (:overall-score improved-iso) 
                       (:overall-score original-iso))
                    (< improved-lix original-lix))})))

;; ================================================================================
;; Module Factory
;; ================================================================================

(defn create-module
  "Create an improvement module with given configuration"
  [name description prompt-template llm-client]
  (->BaseModule name description prompt-template llm-client))

;; ================================================================================
;; Module Registry
;; ================================================================================

(def module-registry (atom {}))

(defn register-module!
  "Register a module in the global registry"
  [module-id module]
  (swap! module-registry assoc module-id module)
  module)

(defn get-module
  "Get a module from the registry"
  [module-id]
  (get @module-registry module-id))

(defn list-modules
  "List all available modules"
  []
  (keys @module-registry))

;; ================================================================================
;; Batch Processing
;; ================================================================================

(defn apply-module-to-texts
  "Apply a module to multiple texts"
  [module texts options]
  (mapv (fn [text]
         (let [improved (improve module text nil options)
               validation (when improved 
                           (validate module text improved))
               impact (when improved
                       (measure-impact module text improved))]
           {:original text
            :improved improved
            :validation validation
            :impact impact
            :success? (and improved
                          (:valid? validation)
                          (:success? impact))}))
       texts))

;; ================================================================================
;; Module Chain
;; ================================================================================

(defn create-module-chain
  "Create a chain of modules to apply in sequence"
  [module-ids]
  (let [modules (map get-module module-ids)]
    (fn [text options]
      (reduce (fn [current-text module]
               (if module
                 (or (improve module current-text nil options)
                     current-text)
                 current-text))
             text
             modules))))

;; ================================================================================
;; Smart Module Selection
;; ================================================================================

(defn select-modules-for-text
  "Intelligently select which modules to apply based on text analysis"
  [text]
  (let [iso-analysis (iso/calculate-iso-compliance text)
        norwegian-analysis (norwegian/analyze-norwegian-text text)
        selected-modules (atom [])]
    
    ;; Check findability issues
    (when (< (get-in iso-analysis [:principles :find :score]) 60)
      (swap! selected-modules conj :heading-generation))
    
    ;; Check understanding issues
    (when (< (get-in iso-analysis [:principles :understand :score]) 60)
      (swap! selected-modules conj :sentence-simplification)
      (when (> (get-in norwegian-analysis [:analyses :readability :lix-score]) 50)
        (swap! selected-modules conj :technical-term-explanation)))
    
    ;; Check usability issues
    (when (< (get-in iso-analysis [:principles :use :score]) 60)
      (swap! selected-modules conj :instruction-clarification))
    
    ;; Check bureaucratic language
    (when (> (get-in norwegian-analysis [:analyses :bureaucratic-language :total-count]) 3)
      (swap! selected-modules conj :bureaucratic-converter))
    
    @selected-modules))

;; ================================================================================
;; Performance Monitoring
;; ================================================================================

(def module-metrics (atom {}))

(defn track-module-performance!
  "Track performance metrics for a module"
  [module-id execution-time success? improvement-score]
  (swap! module-metrics update module-id
         (fn [metrics]
           (let [m (or metrics {:total-runs 0
                               :successful-runs 0
                               :total-time 0
                               :total-improvement 0})]
             (-> m
                 (update :total-runs inc)
                 (update :successful-runs #(if success? (inc %) %))
                 (update :total-time + execution-time)
                 (update :total-improvement + (or improvement-score 0)))))))

(defn get-module-stats
  "Get performance statistics for a module"
  [module-id]
  (when-let [metrics (get @module-metrics module-id)]
    (let [total-runs (:total-runs metrics)]
      (when (> total-runs 0)
        {:module-id module-id
         :total-runs total-runs
         :success-rate (/ (:successful-runs metrics) total-runs)
         :avg-execution-time (/ (:total-time metrics) total-runs)
         :avg-improvement (/ (:total-improvement metrics) total-runs)}))))

;; ================================================================================
;; Caching Layer
;; ================================================================================

(def improvement-cache (atom {}))

(defn cache-key
  "Generate cache key for text and module"
  [module-id text options]
  (str module-id "-" (hash [text options])))

(defn get-cached-improvement
  "Get cached improvement if available"
  [module-id text options]
  (get @improvement-cache (cache-key module-id text options)))

(defn cache-improvement!
  "Cache an improvement result"
  [module-id text options result]
  (swap! improvement-cache assoc 
         (cache-key module-id text options) 
         {:result result
          :timestamp (System/currentTimeMillis)})
  result)

(defn improve-with-cache
  "Improve text with caching"
  [module text context options]
  (let [module-id (:name module)
        cached (get-cached-improvement module-id text options)]
    (if (and cached 
            (< (- (System/currentTimeMillis) (:timestamp cached)) 
               (* 1000 60 60))) ; 1 hour cache
      (:result cached)
      (let [start-time (System/currentTimeMillis)
            result (improve module text context options)
            execution-time (- (System/currentTimeMillis) start-time)
            validation (when result (validate module text result))
            impact (when result (measure-impact module text result))]
        (track-module-performance! module-id execution-time 
                                  (and result (:valid? validation))
                                  (get-in impact [:iso-improvement]))
        (when result
          (cache-improvement! module-id text options result))
        result))))