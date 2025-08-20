(ns digdir.middleware
  (:require [clojure.tools.logging :as log]
            [cheshire.core :as json]))

(defn wrap-error-handling
  "Middleware to handle exceptions and return JSON error responses"
  [handler]
  (fn [request]
    (try
      (handler request)
      (catch Exception e
        (log/error e "Unhandled exception processing request")
        {:status 500
         :body {:error "Internal server error"
                :message (.getMessage e)}}))))

(defn wrap-request-logging
  "Middleware to log incoming requests"
  [handler]
  (fn [request]
    (let [start (System/currentTimeMillis)
          method (:request-method request)
          uri (:uri request)]
      (log/info (str "Started " (name method) " " uri))
      (let [response (handler request)
            duration (- (System/currentTimeMillis) start)]
        (log/info (str "Completed " (name method) " " uri 
                      " " (:status response) " in " duration "ms"))
        response))))

(defn wrap-content-type
  "Ensure JSON content type for responses"
  [handler]
  (fn [request]
    (let [response (handler request)]
      (if (get-in response [:headers "Content-Type"])
        response
        (assoc-in response [:headers "Content-Type"] "application/json; charset=utf-8")))))