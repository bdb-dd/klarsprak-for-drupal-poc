(ns build
  (:require [clojure.tools.build.api :as b]
            [clojure.java.shell :as shell]))

(def lib 'digdir/klarsprak-for-drupal)
(def version "1.0.0")
(def class-dir "target/classes")
(def uber-file (format "target/%s-%s-standalone.jar" (name lib) version))

;; Clean target directory
(defn clean [_]
  (b/delete {:path "target"})
  (b/delete {:path "resources/public/js"}))

;; Build frontend with Shadow CLJS
(defn build-frontend [_]
  (println "Building frontend with Shadow CLJS...")
  (let [result (shell/sh "npx" "shadow-cljs" "release" "app")]
    (println (:out result))
    (when-not (zero? (:exit result))
      (println "Frontend build failed:" (:err result))
      (System/exit 1))))

;; Build uberjar with backend and frontend
(defn uber [_]
  (clean nil)
  
  ;; First build the frontend
  (build-frontend nil)
  
  ;; Then build the backend uberjar
  (println "Building backend uberjar...")
  (let [basis (b/create-basis {:project "deps.edn"})]
    (b/copy-dir {:src-dirs ["src/clj" "src/cljc" "resources"]
                 :target-dir class-dir})
    (b/compile-clj {:basis basis
                    :ns-compile '[digdir.server]
                    :class-dir class-dir})
    (b/uber {:class-dir class-dir
             :uber-file uber-file
             :basis basis
             :main 'digdir.server}))
  (println "Build complete:" uber-file))

;; Development build (frontend only)
(defn dev [_]
  (println "Starting Shadow CLJS watch...")
  (shell/sh "npx" "shadow-cljs" "watch" "app"))