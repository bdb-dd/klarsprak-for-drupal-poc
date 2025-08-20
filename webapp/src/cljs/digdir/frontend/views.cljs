(ns digdir.frontend.views
  "Pure view functions for Klarspråk frontend using Replicant patterns"
  (:require [digdir.frontend.db :as db]
            [digdir.frontend.diff :as diff]))

;; ================================================================================
;; Utility Views
;; ================================================================================

(defn change-span
  "Render a single change with Track Changes styling"
  [change]
  (let [{:keys [type text metadata]} change
        base-style {:cursor "default"}
        style (case type
                :deleted (merge base-style
                               {:text-decoration "line-through"
                                :color "#dc2626"
                                :background-color "#fef2f2"})
                :added (merge base-style
                              {:text-decoration "underline"
                               :color "#059669"
                               :background-color "#f0fdf4"})
                :unchanged base-style)]
    
    [:span {:style style
            :title metadata}
     text]))

(defn track-changes-view
  "Display text with Track Changes-style markup"
  [original-text improved-text state]
  (let [granularity (get-in state [:ui :diff-granularity] :words)
        changes (if (= granularity :sentences)
                  (diff/diff-texts-by-sentences original-text improved-text)
                  (diff/diff-texts original-text improved-text))]
    [:div.track-changes-container
     [:div.diff-controls
      {:style {:margin-bottom "1rem" :display "flex" :align-items "center" :gap "1rem"}}
      [:span {:style {:font-weight "bold" :color "#374151"}} "Detaljer:"]
      [:label {:style {:display "flex" :align-items "center" :gap "0.5rem" :cursor "pointer"}}
       [:input {:type "radio"
                :name "diff-granularity"
                :checked (= granularity :words)
                :on {:change [[:ui/ax.set-diff-granularity :words]]}}]
       [:span "Ord"]]
      [:label {:style {:display "flex" :align-items "center" :gap "0.5rem" :cursor "pointer"}}
       [:input {:type "radio"
                :name "diff-granularity"
                :checked (= granularity :sentences)
                :on {:change [[:ui/ax.set-diff-granularity :sentences]]}}]
       [:span "Setninger"]]]
     [:div.track-changes
      {:style {:line-height "1.8" :white-space "pre-wrap"}}
      (for [[idx change] (map-indexed vector changes)]
        ^{:key idx}
        (change-span change))]]))

;; ================================================================================
;; Utility Views (continued)
;; ================================================================================

(defn loading-spinner []
  [:div.spinner])

