(ns digdir.frontend.state
  "Centralized application state management following Replicant's data-driven philosophy")

;; ================================================================================
;; Application State Structure
;; ================================================================================

(def initial-state
  "Initial application state structure"
  {:ui {:loading? false
        :error nil
        :current-view :main
        :sidebar-open? true}
   
   :text {:content ""
          :word-count 0
          :character-count 0}
   
   :analysis {:current nil
              :history []
              :loading? false
              :error nil}
   
   :settings {:analysis-type :comprehensive
              :target-audience :general
              :include-llm? false
              :preserve-formality? false
              :backend-url "http://localhost:8081"}
   
   :suggestions {:current []
                 :applied-count 0
                 :loading? false}
   
   :api {:last-request nil
         :response-time nil
         :error nil}})

;; ================================================================================
;; State Atom
;; ================================================================================

(defonce app-state
  (atom initial-state))

;; ================================================================================
;; State Query Functions
;; ================================================================================

(defn get-state
  "Get current application state"
  []
  @app-state)

(defn get-in-state
  "Get value at path in application state"
  [path]
  (get-in @app-state path))

(defn text-stats
  "Calculate text statistics"
  [text]
  (when text
    (let [words (when (seq text) 
                  (-> text
                      (clojure.string/trim)
                      (clojure.string/split #"\s+")
                      count))
          chars (count text)
          sentences (when (seq text)
                      (-> text
                          (clojure.string/split #"[.!?]+")
                          count))]
      {:word-count (or words 0)
       :character-count chars
       :sentence-count (or sentences 0)
       :avg-words-per-sentence (when (and words sentences (pos? sentences))
                                 (Math/round (/ words sentences)))})))

(defn analysis-score->level
  "Convert numeric score to quality level"
  [score]
  (cond
    (>= score 85) :excellent
    (>= score 70) :good
    (>= score 50) :acceptable
    :else :needs-improvement))

(defn should-show-suggestions?
  "Determine if suggestions should be shown"
  [state]
  (and (get-in state [:analysis :current])
       (seq (get-in state [:suggestions :current]))
       (not (get-in state [:suggestions :loading?]))))

(defn can-analyze?
  "Check if analysis can be performed"
  [state]
  (and (not (get-in state [:ui :loading?]))
       (not (get-in state [:analysis :loading?]))
       (-> state :text :content clojure.string/trim seq)))

(defn analysis-type-label
  "Get human-readable label for analysis type"
  [analysis-type]
  (case analysis-type
    :basic "Grunnleggende analyse"
    :comprehensive "Omfattende analyse"
    :iso "ISO-samsvar"
    :quick "Rask forbedring"
    :targeted "Målrettet forbedring"
    "Ukjent analyse"))

(defn audience-label
  "Get human-readable label for target audience"
  [audience]
  (case audience
    :general "Allmennheten"
    :youth "Ungdom"
    :elderly "Eldre"
    :professional "Profesjonelle"
    :new-speakers "Nye språkbrukere"
    :parents "Foreldre"
    "Ukjent målgruppe"))

;; ================================================================================
;; State Validation
;; ================================================================================

(defn valid-state?
  "Validate application state structure"
  [state]
  (and (map? state)
       (contains? state :ui)
       (contains? state :text)
       (contains? state :analysis)
       (contains? state :settings)
       (contains? state :suggestions)
       (contains? state :api)))

(defn validate-settings
  "Validate settings configuration"
  [settings]
  (and (map? settings)
       (contains? settings :analysis-type)
       (contains? settings :target-audience)
       (boolean? (:include-llm? settings))
       (string? (:backend-url settings))))

;; ================================================================================
;; State Reset Functions
;; ================================================================================

(defn reset-analysis!
  "Reset analysis state"
  []
  (swap! app-state assoc-in [:analysis] 
         {:current nil :history [] :loading? false :error nil}))

(defn reset-suggestions!
  "Reset suggestions state"
  []
  (swap! app-state assoc-in [:suggestions]
         {:current [] :applied-count 0 :loading? false}))

(defn reset-errors!
  "Clear all error states"
  []
  (swap! app-state 
         #(-> %
              (assoc-in [:ui :error] nil)
              (assoc-in [:analysis :error] nil)
              (assoc-in [:api :error] nil))))