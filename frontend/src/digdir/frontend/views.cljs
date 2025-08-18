(ns digdir.frontend.views
  "Pure view functions for Klarspråk frontend using Replicant patterns"
  (:require [digdir.frontend.db :as db]))

;; ================================================================================
;; Utility Views
;; ================================================================================

(defn loading-spinner []
  [:div.spinner])

(defn loading-indicator [text]
  [:div.loading
   [loading-spinner]
   [:span (or text "Laster...")]])

(defn error-message [error]
  (when error
    [:div.error-message
     {:style {:background "#fee2e2"
              :border "1px solid #fca5a5" 
              :color "#dc2626"
              :padding "1rem"
              :border-radius "8px"
              :margin-bottom "1rem"}}
     [:strong "Feil: "] error]))

;; ================================================================================
;; Header View
;; ================================================================================

(defn header-view []
  [:header.header
   [:div.container
    [:h1 "Klarspråk Analyse"]
    [:p.subtitle "Forbedre tekstens klarhet og forståelighet med AI-drevne verktøy"]]])

;; ================================================================================
;; Text Input View
;; ================================================================================

(defn text-input-view [{:keys [text ui]}]
  (let [{:keys [content word-count character-count sentence-count]} text
        loading? (:loading? ui)]
    
    [:div.text-input-section
     [:h3 "Tekst for analyse"]
     
     [:textarea.text-input
      {:value content
       :placeholder "Skriv eller lim inn teksten du vil analysere..."
       :disabled loading?
       :on {:input [[:text/ax.update-content :event/target.value]]}}]
     
     [:div.text-stats
      {:style {:display "flex" :justify-content "space-between"
               :margin-top "0.5rem" :font-size "0.9rem" :color "#6b7280"}}
      [:span (str (or word-count 0) " ord")]
      [:span (str (or character-count 0) " tegn")]
      (when sentence-count
        [:span (str sentence-count " setninger")])]
     
     [:div.text-actions
      {:style {:margin-top "1rem" :display "flex" :gap "0.5rem"}}
      [:button.btn.btn-secondary
       {:on {:click [[:text/ax.clear]]}
        :disabled (or loading? (empty? content))}
       "Tøm tekst"]]]))

;; ================================================================================
;; Analysis Controls View  
;; ================================================================================

(defn analysis-controls-view [{:keys [settings analysis] :as state}]
  (let [{:keys [analysis-type target-audience include-llm? preserve-formality?]} settings
        loading? (:loading? analysis)
        can-analyze? (db/can-analyze? state)]
    
    [:div.controls
     [:h3 "Analyseinnstillinger"]
     
     [:div.control-group
      [:label "Analysetype"]
      [:select.select
       {:value (when analysis-type (name analysis-type))
        :disabled loading?
        :on {:change [[:settings/ax.update-analysis-type :event/target.value]]}}
       [:option {:value "basic"} "Grunnleggende analyse"]
       [:option {:value "comprehensive"} "Omfattende analyse"] 
       [:option {:value "iso"} "ISO 24495-1 samsvar"]
       [:option {:value "quick"} "Rask forbedring"]
       [:option {:value "targeted"} "Målrettet forbedring"]]]
     
     [:div.control-group
      [:label "Målgruppe"]
      [:select.select
       {:value (when target-audience (name target-audience))
        :disabled loading?
        :on {:change [[:settings/ax.update-target-audience :event/target.value]]}}
       [:option {:value "general"} "Allmennheten"]
       [:option {:value "youth"} "Ungdom"] 
       [:option {:value "elderly"} "Eldre"]
       [:option {:value "professional"} "Profesjonelle"]
       [:option {:value "new-speakers"} "Nye språkbrukere"]
       [:option {:value "parents"} "Foreldre"]]]
     
     [:div.control-group
      [:div.checkbox-group
       [:div.checkbox-item
        [:input {:type "checkbox"
                 :checked include-llm?
                 :disabled loading?
                 :on {:change [[:settings/ax.toggle-llm]]}}]
        [:label "Inkluder AI-forbedringer"]]
       
       [:div.checkbox-item
        [:input {:type "checkbox"
                 :checked preserve-formality?
                 :disabled loading?
                 :on {:change [[:settings/ax.toggle-preserve-formality]]}}]
        [:label "Behold formalitetsnivå"]]]]
     
     [:button.btn.btn-primary.btn-full
      {:disabled (not can-analyze?)
       :on {:click [[:analysis/ax.perform]]}}
      (if loading?
        (loading-indicator "Analyserer...")
        "Analyser tekst")]]))

;; ================================================================================
;; Analysis Results View
;; ================================================================================

