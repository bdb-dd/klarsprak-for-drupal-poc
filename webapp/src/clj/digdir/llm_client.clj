(ns digdir.llm-client
  "Multi-provider LLM client supporting OpenAI and Anthropic"
  (:require [clojure.string :as str]
            [clojure.core.async :as async]
            [clojure.tools.logging :as log]
            [clj-http.client :as http]
            [cheshire.core :as json]))

;; ================================================================================
;; Configuration
;; ================================================================================

(def config
  {:openai {:api-url "https://api.openai.com/v1/chat/completions"
            :model "gpt-4o"  ; Will use GPT-5 when available
            ;; :max-tokens 2000 ; no max!
            :temperature 0.3}
   :anthropic {:api-url "https://api.anthropic.com/v1/messages"
               :model "claude-3-5-sonnet-20241022"
              ;;  :max-tokens 2000 ; no max!
               :temperature 0.3}
   :cache {:ttl-seconds 3600
           :max-entries 1000}
   :retry {:max-attempts 3
           :backoff-ms 1000}})

;; ================================================================================
;; Cache Implementation
;; ================================================================================

(defonce response-cache (atom {}))

(defn cache-key
  "Generate cache key for request"
  [provider prompt context]
  (str provider "-" (hash [prompt context])))

(defn get-cached
  "Get cached response if available and not expired"
  [key]
  (let [entry (get @response-cache key)]
    (when entry
      (let [age-ms (- (System/currentTimeMillis) (:timestamp entry))
            ttl-ms (* 1000 (:ttl-seconds config))]
        (when (< age-ms ttl-ms)
          (:response entry))))))

