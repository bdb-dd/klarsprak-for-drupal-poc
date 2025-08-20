(ns digdir.routes.api
  (:require [compojure.core :refer [defroutes GET POST]]
            [compojure.core :as compojure]
            [digdir.text-quality :as text-quality]
            [digdir.routes.enhanced-api :as enhanced]
            [digdir.routes.llm-api :as llm-api]
            [clojure.tools.logging :as log]))

(defn analyze-text-handler [request]
  (let [body (:body request)
        text (get body :text "")
        language (get body :language "no")]
    (log/debug "analyze-text-handler called with text length:" (count text))
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [analysis (text-quality/check-plain-language text)
              suggestions (text-quality/suggest-simplifications text)]
          (log/debug "Analysis result:" analysis)
          (log/debug "Analysis readability score:" (:readability analysis))
          {:status 200
           :body {:analysis analysis
                  :suggestions suggestions
                  :language language}})
        (catch Exception e
          (log/error e "Error analyzing text")
          {:status 500
           :body {:error "Failed to analyze text"
                  :message (.getMessage e)}})))))

(defn readability-score-handler [request]
  (let [body (:body request)
        text (get body :text "")]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [score (text-quality/calculate-readability-score text)]
          {:status 200
           :body {:readability score}})
        (catch Exception e
          (log/error e "Error calculating readability score")
          {:status 500
           :body {:error "Failed to calculate readability score"
                  :message (.getMessage e)}})))))

(defn suggest-improvements-handler [request]
  (let [body (:body request)
        text (get body :text "")]
    (if (empty? text)
      {:status 400
       :body {:error "Text is required"}}
      (try
        (let [suggestions (text-quality/suggest-simplifications text)]
          {:status 200
           :body {:suggestions suggestions
                  :count (count suggestions)}})
        (catch Exception e
          (log/error e "Error generating suggestions")
          {:status 500
           :body {:error "Failed to generate suggestions"
                  :message (.getMessage e)}})))))

(defroutes basic-routes
  ;; Plain language analysis endpoint (matches Drupal module)
  (POST "/plain-language/analyze" request
    (analyze-text-handler request))
  
  ;; Additional endpoints
  (POST "/readability/score" request
    (readability-score-handler request))
  
  (POST "/suggestions" request
    (suggest-improvements-handler request))
  
  ;; Get configuration/rules
  (GET "/config/rules" []
    {:status 200
     :body text-quality/plain-language-rules}))

;; Combine all routes
(def api-routes
  (compojure/routes basic-routes
                    enhanced/enhanced-routes
                    llm-api/llm-routes))