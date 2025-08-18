(ns digdir.frontend.app
  "Main application entry point following Replicant TodoMVC patterns"
  (:require [replicant.dom :as r-dom]
            [digdir.frontend.actions :as actions]
            [digdir.frontend.effects :as effects]
            [digdir.frontend.db :as db]
            [digdir.frontend.views :as views]))

;; ================================================================================
;; Rendering
;; ================================================================================

(defn- render! [state]
  "Render the application"
  (r-dom/render
   (js/document.getElementById "app")
   (views/app-view state)))

;; ================================================================================
;; Event Handling
;; ================================================================================

(defn- event-handler [replicant-data actions-data]
  "Central event handler following Replicant philosophy"
  (let [{:keys [new-state effects]} (actions/handle-actions @db/!state replicant-data actions-data)]
    (when new-state
      (reset! db/!state new-state))
    (when effects
      (doseq [effect effects]
        (when js/goog.DEBUG 
          (js/console.debug "Triggered effect" effect))
        (effects/perform-effect! replicant-data effect)))))

;; ================================================================================
;; Effect Dispatcher Setup
;; ================================================================================

(defn- setup-effect-dispatcher! []
  "Set up effect dispatcher so effects can trigger actions"
  (swap! db/!state assoc :effect-dispatch-fn
         (fn [actions]
           (event-handler {} actions))))

;; ================================================================================
;; Application Lifecycle
;; ================================================================================

(defn ^{:dev/after-load true :export true} start! []
  "Start/restart the application (for hot reloading)"
  (render! @db/!state))

(defn ^:export init! []
  "Initialize the application"
  (js/console.log "Initializing Klarspråk frontend...")
  
  ;; Initialize state
  (db/init!)
  
  ;; Set up effect dispatcher
  (setup-effect-dispatcher!)
  
  ;; Set up Replicant event handler
  (r-dom/set-dispatch! event-handler)
  
  ;; Set up state watcher for rendering and persistence
  (db/watch! render!)
  
  ;; Initial render
  (start!)
  
  ;; Development helpers
  (when ^boolean goog.DEBUG
    (js/console.log "Development mode active")
    
    ;; Expose useful functions to global scope for debugging
    (set! js/window.appState db/!state)
    (set! js/window.render render!)
    
    ;; Run initial health check
    (js/setTimeout
     #(effects/perform-effect! {} [:api/fx.health-check])
     1000))
  
  (js/console.log "Klarspråk frontend initialized successfully"))

;; ================================================================================
;; Error Handling
;; ================================================================================

(defn- handle-error [error]
  "Global error handler"
  (js/console.error "Application error:" error)
  (event-handler {} [[:ui/ax.set-error (str "Uventet feil: " (.-message error))]]))

;; Set up global error handling
(set! js/window.onerror
      (fn [msg url line col error]
        (handle-error error)
        false))

(.addEventListener js/window
                 "unhandledrejection"
                 (fn [event]
                   (handle-error (.-reason event))))