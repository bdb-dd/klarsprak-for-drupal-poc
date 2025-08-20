(ns digdir.llm-modules.orchestrator
  "Orchestrator for intelligent LLM module selection and application"
  (:require [digdir.llm-modules.core :as core]
            [digdir.llm-modules.understand :as understand]
            [digdir.llm-modules.use :as use]
            [digdir.llm-modules.target-adapted :as target]
            [digdir.llm-modules.cross-cutting :as cross]
            [digdir.iso-compliance :as iso]
            [digdir.norwegian-analyzer :as norwegian]
            [digdir.llm-client :as llm]
            [clojure.tools.logging :as log]))

;; ================================================================================
;; Module Registration
;; ================================================================================

(defn initialize-all-modules!
  "Initialize and register all LLM modules"
  [llm-client]
  (log/info "Initializing LLM improvement modules...")
  
  ;; Register all module categories
  (understand/register-understanding-modules! llm-client)
  (use/register-use-modules! llm-client)
  (target/register-target-modules! llm-client)
  (cross/register-cross-cutting-modules! llm-client)
  
  (log/info "Registered" (count (core/list-modules)) "LLM modules")
  (core/list-modules))

;; ================================================================================
;; Intelligent Module Selection
;; ================================================================================

(defn analyze-text-needs
  "Comprehensively analyze text to determine improvement needs"
  [text]
  (let [iso-analysis (iso/calculate-iso-compliance text)
        norwegian-analysis (norwegian/analyze-norwegian-text text)
        needs {:iso-scores (-> iso-analysis :principles)
               :norwegian-issues (-> norwegian-analysis :analyses)
               :overall-iso-score (:overall-score iso-analysis)
               :overall-norwegian-score (:overall-score norwegian-analysis)
               :critical-issues []}]
    
    ;; Identify critical issues
    (cond-> needs
      (< (get-in needs [:iso-scores :find :score]) 50)
      (update :critical-issues conj :poor-findability)
      
      (< (get-in needs [:iso-scores :understand :score]) 50)
      (update :critical-issues conj :poor-understanding)
      
      (< (get-in needs [:iso-scores :use :score]) 50)
      (update :critical-issues conj :poor-usability)
      
      (< (get-in needs [:iso-scores :target-adapted :score]) 50)
      (update :critical-issues conj :poor-adaptation)
      
      (> (get-in needs [:norwegian-issues :bureaucratic-language :total-count]) 5)
      (update :critical-issues conj :bureaucratic-language)
      
      (> (get-in needs [:norwegian-issues :passive-voice :total-passive-constructions]) 3)
      (update :critical-issues conj :excessive-passive)
      
      (> (get-in needs [:norwegian-issues :readability :lix-score]) 50)
      (update :critical-issues conj :high-complexity))))

