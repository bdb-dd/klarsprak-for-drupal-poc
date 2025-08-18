(ns digdir.frontend.effects
  "Side effects handler for Klarspråk frontend"
  (:require [cljs-http.client :as http]
            [cljs.core.async :refer [<!]]
            [digdir.frontend.api :as api]
            [digdir.frontend.db :as db])
  (:require-macros [cljs.core.async.macros :refer [go]]))

;; ================================================================================
;; Effect Dispatcher
;; ================================================================================

(defmulti perform-effect! 
  "Perform side effects"
  (fn [_replicant-data effect] (first effect)))

;; ================================================================================
;; Console Effects
;; ================================================================================

(defmethod perform-effect! :console/fx.debug
  [_replicant-data [_ & args]]
  (apply js/console.debug args))

(defmethod perform-effect! :console/fx.log
  [_replicant-data [_ & args]]
  (apply js/console.log args))

(defmethod perform-effect! :console/fx.warn
  [_replicant-data [_ & args]]
  (apply js/console.warn args))

;; ================================================================================
;; DOM Effects
;; ================================================================================

(defmethod perform-effect! :dom/fx.focus-element
  [_replicant-data [_ element]]
  (when element
    (.focus element)))

(defmethod perform-effect! :dom/fx.prevent-default
  [{:replicant/keys [js-event]} _]
  (when js-event
    (.preventDefault js-event)))

(defmethod perform-effect! :dom/fx.set-input-text
  [_replicant-data [_ element text]]
  (when element
    (set! (.-value element) text)))

;; ================================================================================
;; API Effects
;; ================================================================================

(defn- dispatch-action! [action]
  "Helper to dispatch actions back to the system"
  ;; This will be wired up in the main app
  (when-let [handler (:effect-dispatch-fn @db/!state)]
    (handler action)))

(defmethod perform-effect! :api/fx.analyze-text
  [_replicant-data _]
  (let [state @db/!state
        text (get-in state [:text :content])
        settings (:settings state)
        analysis-type (:analysis-type settings)]
    
    (when (and text (db/can-analyze? state))
      ;; Mark analysis as started
      (dispatch-action! [[:analysis/ax.start]])
      
      (go
        (try
          (let [start-time (.now js/Date)
                response (case analysis-type
                          :basic
                          (<! (api/basic-analysis text :backend-url (:backend-url settings)))
                          
                          :comprehensive
                          (<! (api/comprehensive-analysis text settings))
                          
                          :iso
                          (<! (api/iso-analysis text (:target-audience settings) 
                                               :backend-url (:backend-url settings)))
                          
                          :quick
                          (<! (api/quick-improve text :backend-url (:backend-url settings)))
                          
                          :targeted
                          (<! (api/targeted-improve text (:improvement-aspect settings)
                                                   :audience (:target-audience settings)
                                                   :backend-url (:backend-url settings)))
                          
                          ;; Default to comprehensive
                          (<! (api/comprehensive-analysis text settings)))
                
                response-time (- (.now js/Date) start-time)]
            
            (if (:success response)
              (do
                (dispatch-action! [[:analysis/ax.success (:data response)]])
                ;; Auto-fetch suggestions if analysis succeeded and not improvement type
                (when (not (#{:quick :targeted} analysis-type))
                  (perform-effect! _replicant-data [:api/fx.fetch-suggestions])))
              (dispatch-action! [[:analysis/ax.error (:error response)]])))
          
          (catch :default e
            (dispatch-action! [[:analysis/ax.error (str "Analyse feilet: " (.-message e))]])))))))

(defmethod perform-effect! :api/fx.fetch-suggestions
  [_replicant-data _]
  (let [state @db/!state
        text (get-in state [:text :content])
        settings (:settings state)]
    
    (when text
      (dispatch-action! [[:suggestions/ax.start-loading]])
      
      (go
        (try
          (let [response (<! (api/get-suggestions text settings))]
            (if (:success response)
              (dispatch-action! [[:suggestions/ax.success (:data response)]])
              (js/console.warn "Failed to fetch suggestions:" (:error response))))
          
          (catch :default e
            (js/console.error "Error fetching suggestions:" e)
            (dispatch-action! [[:suggestions/ax.success []]])))))))

(defmethod perform-effect! :api/fx.apply-suggestion
  [_replicant-data [_ suggestion]]
  (let [state @db/!state
        text (get-in state [:text :content])
        settings (:settings state)]
    
    (go
      (try
        (let [response (<! (api/apply-suggestion text suggestion settings))]
          (if (:success response)
            (dispatch-action! [[:suggestions/ax.apply (:id suggestion) 
                               (:improved-text (:data response))]])
            (js/console.error "Failed to apply suggestion:" (:error response))))
        
        (catch :default e
          (js/console.error "Error applying suggestion:" e))))))

(defmethod perform-effect! :api/fx.health-check
  [_replicant-data _]
  (go
    (try
      (let [response (<! (api/health-check))]
        (dispatch-action! [[:console/fx.debug "API Health Check:" response]]))
      (catch :default e
        (dispatch-action! [[:console/fx.warn "Health check failed:" e]])))))

;; ================================================================================
;; Default Handler
;; ================================================================================

(defmethod perform-effect! :default
  [_replicant-data effect]
  (js/console.warn "Unhandled effect:" effect))