(defn score-circle [score level]
  (let [score-class (case level
                      :excellent "score-excellent"
                      :good "score-good" 
                      :acceptable "score-acceptable"
                      :needs-improvement "score-needs-improvement"
                      "score-needs-improvement")]
    [:div.score-circle
     {:class score-class}
     (str (Math/round score))]))

(defn analysis-results-view [{:keys [analysis]}]
  (let [{:keys [current loading? error]} analysis]
    
    [:div.results
     [:h3 "Analyseresultater"]
     
     (cond
       loading?
       (loading-indicator "Analyserer tekst...")
       
       error
       (error-message error)
       
       current
       (let [overall-score (or (:overall-score current)
                              (get-in current [:summary :overall-score])
                              0)
             level (db/analysis-score->level overall-score)]
         [:div
          [:div.score-display
           (score-circle overall-score level)
           [:div.score-details
            [:h4 (case level
                   :excellent "Utmerket klarspråk"
                   :good "God tekstkvalitet"
                   :acceptable "Akseptabel kvalitet"
                   :needs-improvement "Trenger forbedring")]
            [:p (str "Samlet poengsum: " (Math/round overall-score) "/100")]]]
          
          (when-let [summary (:summary current)]
            [:div.analysis-summary
             [:h4 "Sammendrag"]
             [:div.summary-stats
              (when (:word-count summary)
                [:div [:strong "Ord: "] (:word-count summary)])
              (when (:sentence-count summary)
                [:div [:strong "Setninger: "] (:sentence-count summary)])
              (when (:total-issues summary)
                [:div [:strong "Problemer funnet: "] (:total-issues summary)])]])
          
          (when (:iso-compliance current)
            [:div.iso-compliance
             [:h4 "ISO 24495-1 Samsvar"]
             [:div.compliance-details
              (let [iso (:iso-compliance current)]
                [:div
                 [:div [:strong "Forståelighet: "] (get-in iso [:understand :score]) "/100"]
                 [:div [:strong "Brukervennlighet: "] (get-in iso [:use :score]) "/100"]
                 [:div [:strong "Målgruppetilpasning: "] (get-in iso [:target :score]) "/100"]])]])
          
          [:div.action-buttons
           {:style {:margin-top "1rem" :display "flex" :gap "0.5rem"}}
           [:button.btn.btn-secondary.btn-small
            {:on {:click [[:analysis/ax.clear]]}}
            "Ny analyse"]]])
       
       :else
       [:p {:style {:color "#6b7280" :text-align "center" :padding "2rem"}}
        "Skriv inn tekst og klikk 'Analyser tekst' for å begynne"])]))

;; ================================================================================
;; Suggestions View
;; ================================================================================

(defn suggestion-item-view [suggestion]
  [:div.suggestion-item
   {:class (when (:applied? suggestion) "applied")}
   [:h5 (:title suggestion "Forbedring")]
   [:p (:description suggestion)]
   (when (:example suggestion)
     [:div.suggestion-example
      [:strong "Eksempel: "] (:example suggestion)])
   
   [:div.suggestion-actions
    (when-not (:applied? suggestion)
      [:button.btn.btn-primary.btn-small
       {:on {:click [[:api/fx.apply-suggestion suggestion]]}}
       "Bruk forslag"])
    [:button.btn.btn-secondary.btn-small
     {:on {:click [[:suggestions/ax.dismiss (:id suggestion)]]}}
     "Ignorer"]]])

(defn suggestions-panel-view [{:keys [suggestions]}]
  (let [{:keys [current loading? applied-count]} suggestions]
    
    [:div.suggestions
     [:h3 "Forbedringsforslag"]
     
     (cond
       loading?
       (loading-indicator "Genererer forslag...")
       
       (seq current)
       [:div
        (when (pos? applied-count)
          [:div.applied-count
           {:style {:background "#f0fdf4" :padding "0.75rem" 
                    :border-radius "6px" :margin-bottom "1rem"}}
           [:strong applied-count] " forslag brukt"])
        
        (for [suggestion current]
          ^{:key (:id suggestion)}
          (suggestion-item-view suggestion))]
       
       :else
       [:p {:style {:color "#6b7280" :text-align "center" :padding "1.5rem"}}
        "Ingen forslag tilgjengelig enda"])]))

;; ================================================================================
;; Main Layout View
;; ================================================================================

(defn main-layout-view [state]
  [:div.container
   (header-view)
   
   (when-let [error (get-in state [:ui :error])]
     (error-message error))
   
   [:div.main-layout
    [:div.main-content
     (text-input-view state)
     (analysis-results-view state)]
    
    [:div.sidebar
     (analysis-controls-view state)
     (when (db/should-show-suggestions? state)
       (suggestions-panel-view state))]]])

;; ================================================================================
;; Root App View
;; ================================================================================

(defn app-view [state]
  "Root application view"
  (main-layout-view state))