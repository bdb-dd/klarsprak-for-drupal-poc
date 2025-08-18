(ns digdir.server
  (:gen-class)
  (:require [org.httpkit.server :as http-kit]
            [ring.middleware.defaults :refer [wrap-defaults api-defaults]]
            [ring.middleware.json :refer [wrap-json-response wrap-json-body]]
            [ring.middleware.cors :refer [wrap-cors]]
            [compojure.core :refer [defroutes GET POST]]
            [compojure.route :as route]
            [environ.core :refer [env]]
            [clojure.tools.logging :as log]
            [digdir.routes.api :as api]
            [digdir.middleware :as middleware]))

(defroutes app-routes
  ;; Health check endpoint
  (GET "/health" []
    {:status 200
     :body {:status "ok"
            :service "text-quality-backend"
            :version "0.1.0"}})
  
  ;; V2 Health check endpoint with enhanced info
  (GET "/api/v2/health" []
    {:status 200
     :body {:status "healthy"
            :service "text-quality-backend"
            :version "2.0.0"
            :llm_enabled true
            :modules_loaded 24}})
  
  ;; Mount API routes
  (compojure.core/context "/api/v1" [] api/api-routes)
  
  ;; Mount v2 API routes (same routes, different versioning for compatibility)
  (compojure.core/context "/api/v2" [] api/api-routes)
  
  ;; 404 handler
  (route/not-found
    {:status 404
     :body {:error "Not found"}}))

(def app
  (-> app-routes
      (wrap-json-body {:keywords? true})
      wrap-json-response
      (wrap-cors :access-control-allow-origin [#".*"]
                 :access-control-allow-methods [:get :post :put :delete :options]
                 :access-control-allow-headers ["Content-Type" "Authorization"])
      middleware/wrap-error-handling
      middleware/wrap-request-logging
      (wrap-defaults (-> api-defaults
                         (assoc-in [:security :anti-forgery] false)))))

(defn init []
  (log/info "Initializing text quality backend service..."))

(defn start-server [port]
  (log/info "Starting HTTP server on port" port)
  (http-kit/run-server app {:port port
                           :thread 8
                           :queue-size 512
                           :max-body 10485760})) ; 10MB max body

(defn -main [& args]
  (let [port (Integer/parseInt (or (env :port) "8080"))]
    (init)
    (start-server port)
    (log/info "Server started successfully on port" port)
    ;; Keep the main thread alive
    @(promise)))