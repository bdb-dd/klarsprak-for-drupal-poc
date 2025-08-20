(ns digdir.shared.llm-client
  "Shared LLM client instance for all routes"
  (:require [digdir.llm-client :as llm]
            [digdir.llm-modules.orchestrator :as orchestrator]
            [clojure.tools.logging :as log]
            [environ.core :refer [env]]))

;; ================================================================================
;; Singleton LLM Client Instance
;; ================================================================================

(defonce llm-client-instance
  (delay
    (log/info "Creating shared LLM client instance...")
    (let [openai-key (env :openai-api-key)
          anthropic-key (env :anthropic-api-key)]
      (log/info "API keys present - OpenAI:" (boolean openai-key) "Anthropic:" (boolean anthropic-key))
      (let [client (llm/create-multi-provider-client openai-key anthropic-key)]
        (when client
          (log/info "Initializing LLM modules for shared client...")
          (orchestrator/initialize-all-modules! client)
          (log/info "LLM client and modules initialized successfully"))
        client))))

(defn get-client
  "Get the shared LLM client instance"
  []
  @llm-client-instance)

(defn client-available?
  "Check if LLM client is available"
  []
  (boolean (get-client)))

(defn ensure-initialized!
  "Ensure LLM client is initialized (forces deref of delay)"
  []
  (get-client))