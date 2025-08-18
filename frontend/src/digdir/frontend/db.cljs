(ns digdir.frontend.db
  "Database/State management for Klarspråk frontend")

;; ================================================================================
;; Application State
;; ================================================================================

(defonce !state (atom nil))

(def default-db
  {:ui {:loading? false
        :error nil
        :current-view :main}
   
   :text {:content ""
          :word-count 0
          :character-count 0
          :sentence-count 0}
   
   :analysis {:current nil
              :history []
              :loading? false
              :error nil}
   
   :settings {:analysis-type :comprehensive
              :target-audience :general
              :improvement-aspect :understanding
              :include-llm? false
              :preserve-formality? false
              :backend-url "http://localhost:8051"}
   
   :suggestions {:current []
                 :applied-count 0
                 :loading? false}
   
   :api {:last-request nil
         :response-time nil
         :error nil}})

;; ================================================================================
;; Local Storage Persistence
;; ================================================================================

(def ^:private storage-key "klarsprak-frontend")

(def ^:private persist-keys
  [:text :settings :analysis])

(defn- load-persisted! []
  (try
    (or (some-> (.getItem js/localStorage storage-key)
                js/JSON.parse
                (js->clj :keywordize-keys true))
        default-db)
    (catch :default _
      default-db)))

(defn- persist! [state]
  (try
    (->> (select-keys state persist-keys)
         clj->js
         js/JSON.stringify
         (.setItem js/localStorage storage-key))
    (catch :default e
      (js/console.warn "Failed to persist state:" e))))

;; ================================================================================
;; State Management
;; ================================================================================

(defn init! []
  "Initialize application state"
  (reset! !state (load-persisted!)))

(defn watch! [render-fn]
  "Set up state watcher for rendering and persistence"
  (add-watch !state :render-and-persist
             (fn [_ _ old-state new-state]
               (when (not= old-state new-state)
                 (render-fn new-state)
                 (when (not= (select-keys old-state persist-keys)
                            (select-keys new-state persist-keys))
                   (persist! new-state))))))

;; ================================================================================
;; State Query Helpers
;; ================================================================================

(defn can-analyze? [state]
  "Check if analysis can be performed"
  (and (not (get-in state [:ui :loading?]))
       (not (get-in state [:analysis :loading?]))
       (when-let [content (get-in state [:text :content])]
         (-> content clojure.string/trim seq))))

(defn should-show-suggestions? [state]
  "Determine if suggestions should be shown"
  (and (get-in state [:analysis :current])
       (seq (get-in state [:suggestions :current]))
       (not (get-in state [:suggestions :loading?]))))

(defn text-stats [text]
  "Calculate text statistics"
  (when text
    (let [trimmed (clojure.string/trim text)]
      (if (empty? trimmed)
        {:word-count 0 :character-count 0 :sentence-count 0}
        (let [words (-> trimmed (clojure.string/split #"\s+") count)
              chars (count text)
              sentences (-> trimmed (clojure.string/split #"[.!?]+") count)]
          {:word-count words
           :character-count chars 
           :sentence-count sentences
           :avg-words-per-sentence (when (pos? sentences)
                                    (Math/round (/ words sentences)))})))))

(defn analysis-score->level [score]
  "Convert numeric score to quality level"
  (cond
    (>= score 85) :excellent
    (>= score 70) :good
    (>= score 50) :acceptable
    :else :needs-improvement))