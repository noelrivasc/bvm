(defproject bvm "0.1.0-SNAPSHOT"
  :description "A collection of generative art sketches, written in Clojure, rendered with Skia, and inspired by the work of Vera Molnár."
  :url "http://noelr.dev"
  :license {:name "CC BY-NC-SA 4.0: Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International"
            :url "https://creativecommons.org/licenses/by-nc-sa/4.0/"}
  :dependencies [[org.clojure/clojure "1.12.5"]
                 ;; Skia bindings (shared Java classes + native library for Apple Silicon)
                 [io.github.humbleui/skija-shared "0.143.18"]
                 [io.github.humbleui/skija-macos-arm64 "0.143.18"]
                 [nrepl "1.3.1"]
                 [com.bhauman/rebel-readline "0.1.11"]
                 [com.bhauman/rebel-readline-nrepl "0.1.11"]
                 [org.clojure/test.check "1.1.1"]
                 ;; CLI options helper
                 [org.clojure/tools.cli "1.4.256"]]
  :jvm-opts ["--enable-native-access=ALL-UNNAMED"]
  :plugins [[cider/cider-nrepl "0.52.1"]]
  :repl-options {:repl-middleware ["cider.nrepl/cider-middleware"]})
