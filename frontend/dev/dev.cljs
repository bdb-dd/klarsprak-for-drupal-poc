(ns dev
  "Development utilities"
  (:require [digdir.frontend.core :as core]
            [digdir.frontend.state :as state]
            [digdir.frontend.actions :as actions]
            [digdir.frontend.api :as api]
            [cljs.core.async :refer [<!]]
            [clojure.pprint :as pprint])
  (:require-macros [cljs.core.async.macros :refer [go]]))

;; ================================================================================
;; Development State Management
;; ================================================================================

(defn reset-state!
  "Reset application to initial state"
  []
  (reset! state/app-state state/initial-state)
  (js/console.log "State reset to initial"))

(defn load-sample-text!
  "Load sample Norwegian text for testing"
  []
  (let [sample "Dette er en testsetning som inneholder fagterminologi og byråkratisk språk som bør forenkles. Prosessen for å søke om støtte innebærer at søkeren må fylle ut det relevante skjemaet og vedlegge nødvendig dokumentasjon. Saksbehandlingstiden er normalt 4-6 uker avhengig av kompleksiteten i saken."]
    (actions/update-text! sample)
    (js/console.log "Sample text loaded")))

(defn log-state
  "Pretty print current state"
  []
  (pprint/pprint (state/get-state)))

(defn log-api-health
  "Check and log API health"
  []
  (go
    (let [response (<! (api/health-check))]
      (js/console.log "API Health:" (clj->js response)))))

;; ================================================================================
;; Testing Utilities
;; ================================================================================

(defn test-basic-analysis
  "Test basic analysis with current text"
  []
  (let [text (state/get-in-state [:text :content])]
    (if (seq text)
      (do
        (js/console.log "Testing basic analysis...")
        (actions/analyze-text!))
      (js/console.log "No text available - load sample text first"))))

(defn test-comprehensive-analysis
  "Test comprehensive analysis"
  []
  (let [text (state/get-in-state [:text :content])]
    (if (seq text)
      (do
        (actions/update-analysis-type! "comprehensive")
        (actions/toggle-llm!)
        (js/console.log "Testing comprehensive analysis with LLM...")
        (actions/analyze-text!))
      (js/console.log "No text available - load sample text first"))))

(defn simulate-error
  "Simulate an error condition"
  []
  (actions/set-error! "Dette er en simulert feil for testing"))

;; ================================================================================
;; Performance Testing
;; ================================================================================

(defn measure-render-time
  "Measure render performance"
  []
  (let [start (.now js/performance)]
    (core/render!)
    (let [end (.now js/performance)]
      (js/console.log "Render time:" (- end start) "ms"))))

;; ================================================================================
;; Export to global scope for console access
;; ================================================================================

(when ^boolean goog.DEBUG
  (set! js/window.dev
        #js {:resetState reset-state!
             :loadSample load-sample-text!
             :logState log-state
             :logApiHealth log-api-health
             :testBasic test-basic-analysis
             :testComprehensive test-comprehensive-analysis
             :simulateError simulate-error
             :measureRender measure-render-time})
  
  (js/console.log "Development utilities available:")
  (js/console.log "- dev.resetState() - Reset to initial state")
  (js/console.log "- dev.loadSample() - Load sample Norwegian text")
  (js/console.log "- dev.logState() - Pretty print current state")
  (js/console.log "- dev.logApiHealth() - Check API health")
  (js/console.log "- dev.testBasic() - Test basic analysis")
  (js/console.log "- dev.testComprehensive() - Test comprehensive analysis")
  (js/console.log "- dev.simulateError() - Simulate error state")
  (js/console.log "- dev.measureRender() - Measure render performance"))