(defn select-improvement-modules
  "Select appropriate modules based on text analysis"
  [text-needs & {:keys [max-modules priority-only target-audience]
                 :or {max-modules 5 priority-only false}}]
  (let [critical-issues (:critical-issues text-needs)
        selected-modules (atom [])]
    
    ;; Always apply bureaucratic converter if needed
    (when (some #{:bureaucratic-language} critical-issues)
      (swap! selected-modules conj :bureaucratic-converter))
    
    ;; Understanding improvements
    (when (some #{:poor-understanding :high-complexity} critical-issues)
      (swap! selected-modules conj :sentence-simplification)
      (when-not priority-only
        (swap! selected-modules conj :technical-term-explanation)))
    
    ;; Usability improvements
    (when (some #{:poor-usability} critical-issues)
      (swap! selected-modules conj :instruction-clarification)
      (when-not priority-only
        (swap! selected-modules conj :process-visualization)))
    
    ;; Passive voice conversion
    (when (some #{:excessive-passive} critical-issues)
      (swap! selected-modules conj :passive-to-active))
    
    ;; Target audience adaptation
    (when target-audience
      (swap! selected-modules conj (keyword (str (name target-audience) "-adaptation"))))
    
    ;; Limit to max modules
    (take max-modules @selected-modules)))

;; ================================================================================
;; Improvement Strategies
;; ================================================================================

(defn quick-improve
  "Quick improvement focusing on most critical issues"
  [text llm-client]
  (let [needs (analyze-text-needs text)
        modules (select-improvement-modules needs :max-modules 3 :priority-only true)]
    (log/info "Quick improve using modules:" modules)
    (reduce (fn [current-text module-id]
             (if-let [module (core/get-module module-id)]
               (or (core/improve-with-cache module current-text nil {})
                   current-text)
               current-text))
           text
           modules)))

(defn comprehensive-improve
  "Comprehensive improvement using all relevant modules"
  [text llm-client & {:keys [target-audience preserve-formality]
                      :or {preserve-formality false}}]
  (let [needs (analyze-text-needs text)
        modules (select-improvement-modules needs 
                                          :max-modules 8 
                                          :target-audience target-audience)]
    (log/info "Comprehensive improve using modules:" modules)
    (reduce (fn [current-text module-id]
             (if-let [module (core/get-module module-id)]
               (let [options (cond-> {}
                              preserve-formality (assoc :preserve-formality true))]
                 (or (core/improve-with-cache module current-text nil options)
                     current-text))
               current-text))
           text
           modules)))

(defn targeted-improve
  "Improve specific aspect of text"
  [text llm-client aspect & {:keys [target-audience]}]
  (let [;; Map aspects to existing modules
        module-map {:findability [:readability-optimization :context-addition]
                   :understanding [:sentence-simplification :technical-term-explanation]
                   :usability [:instruction-clarification :process-visualization]
                   :adaptation (if target-audience
                                ;; Use specific adaptation based on target audience
                                (case (if (keyword? target-audience)
                                        target-audience
                                        (keyword target-audience))
                                  :youth [:youth-adaptation]
                                  :elderly [:senior-adaptation]
                                  :senior [:senior-adaptation]
                                  :immigrants [:new-speakers-adaptation]
                                  :new-speakers [:new-speakers-adaptation]
                                  ;; Default to sentence simplification for general audience
                                  [:sentence-simplification])
                                ;; If no target audience specified, use sentence simplification
                                [:sentence-simplification])
                   :bureaucracy [:bureaucratic-converter :passive-to-active]}
        ;; Get modules for the aspect
        aspect-modules (get module-map aspect [])
        ;; Add audience-specific module if target audience is specified
        audience-module (when (and target-audience (not= aspect :adaptation))
                         (case (if (keyword? target-audience)
                                 target-audience
                                 (keyword target-audience))
                           :youth :youth-adaptation
                           :elderly :senior-adaptation
                           :senior :senior-adaptation
                           :immigrants :new-speakers-adaptation
                           :new-speakers :new-speakers-adaptation
                           nil))
        ;; Combine aspect modules with audience module
        modules (if audience-module
                  (concat aspect-modules [audience-module])
                  aspect-modules)]
    (log/info "Targeted improve for" aspect "using modules:" modules 
              (when target-audience (str "for audience: " target-audience)))
    (reduce (fn [current-text module-id]
             (if-let [module (core/get-module module-id)]
               (or (core/improve-with-cache module current-text nil {})
                   current-text)
               current-text))
           text
           modules)))

;; ================================================================================
;; Improvement Workflows
;; ================================================================================

(defn progressive-improvement
  "Progressively improve text with validation at each step"
  [text llm-client & {:keys [target-score min-improvement]
                      :or {target-score 80 min-improvement 5}}]
  (loop [current-text text
         iteration 0
         applied-modules []]
    (let [current-analysis (iso/calculate-iso-compliance current-text)
          current-score (:overall-score current-analysis)]
      
      (cond
        ;; Target reached
        (>= current-score target-score)
        {:success true
         :final-text current-text
         :final-score current-score
         :iterations iteration
         :modules-applied applied-modules}
        
        ;; Max iterations
        (>= iteration 10)
        {:success false
         :final-text current-text
         :final-score current-score
         :iterations iteration
         :modules-applied applied-modules
         :reason "Max iterations reached"}
        
        ;; Continue improving
        :else
        (let [needs (analyze-text-needs current-text)
              next-modules (select-improvement-modules needs :max-modules 2)
              improved-text (reduce (fn [txt module-id]
                                    (if-let [module (core/get-module module-id)]
                                      (or (core/improve-with-cache module txt nil {})
                                          txt)
                                      txt))
                                  current-text
                                  next-modules)
              new-score (:overall-score (iso/calculate-iso-compliance improved-text))
              improvement (- new-score current-score)]
          
          (if (>= improvement min-improvement)
            (recur improved-text 
                   (inc iteration)
                   (concat applied-modules next-modules))
            ;; No significant improvement, try different modules
            (recur current-text
                   (inc iteration)
                   applied-modules)))))))

;; ================================================================================
;; Batch Processing
;; ================================================================================

(defn batch-improve
  "Process multiple texts with same improvement strategy"
  [texts llm-client strategy & options]
  (let [improve-fn (case strategy
                    :quick quick-improve
                    :comprehensive comprehensive-improve
                    :progressive progressive-improvement
                    quick-improve)]
    (mapv (fn [text]
           {:original text
            :improved (apply improve-fn text llm-client options)
            :metrics (let [orig-score (:overall-score (iso/calculate-iso-compliance text))
                          imp-text (apply improve-fn text llm-client options)
                          imp-score (:overall-score (iso/calculate-iso-compliance imp-text))]
                      {:original-score orig-score
                       :improved-score imp-score
                       :improvement (- imp-score orig-score)})})
         texts)))

;; ================================================================================
;; Quality Assurance
;; ================================================================================

(defn validate-improvement
  "Validate that improvement maintains quality and meaning"
  [original improved]
  (let [;; Check metrics improvement
        orig-iso (iso/calculate-iso-compliance original)
        imp-iso (iso/calculate-iso-compliance improved)
        orig-lix (:lix-score (norwegian/calculate-lix-score original))
        imp-lix (:lix-score (norwegian/calculate-lix-score improved))
        
        ;; Check content preservation
        orig-numbers (set (re-seq #"\d+" original))
        imp-numbers (set (re-seq #"\d+" improved))
        numbers-preserved? (= orig-numbers imp-numbers)
        
        ;; Check length change
        orig-length (count original)
        imp-length (count improved)
        reasonable-length? (> (/ imp-length orig-length) 0.5)]
    
    {:valid? (and numbers-preserved? reasonable-length?)
     :iso-improvement (- (:overall-score imp-iso) (:overall-score orig-iso))
     :lix-improvement (- orig-lix imp-lix)
     :numbers-preserved? numbers-preserved?
     :length-ratio (/ imp-length orig-length)
     :quality-score (cond
                     (and (> (:overall-score imp-iso) (:overall-score orig-iso))
                          (< imp-lix orig-lix)
                          numbers-preserved?) :excellent
                     (> (:overall-score imp-iso) (:overall-score orig-iso)) :good
                     (< imp-lix orig-lix) :acceptable
                     :else :poor)}))

;; ================================================================================
;; Recommendation Engine
;; ================================================================================

(defn get-improvement-recommendations
  "Get specific recommendations for improving text"
  [text]
  (let [needs (analyze-text-needs text)
        recommendations (atom [])]
    
    ;; Add recommendations based on analysis
    (when (< (:overall-iso-score needs) 50)
      (swap! recommendations conj 
             {:priority :high
              :action "Run comprehensive improvement"
              :modules [:bureaucratic-converter :sentence-simplification :instruction-clarification]
              :expected-improvement "15-25 points"}))
    
    (when (> (get-in needs [:norwegian-issues :readability :lix-score]) 50)
      (swap! recommendations conj
             {:priority :high
              :action "Simplify complex language"
              :modules [:sentence-simplification :technical-term-explanation]
              :expected-improvement "10-15 LIX points"}))
    
    (when (> (get-in needs [:norwegian-issues :bureaucratic-language :total-count]) 3)
      (swap! recommendations conj
             {:priority :medium
              :action "Remove bureaucratic terms"
              :modules [:bureaucratic-converter]
              :expected-improvement "5-10 points"}))
    
    (when (< (get-in needs [:iso-scores :use :score]) 60)
      (swap! recommendations conj
             {:priority :medium
              :action "Improve actionability"
              :modules [:instruction-clarification :process-visualization]
              :expected-improvement "10-15 points"}))
    
    {:needs needs
     :recommendations (sort-by :priority @recommendations)
     :suggested-strategy (cond
                          (>= (count (:critical-issues needs)) 3) :comprehensive
                          (>= (count (:critical-issues needs)) 1) :targeted
                          :else :quick)}))