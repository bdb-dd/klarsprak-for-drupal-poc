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
;; Group Consecutive Changes
;; ================================================================================

(defn group-consecutive-changes
  "Group consecutive changes of the same type, like Microsoft Word"
  [changes]
  (reduce (fn [grouped change]
            (let [last-change (peek grouped)]
              (if (and last-change 
                      (= (:type last-change) (:type change))
                      (not= (:type change) :unchanged))
                ;; Merge with previous change of same type
                (conj (pop grouped)
                      (-> last-change
                          (update :words into (:words change))
                          (update :text #(str % (:text change)))))
                ;; Add as new change
                (conj grouped change))))
          []
          changes))

(defn generate-word-diff
  "Generate word-level diff between original and improved text"
  [original-text improved-text]
  (let [words1 (tokenize-words-with-spaces original-text)
        words2 (tokenize-words-with-spaces improved-text)]
    (generate-generic-diff words1 words2 "")))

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
  (->> (generate-word-diff original-text improved-text)
       group-consecutive-changes
       (remove #(and (= (:type %) :unchanged) (empty? (:words %))))))

(defn diff-texts-by-sentences
  "Generate grouped sentence-level diff between texts"
  [original-text improved-text]
  (->> (generate-sentence-diff original-text improved-text)
       group-consecutive-changes
       (remove #(and (= (:type %) :unchanged) (empty? (:words %))))))