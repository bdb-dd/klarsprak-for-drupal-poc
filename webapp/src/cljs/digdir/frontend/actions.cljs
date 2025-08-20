(ns digdir.frontend.actions
  "Action handling for Klarspråk frontend using Replicant patterns"
  (:require [clojure.core.match :refer [match]]
            [clojure.string :as string]
            [clojure.walk :as walk]
            [digdir.frontend.db :as db]))

;; ================================================================================
;; Helper Functions
;; ================================================================================

(defn merge-in [m path value]
  "Merge a value into a nested map"
  (if (map? (get-in m path))
    (update-in m path merge value)
    (assoc-in m path value)))

;; ================================================================================
;; Action Enrichment
;; ================================================================================

(defn- enrich-action-from-replicant-data 
  "Enrich actions with event data using Replicant's :event/... pattern"
  [{:replicant/keys [js-event node]} actions]
  (walk/postwalk
   (fn [x]
     (if (keyword? x)
       (cond 
         (= "event" (namespace x)) 
         (let [path (string/split (name x) #"\.")]
           (reduce (fn [obj prop] (aget obj prop)) js-event path))
         
         (= :dom/node x) node
         
         :else x)
       x))
   actions))

(defn- enrich-action-from-state 
  "Enrich actions with current state using :db/get pattern"
  [state action]
  (walk/postwalk
   (fn [x]
     (cond
       (and (vector? x) (= :db/get (first x))) 
       (get state (second x))
       
       :else x))
   action))

;; ================================================================================
;; Action Handlers
;; ================================================================================

(defn handle-action [state replicant-data action]
  "Handle a single action and return new state and/or effects"
  (let [enriched-action (->> action
                             (enrich-action-from-replicant-data replicant-data)
                             (enrich-action-from-state state))]
    
    (match enriched-action
      
      ;; ============= UI Actions =============
      [:ui/ax.set-loading loading?]
      {:new-state (assoc-in state [:ui :loading?] loading?)}
      
      [:ui/ax.set-error error-msg]
      {:new-state (assoc-in state [:ui :error] error-msg)}
      
      [:ui/ax.clear-error]
      {:new-state (assoc-in state [:ui :error] nil)}
      
      [:ui/ax.set-text-comparison-tab tab]
      {:new-state (assoc-in state [:ui :text-comparison-tab] tab)}
      
      [:ui/ax.set-diff-granularity granularity]
      {:new-state (assoc-in state [:ui :diff-granularity] granularity)}
      
      ;; ============= Text Actions =============
      [:text/ax.update-content text]
      (let [stats (db/text-stats text)]
        {:new-state (-> state
                        (assoc-in [:text :content] text)
                        (merge-in [:text] stats))})
      
      [:text/ax.clear]
      {:new-state (assoc state :text (:text db/default-db))}
      
      ;; ============= Settings Actions =============
      [:settings/ax.update-analysis-type type]
      {:new-state (assoc-in state [:settings :analysis-type] (keyword type))}
      
      [:settings/ax.update-target-audience audience]
      {:new-state (assoc-in state [:settings :target-audience] (keyword audience))}
      
      [:settings/ax.toggle-llm]
      {:new-state (update-in state [:settings :include-llm?] not)}
      
      [:settings/ax.toggle-preserve-formality]
      {:new-state (update-in state [:settings :preserve-formality?] not)}
      
      [:settings/ax.update-improvement-aspect aspect]
      {:new-state (assoc-in state [:settings :improvement-aspect] (keyword aspect))}
      
      ;; ============= Analysis Actions =============
      [:analysis/ax.start]
      {:new-state (-> state
                      (assoc-in [:analysis :loading?] true)
                      (assoc-in [:analysis :error] nil))}
      
      [:analysis/ax.success result]
      (let [timestamp (js/Date.)
            ;; Check if this is an improvement result (has improvement-type or aspect)
            is-improvement? (or (contains? result :improvement-type)
                               (contains? result :aspect))
            processed-result (if is-improvement?
                              ;; Convert improvement result to analysis format
                              (let [quality-score (get-in result [:validation :quality-score])
                                    numeric-score (case quality-score
                                                   "excellent" 90
                                                   "good" 75
                                                   "acceptable" 60
                                                   "poor" 30
                                                   50)
                                    ;; Check if text was actually changed
                                    text-changed? (not= (:original result) (:improved result))
                                    aspect (:aspect result)]
                                {:overall-score numeric-score
                                 :summary {:overall-score numeric-score
                                          :improvement-type (or (:improvement-type result) "targeted")
                                          :execution-time (:execution-time-ms result)
                                          :has-improved-text text-changed?
                                          :improved-text (:improved result)
                                          :validation (:validation result)
                                          :targeted-aspect aspect
                                          :no-changes-made (not text-changed?)}
                                 :improvement-result result})
                              ;; Regular analysis result
                              result)]
        {:new-state (-> state
                        (assoc-in [:analysis :current] (assoc processed-result :timestamp timestamp))
                        (assoc-in [:analysis :loading?] false)
                        (update-in [:analysis :history] conj (assoc processed-result :timestamp timestamp)))})
      
      [:analysis/ax.error error-msg]
      {:new-state (-> state
                      (assoc-in [:analysis :error] error-msg)
                      (assoc-in [:analysis :loading?] false))}
      
      [:analysis/ax.clear]
      {:new-state (assoc state :analysis (:analysis db/default-db))}
      
      [:analysis/ax.perform]
      {:effects [[:api/fx.analyze-text]]}
      
      ;; ============= Suggestions Actions =============
      [:suggestions/ax.start-loading]
      {:new-state (assoc-in state [:suggestions :loading?] true)}
      
      [:suggestions/ax.success suggestions]
      {:new-state (-> state
                      (assoc-in [:suggestions :current] suggestions)
                      (assoc-in [:suggestions :loading?] false))}
      
      [:suggestions/ax.apply suggestion-id improved-text]
      {:new-state (-> state
                      (update-in [:suggestions :applied-count] inc)
                      (assoc-in [:text :content] improved-text)
                      (update-in [:suggestions :current] 
                                 #(mapv (fn [s] 
                                          (if (= (:id s) suggestion-id)
                                            (assoc s :applied? true)
                                            s)) %)))}
      
      [:suggestions/ax.dismiss suggestion-id]
      {:new-state (update-in state [:suggestions :current]
                             #(filterv (fn [s] (not= (:id s) suggestion-id)) %))}
      
      ;; ============= Generic Database Actions =============
      [:db/ax.assoc & args]
      {:new-state (apply assoc state args)}
      
      [:db/ax.assoc-in path value]
      {:new-state (assoc-in state path value)}
      
      [:db/ax.dissoc & args]
      {:new-state (apply dissoc state args)}
      
      [:db/ax.update key fn & args]
      {:new-state (apply update state key fn args)}
      
      [:db/ax.update-in path fn & args]
      {:new-state (apply update-in state path fn args)}
      
      ;; ============= Debug Actions =============
      [:console/ax.debug & args]
      {:effects [(into [:console/fx.debug] args)]}
      
      ;; ============= Unhandled =============
      :else
      (do
        (js/console.warn "Unhandled action:" enriched-action)
        {}))))

(defn handle-actions [state replicant-data actions]
  "Handle multiple actions in sequence"
  (reduce (fn [{current-state :new-state :as acc} action]
            (let [{:keys [new-state effects]} (handle-action current-state replicant-data action)]
              (when (and js/goog.DEBUG (exists? js/window))
                (js/console.debug "Triggered action" action))
              (cond-> acc
                new-state (assoc :new-state new-state)
                effects (update :effects into effects))))
          {:new-state state
           :effects []}
          actions))