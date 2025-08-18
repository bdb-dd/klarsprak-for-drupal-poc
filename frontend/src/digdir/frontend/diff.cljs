(ns digdir.frontend.diff
  "Word-level diff algorithm for Track Changes display"
  (:require [clojure.string :as str]))

;; ================================================================================
;; Diff Types
;; ================================================================================

(defn create-change [type words metadata]
  {:type type           ; :unchanged, :deleted, :added
   :words words         ; vector of words
   :text (str/join " " words)
   :metadata metadata}) ; change reason/type

;; ================================================================================
;; Tokenization
;; ================================================================================

(defn tokenize-words-with-spaces [text]
  "Split text into words and spaces, preserving exact formatting"
  (when text
    (vec (re-seq #"\S+|\s+" text))))

(defn tokenize-words [text]
  "Split text into words only, for diff comparison"
  (when text
    (->> (str/split text #"\s+")
         (remove str/blank?)
         vec)))

(defn tokenize-sentences [text]
  "Split text into sentences, handling Norwegian sentence endings"
  (when text
    (->> (str/split text #"[.!?]+\s*")
         (map str/trim)
         (remove str/blank?)
         vec)))

;; ================================================================================
;; Generic Diff Algorithm (Works for Words or Sentences)
;; ================================================================================

(defn longest-common-subsequence
  "Find longest common subsequence of tokens (words or sentences)"
  [tokens1 tokens2]
  (let [m (count tokens1)
        n (count tokens2)
        dp (vec (repeat (inc m) (vec (repeat (inc n) 0))))]
    
    (loop [i 1, dp dp]
      (if (> i m)
        dp
        (recur (inc i)
               (loop [j 1, dp dp]
                 (if (> j n)
                   dp
                   (recur (inc j)
                          (if (= (get tokens1 (dec i)) (get tokens2 (dec j)))
                            (assoc-in dp [i j] (inc (get-in dp [(dec i) (dec j)])))
                            (assoc-in dp [i j] (max (get-in dp [(dec i) j])
                                                   (get-in dp [i (dec j)]))))))))))))

(defn backtrack-lcs
  "Backtrack to find the actual LCS"
  [tokens1 tokens2 dp]
  (let [m (count tokens1)
        n (count tokens2)]
    (loop [i m, j n, lcs []]
      (cond
        (or (zero? i) (zero? j)) lcs
        (= (get tokens1 (dec i)) (get tokens2 (dec j)))
        (recur (dec i) (dec j) (cons {:token (get tokens1 (dec i)) :i1 (dec i) :i2 (dec j)} lcs))
        
        (> (get-in dp [(dec i) j]) (get-in dp [i (dec j)]))
        (recur (dec i) j lcs)
        
        :else
        (recur i (dec j) lcs)))))

;; ================================================================================
;; Diff Generation
;; ================================================================================

(defn generate-generic-diff
  "Generate diff between tokenized arrays"
  [tokens1 tokens2 separator]
  (let [create-change-fn (fn [type tokens metadata]
                          {:type type
                           :words tokens
                           :text (str/join separator tokens)
                           :metadata metadata})]
    
    (if (or (empty? tokens1) (empty? tokens2))
      ;; Handle edge cases
      (cond
        (and (empty? tokens1) (empty? tokens2)) []
        (empty? tokens1) [(create-change-fn :added tokens2 "Text added")]
        (empty? tokens2) [(create-change-fn :deleted tokens1 "Text removed")]
        :else [])
      
      ;; Generate diff using LCS
      (let [dp (longest-common-subsequence tokens1 tokens2)
            lcs (backtrack-lcs tokens1 tokens2 dp)]
        
        (loop [changes []
               pos1 0, pos2 0
               lcs-remaining lcs]
          
          (if (empty? lcs-remaining)
            ;; Handle remaining tokens
            (cond-> changes
              (< pos1 (count tokens1))
              (conj (create-change-fn :deleted (subvec tokens1 pos1) "Text removed"))
              
              (< pos2 (count tokens2))
              (conj (create-change-fn :added (subvec tokens2 pos2) "Text added")))
            
            ;; Process next LCS match
            (let [{:keys [token i1 i2]} (first lcs-remaining)]
              (cond-> changes
                ;; Add deleted tokens before match
                (< pos1 i1)
                (conj (create-change-fn :deleted (subvec tokens1 pos1 i1) "Text removed"))
                
                ;; Add added tokens before match
                (< pos2 i2)
                (conj (create-change-fn :added (subvec tokens2 pos2 i2) "Text added"))
                
                ;; Add the unchanged token
                true
                (conj (create-change-fn :unchanged [token] "Unchanged"))
                
                ;; Continue with next match
                true
                (as-> changes* (recur changes* (inc i1) (inc i2) (rest lcs-remaining)))))))))))

;; ================================================================================
;; Group Consecutive Changes (Microsoft Word Style)
;; ================================================================================

(defn is-whitespace? [text]
  "Check if text is only whitespace"
  (and text (re-matches #"\s+" text)))

(defn group-document-changes
  "Group changes by document source (deletions together, additions together)"
  [changes]
  (loop [remaining changes
         result []]
    (if (empty? remaining)
      result
      (let [current (first remaining)]
        (cond
          ;; Handle unchanged text that isn't just whitespace - add as-is
          (and (= (:type current) :unchanged) 
               (not (is-whitespace? (:text current))))
          (recur (rest remaining) (conj result current))
          
          ;; Handle change blocks - collect consecutive deletions and additions
          (#{:deleted :added} (:type current))
          (let [;; Find all consecutive deletions and additions, including intervening whitespace
                change-block (take-while 
                              #(or (#{:deleted :added} (:type %))
                                   (and (= (:type %) :unchanged) 
                                        (is-whitespace? (:text %))))
                              remaining)
                rest-after-block (drop (count change-block) remaining)
                
                ;; Simple approach: extract all deletions and additions with their spaces
                deletion-and-space-items (filter (fn [item]
                                                   (or (= (:type item) :deleted)
                                                       (and (= (:type item) :unchanged)
                                                            (is-whitespace? (:text item))
                                                            ;; Only include whitespace between deletions
                                                            (some (fn [next-item] (= (:type next-item) :deleted))
                                                                  (take 3 (drop (.indexOf change-block item) change-block))))))
                                                change-block)
                addition-and-space-items (filter (fn [item]
                                                   (or (= (:type item) :added)
                                                       (and (= (:type item) :unchanged)
                                                            (is-whitespace? (:text item))
                                                            ;; Only include whitespace between additions
                                                            (some (fn [next-item] (= (:type next-item) :added))
                                                                  (take 3 (drop (.indexOf change-block item) change-block))))))
                                                change-block)
                
                deletion-text (apply str (map :text deletion-and-space-items))
                addition-text (apply str (map :text addition-and-space-items))
                
                ;; Build the spans with preserved spacing
                deletion-span (when (not (empty? deletion-text))
                               {:type :deleted
                                :words (mapcat :words (filter #(= (:type %) :deleted) change-block))
                                :text deletion-text
                                :metadata "Text removed"})
                addition-span (when (not (empty? addition-text))
                               {:type :added
                                :words (mapcat :words (filter #(= (:type %) :added) change-block))
                                :text addition-text
                                :metadata "Text added"})]
            
            ;; Add the grouped spans and continue
            (recur rest-after-block
                   (cond-> result
                     deletion-span (conj deletion-span)
                     addition-span (conj addition-span))))
          
          ;; Handle standalone whitespace (pass through)
          (and (= (:type current) :unchanged) 
               (is-whitespace? (:text current)))
          (recur (rest remaining) (conj result current))
          
          :else
          (recur (rest remaining) (conj result current)))))))

(defn group-consecutive-changes
  "Group consecutive changes of the same type, like Microsoft Word"
  [changes]
  (group-document-changes changes))

(defn generate-word-diff
  "Generate word-level diff between original and improved text"
  [original-text improved-text]
  (let [;; First do a clean word comparison without spaces
        clean-words1 (tokenize-words original-text)
        clean-words2 (tokenize-words improved-text)
        word-changes (generate-generic-diff clean-words1 clean-words2 " ")
        
        ;; Then reconstruct with original spacing by mapping back to space-preserved tokens
        spaced-words1 (tokenize-words-with-spaces original-text)
        spaced-words2 (tokenize-words-with-spaces improved-text)]
    
    ;; For now, let's use the space-preserved approach but see if grouping helps
    (generate-generic-diff spaced-words1 spaced-words2 "")))

(defn generate-sentence-diff
  "Generate sentence-level diff between original and improved text"
  [original-text improved-text]
  (let [sentences1 (tokenize-sentences original-text)
        sentences2 (tokenize-sentences improved-text)]
    (generate-generic-diff sentences1 sentences2 ". ")))

;; ================================================================================
;; Main Diff Functions
;; ================================================================================

(defn diff-texts
  "Generate grouped word-level diff between texts"
  [original-text improved-text]
  (let [raw-changes (generate-word-diff original-text improved-text)
        grouped-changes (group-consecutive-changes raw-changes)]
    ;; Debug logging
    (when js/goog.DEBUG
      (js/console.log "Raw word changes:" (clj->js raw-changes))
      (js/console.log "Grouped word changes:" (clj->js grouped-changes)))
    (->> grouped-changes
         (remove #(and (= (:type %) :unchanged) (empty? (:words %)))))))

(defn diff-texts-by-sentences
  "Generate grouped sentence-level diff between texts"
  [original-text improved-text]
  (->> (generate-sentence-diff original-text improved-text)
       group-consecutive-changes
       (remove #(and (= (:type %) :unchanged) (empty? (:words %))))))