(defn cache-response
  "Cache a response"
  [key response]
  (swap! response-cache assoc key
         {:response response
          :timestamp (System/currentTimeMillis)})
  ;; Cleanup old entries if cache is too large
  (when (> (count @response-cache) (:max-entries (:cache config)))
    (let [sorted-entries (sort-by #(:timestamp (val %)) @response-cache)
          to-remove (take (/ (:max-entries (:cache config)) 2) sorted-entries)]
      (swap! response-cache #(apply dissoc % (map first to-remove))))))

;; ================================================================================
;; Protocol Definition
;; ================================================================================

(defprotocol LLMProvider
  "Protocol for LLM providers"
  (generate-suggestion [this prompt context]
    "Generate a suggestion based on prompt and context")
  (rewrite-text [this text target-audience]
    "Rewrite text for a specific target audience")
  (explain-concept [this concept reading-level]
    "Explain a concept at a specific reading level")
  (improve-clarity [this text issues]
    "Improve text clarity based on identified issues"))

;; ================================================================================
;; OpenAI Implementation
;; ================================================================================

(defrecord OpenAIClient [api-key]
  LLMProvider

  (generate-suggestion [this prompt context]
    (when-not api-key
      (log/error "OpenAI API key is null")
      (throw (IllegalStateException. "OpenAI API key is not configured")))
    (when-not prompt
      (log/error "Prompt is null")
      (throw (IllegalArgumentException. "Prompt cannot be null")))
    (let [cache-k (cache-key :openai prompt context)]
      (or (get-cached cache-k)
          (let [system-prompt "Du er en ekspert på klarspråk og norsk språk. 
                              Gi konkrete, praktiske forslag for å forbedre teksten. 
                              Svar alltid på norsk."
                user-prompt (str "Kontekst: " context "\n\n" prompt)
                request-body {:model (get-in config [:openai :model])
                              :messages [{:role "system" :content system-prompt}
                                         {:role "user" :content user-prompt}]
                              :max_tokens (get-in config [:openai :max-tokens])
                              :temperature (get-in config [:openai :temperature])}
                _ (log/debug "OpenAI request body:" request-body)
                response (try
                          (http/post (get-in config [:openai :api-url])
                                    {:headers {"Authorization" (str "Bearer " api-key)
                                               "Content-Type" "application/json"}
                                     :body (json/generate-string request-body)
                                     :throw-exceptions false})
                          (catch Exception e
                            (log/error "Failed to make OpenAI request:" e)
                            (throw e)))]
            (if (= 200 (:status response))
              (let [result (-> response
                               :body
                               json/parse-string
                               (get-in ["choices" 0 "message" "content"]))]
                (cache-response cache-k result)
                result)
              (do
                (log/error "OpenAI API error:" (:status response) (:body response))
                nil))))))

  (rewrite-text [this text target-audience]
    (let [prompt (str "Skriv om følgende tekst for målgruppen '" target-audience
                      "':\n\n" text)]
      (generate-suggestion this prompt "Fokuser på klarspråk og tilpasning til målgruppen.")))

  (explain-concept [this concept reading-level]
    (let [prompt (str "Forklar konseptet '" concept
                      "' på en enkel måte for lesenivå: " reading-level)]
      (generate-suggestion this prompt "Bruk enkle ord og korte setninger.")))

  (improve-clarity [this text issues]
    (if (and issues (seq issues))
      (let [issues-str (str/join "\n- " (map :description issues))
            prompt (str "Forbedre følgende tekst basert på disse problemene:\n- "
                        issues-str "\n\nTekst:\n" text)]
        (generate-suggestion this prompt "Fokuser på å løse de identifiserte problemene."))
      ;; No specific issues provided, do general improvement
      (generate-suggestion this 
                          (str "Forbedre følgende tekst for bedre klarhet og lesbarhet:\n\n" text)
                          "Fokuser på klarspråk og enkel forståelse."))))

;; ================================================================================
;; Anthropic Implementation
;; ================================================================================

(defrecord AnthropicClient [api-key]
  LLMProvider
  
  (generate-suggestion [this prompt context]
    (when-not api-key
      (log/error "Anthropic API key is null")
      (throw (IllegalStateException. "Anthropic API key is not configured")))
    (when-not prompt
      (log/error "Prompt is null")
      (throw (IllegalArgumentException. "Prompt cannot be null")))
    (let [cache-k (cache-key :anthropic prompt context)]
      (or (get-cached cache-k)
          (let [system-prompt "Du er en ekspert på klarspråk og norsk språk. 
                              Gi konkrete, praktiske forslag for å forbedre teksten. 
                              Svar alltid på norsk."
                request-body {:model (get-in config [:anthropic :model])
                             :system system-prompt
                             :messages [{:role "user" 
                                        :content (str "Kontekst: " context "\n\n" prompt)}]
                             :max_tokens (get-in config [:anthropic :max-tokens])
                             :temperature (get-in config [:anthropic :temperature])}
                response (http/post (get-in config [:anthropic :api-url])
                                  {:headers {"x-api-key" api-key
                                           "anthropic-version" "2023-06-01"
                                           "Content-Type" "application/json"}
                                   :body (json/generate-string request-body)
                                   :throw-exceptions false})]
            (if (= 200 (:status response))
              (let [result (-> response
                              :body
                              json/parse-string
                              (get-in ["content" 0 "text"]))]
                (cache-response cache-k result)
                result)
              (do
                (log/error "Anthropic API error:" (:status response) (:body response))
                nil))))))
  
  (rewrite-text [this text target-audience]
    (let [prompt (str "Skriv om følgende tekst for målgruppen '" target-audience 
                     "':\n\n" text)]
      (generate-suggestion this prompt "Fokuser på klarspråk og tilpasning til målgruppen.")))
  
  (explain-concept [this concept reading-level]
    (let [prompt (str "Forklar konseptet '" concept 
                     "' på en enkel måte for lesenivå: " reading-level)]
      (generate-suggestion this prompt "Bruk enkle ord og korte setninger.")))
  
  (improve-clarity [this text issues]
    (if (and issues (seq issues))
      (let [issues-str (str/join "\n- " (map :description issues))
            prompt (str "Forbedre følgende tekst basert på disse problemene:\n- "
                        issues-str "\n\nTekst:\n" text)]
        (generate-suggestion this prompt "Fokuser på å løse de identifiserte problemene."))
      ;; No specific issues provided, do general improvement
      (generate-suggestion this 
                          (str "Forbedre følgende tekst for bedre klarhet og lesbarhet:\n\n" text)
                          "Fokuser på klarspråk og enkel forståelse."))))

;; ================================================================================
;; Multi-Provider Client with Fallback
;; ================================================================================

(defrecord MultiProviderClient [providers]
  LLMProvider
  
  (generate-suggestion [this prompt context]
    (loop [remaining-providers providers
           errors []]
      (if (empty? remaining-providers)
        (do
          (log/error "All LLM providers failed:" errors)
          {:error "All providers failed"
           :errors errors})
        (let [provider (first remaining-providers)
              result (try
                      (generate-suggestion provider prompt context)
                      (catch Exception e
                        (log/warn "Provider failed:" (.getMessage e))
                        nil))]
          (if result
            result
            (recur (rest remaining-providers)
                   (conj errors {:provider (str (type provider))
                                :error "Failed to generate"})))))))
  
  (rewrite-text [this text target-audience]
    (loop [remaining-providers providers]
      (when (seq remaining-providers)
        (let [provider (first remaining-providers)
              result (try
                      (rewrite-text provider text target-audience)
                      (catch Exception e nil))]
          (or result (recur (rest remaining-providers)))))))
  
  (explain-concept [this concept reading-level]
    (loop [remaining-providers providers]
      (when (seq remaining-providers)
        (let [provider (first remaining-providers)
              result (try
                      (explain-concept provider concept reading-level)
                      (catch Exception e nil))]
          (or result (recur (rest remaining-providers)))))))
  
  (improve-clarity [this text issues]
    (loop [remaining-providers providers]
      (when (seq remaining-providers)
        (let [provider (first remaining-providers)
              result (try
                      (improve-clarity provider text issues)
                      (catch Exception e nil))]
          (or result (recur (rest remaining-providers))))))))

;; ================================================================================
;; Factory Functions
;; ================================================================================

(defn create-openai-client
  "Create an OpenAI client"
  [api-key]
  (when api-key
    (->OpenAIClient api-key)))

(defn create-anthropic-client
  "Create an Anthropic client"
  [api-key]
  (when api-key
    (->AnthropicClient api-key)))

(defn create-multi-provider-client
  "Create a multi-provider client with fallback"
  [openai-key anthropic-key]
  (let [openai-client (when openai-key (create-openai-client openai-key))
        anthropic-client (when anthropic-key (create-anthropic-client anthropic-key))
        providers (cond-> []
                    openai-client (conj openai-client)
                    anthropic-client (conj anthropic-client))]
    (when (empty? providers)
      (log/warn "No LLM providers configured - API keys not found"))
    (if (empty? providers)
      nil  ;; Return nil if no providers available
      (->MultiProviderClient providers))))

;; ================================================================================
;; Specialized Functions for Klarspråk
;; ================================================================================

(defn convert-passive-to-active
  "Use LLM to convert passive voice to active"
  [client sentence]
  (generate-suggestion client
                      (str "Skriv om følgende setning fra passiv til aktiv form: " sentence)
                      "Behold betydningen, men gjør setningen mer direkte."))

(defn simplify-bureaucratic-text
  "Use LLM to simplify bureaucratic language"
  [client text]
  (when-not client
    (log/error "LLM client is null in simplify-bureaucratic-text")
    (throw (IllegalArgumentException. "LLM client cannot be null")))
  (when-not text
    (log/error "Text is null in simplify-bureaucratic-text")
    (throw (IllegalArgumentException. "Text cannot be null")))
  (generate-suggestion client
                      (str "Forenkle følgende byråkratiske tekst til klarspråk: " text)
                      "Bruk enkle, vanlige ord. Unngå faguttrykk."))

(defn create-summary
  "Use LLM to create a clear summary"
  [client text max-words]
  (generate-suggestion client
                      (str "Lag et klart sammendrag på maksimalt " max-words 
                           " ord av følgende tekst: " text)
                      "Fokuser på hovedbudskapet. Bruk klarspråk."))

(defn adapt-for-audience
  "Adapt text for specific audience"
  [client text audience-profile]
  (let [profile-key (if (keyword? audience-profile)
                      audience-profile
                      (keyword audience-profile))
        profile-desc (case profile-key
                      :youth "ungdom 13-18 år"
                      :elderly "eldre over 70 år"
                      :immigrants "personer med norsk som andrespråk"
                      :professional "fagpersoner"
                      :general "allmennheten"
                      ;; Default fallback
                      "allmennheten")]
    (rewrite-text client text profile-desc)))

;; ================================================================================
;; Batch Processing
;; ================================================================================

(defn process-suggestions-batch
  "Process multiple suggestions in parallel"
  [client suggestions]
  (let [results-chan (async/chan)
        process-fn (fn [suggestion]
                    (async/go
                      (let [result (case (:type suggestion)
                                    :passive-to-active
                                    (convert-passive-to-active client (:original suggestion))
                                    
                                    :simplify
                                    (simplify-bureaucratic-text client (:original suggestion))
                                    
                                    :explain
                                    (explain-concept client (:concept suggestion) :basic)
                                    
                                    nil)]
                        (async/>! results-chan
                                 (assoc suggestion :llm-suggestion result)))))]
    ;; Start processing all suggestions
    (doseq [suggestion suggestions]
      (process-fn suggestion))
    
    ;; Collect results
    (loop [results []
           remaining (count suggestions)]
      (if (zero? remaining)
        results
        (let [result (async/<!! results-chan)]
          (recur (conj results result)
                 (dec remaining)))))))

;; ================================================================================
;; Cost Estimation
;; ================================================================================

(defn estimate-cost
  "Estimate API cost for processing text"
  [text provider]
  (let [tokens (/ (count text) 4)  ; Rough estimate
        cost-per-1k-tokens (case provider
                             :openai 0.03  ; GPT-4 estimate
                             :anthropic 0.025  ; Claude estimate
                             0.03)]
    {:estimated-tokens tokens
     :estimated-cost (* (/ tokens 1000) cost-per-1k-tokens)
     :currency "USD"}))