(defn loading-indicator [text]
  [:div.loading
   (loading-spinner)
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

(defn text-input-view [state]
  (let [{:keys [text ui]} state
        {:keys [content word-count character-count sentence-count]} text
        {:keys [current]} (:analysis state)
        loading? (:loading? ui)]

    [:div.text-input-section
     [:h3 "Tekst for analyse"]
     
     (if (get-in current [:summary :has-improved-text])
       (let [original-text (get-in current [:improvement-result :original])
             improved-text (get-in current [:summary :improved-text])
             active-tab (get-in state [:ui :text-comparison-tab] :improved)]
         [:div.improved-text-section 
          [:div.tab-control
           {:style {:margin "1rem 0"}}
           [:div.tab-headers
            {:style {:display "flex" :border-bottom "2px solid #e2e8f0"}}
            [:button.tab-header
             {:class (when (= active-tab :original) "active")
              :style {:padding "0.5rem 1rem" :border "none" :background "none"
                      :border-bottom (when (= active-tab :original) "2px solid #3b82f6")
                      :color (if (= active-tab :original) "#3b82f6" "#6b7280")
                      :cursor "pointer"}
              :on {:click [[:ui/ax.set-text-comparison-tab :original]]}}
             "Original tekst"]
            [:button.tab-header
             {:class (when (= active-tab :improved) "active")
              :style {:padding "0.5rem 1rem" :border "none" :background "none"
                      :border-bottom (when (= active-tab :improved) "2px solid #3b82f6")
                      :color (if (= active-tab :improved) "#3b82f6" "#6b7280")
                      :cursor "pointer"}
              :on {:click [[:ui/ax.set-text-comparison-tab :improved]]}}
             "Forbedret tekst"]
            [:button.tab-header
             {:class (when (= active-tab :changes) "active")
              :style {:padding "0.5rem 1rem" :border "none" :background "none"
                      :border-bottom (when (= active-tab :changes) "2px solid #3b82f6")
                      :color (if (= active-tab :changes) "#3b82f6" "#6b7280")
                      :cursor "pointer"}
              :on {:click [[:ui/ax.set-text-comparison-tab :changes]]}}
             "Endringer"]]
           [:div.tab-content
            {:style {:background "#f8fafc" :padding "1rem" :border-radius "0 0 8px 8px"
                     :border "1px solid #e2e8f0" :min-height "200px"}}

            (case active-tab
              :original
              [:textarea.text-input
               {:value content
                :placeholder "Skriv eller lim inn teksten du vil analysere..."
                :disabled loading?
                :on {:input [[:text/ax.update-content :event/target.value]]}}]
              
              :improved
              [:p {:style {:white-space "pre-wrap" :margin 0 :line-height "1.6"}}
               improved-text]
              
              :changes
              (track-changes-view original-text improved-text state)
              
              ;; Default
              nil)]]
          [:div.improvement-actions
           {:style {:margin-top "0.5rem" :display "flex" :gap "0.5rem"}}
           [:button.btn.btn-primary.btn-small
            {:on {:click [[:text/ax.update-content improved-text]]}}
            "Bruk forbedret tekst"]
           [:button.btn.btn-secondary.btn-small
            {:on {:click [[:analysis/ax.clear]]}}
            "Behold original"]]])
       
       ;; Show normal text input when no improved text is available
       [:textarea.text-input
        {:value content
         :placeholder "Skriv eller lim inn teksten du vil analysere..."
         :disabled loading?
         :on {:input [[:text/ax.update-content :event/target.value]]}}])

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
     
     ;; Show aspect selector only for targeted improvement
     (when (= analysis-type :targeted)
       [:div.control-group
        [:label "Forbedringsaspekt"]
        [:select.select
         {:value (when-let [aspect (:improvement-aspect settings)] (name aspect))
          :disabled loading?
          :on {:change [[:settings/ax.update-improvement-aspect :event/target.value]]}}
         [:option {:value "understanding"} "Forståelse"]
         [:option {:value "findability"} "Finne informasjon"] 
         [:option {:value "usability"} "Brukervennlighet"]
         [:option {:value "adaptation"} "Målgruppetilpasning"]
         [:option {:value "bureaucracy"} "Byråkratispråk"]]])
     
     [:div.control-group
      [:div.checkbox-group
       ;; Only show AI option for comprehensive analysis
       (when (= analysis-type :comprehensive)
         [:div.checkbox-item
          [:input {:type "checkbox"
                   :checked include-llm?
                   :disabled loading?
                   :on {:change [[:settings/ax.toggle-llm]]}}]
          [:label "Inkluder AI-forbedringer"]])
       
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

(defn analysis-results-view [state]
  (let [{:keys [current loading? error]} (:analysis state)]
    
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
                              (get-in current [:analysis :readability :score])
                              (get-in current [:readability :score])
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
                [:div [:strong "Problemer funnet: "] (:total-issues summary)])
              (when (:improvement-type summary)
                [:div [:strong "Forbedring: "] (:improvement-type summary)])
              (when (:targeted-aspect summary)
                [:div [:strong "Målrettet: "] (case (:targeted-aspect summary)
                                                "professional" "Profesjonell språkbruk"
                                                "youth" "Tilpasset ungdom"
                                                "elderly" "Tilpasset eldre"
                                                "general" "Allmennheten"
                                                (:targeted-aspect summary))])
              (when (:execution-time summary)
                (let [seconds (/ (:execution-time summary) 1000.0)
                      formatted-seconds (.toFixed seconds 1)]
                  [:div [:strong "Tid brukt på analysen: "] formatted-seconds " sek"]))
              (when (:no-changes-made summary)
                [:div {:style {:color "#059669" :font-weight "bold"}}
                 "✓ Teksten er allerede tilpasset målgruppen"])]])
          
          
          
          ;; Show basic analysis data if available
          (when-let [analysis (:analysis current)]
            [:div.basic-analysis
             [:h4 "Detaljert analyse"]
             [:div.analysis-details
              (when-let [readability (:readability analysis)]
                [:div
                 [:div [:strong "Lesbarhetspoeng: "] (Math/round (:score readability))]
                 [:div [:strong "Gjennomsnittlig setningslengde: "] (:avg-sentence-length readability) " ord"]
                 [:div [:strong "Gjennomsnittlig ordlengde: "] (.toFixed (:avg-word-length readability) 1) " tegn"]
                 [:div [:strong "Komplekse ord: "] (Math/round (* 100 (:complex-word-ratio readability))) "%"]])
              (when-let [stats (:statistics analysis)]
                [:div {:style {:margin-top "0.5rem"}}
                 [:div [:strong "Setninger: "] (:sentences stats)]
                 [:div [:strong "Ord: "] (:words stats)]])
              (when (seq (:issues analysis))
                [:div {:style {:margin-top "0.5rem"}}
                 [:strong "Problemer funnet:"]
                 (for [issue (:issues analysis)]
                   ^{:key (:type issue)}
                   [:div (str "- " (name (:type issue)) ": " (:count issue))])])]])
          
          (when (:iso-compliance current)
            [:div.iso-compliance
             [:h4 "ISO 24495-1 Samsvar"]
             [:div.compliance-details
              (let [iso (:iso-compliance current)]
                [:div
                 [:div [:strong "Forståelighet: "] (get-in iso [:principles :understand :score]) "/100"]
                 [:div [:strong "Brukervennlighet: "] (get-in iso [:principles :use :score]) "/100"]
                 [:div [:strong "Målgruppetilpasning: "] (get-in iso [:principles :target-adapted :score]) "/100"]])]])
          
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
   [:h5 (case (:type suggestion)
          :word-replacement "Ordbytte"
          :sentence-split "Del setning"
          :passive-to-active "Aktiv form"
          :sentence-reorder "Omorganiser setning"
          :paragraph-split "Del avsnitt"
          :add-headings "Legg til overskrifter"
          :convert-to-list "Bruk lister"
          :reduce-complexity "Reduser kompleksitet"
          :explain-abbreviations "Forklar forkortelser"
          :format-numbers "Formater tall"
          "Forbedring")]
   [:p (:reason suggestion)]
   (when (and (:original suggestion) (:replacement suggestion))
     [:div.suggestion-example
      [:strong "Erstatt: "] [:code (:original suggestion)]
      [:br]
      [:strong "Med: "] [:code (:replacement suggestion)]])
   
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
     ]
    
    [:div.sidebar
     (analysis-controls-view state)
     (analysis-results-view state)
     #_(when (db/should-show-suggestions? state)
       (suggestions-panel-view state))]]])

;; ================================================================================
;; Root App View
;; ================================================================================

(defn app-view [state]
  "Root application view"
  (main-layout-view state))