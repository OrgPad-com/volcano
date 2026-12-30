(defproject orgpad/volcano "0.2.2"
  :description "Static web generator with hot-code reloading in development"
  :url "https://github.com/OrgPad-com/volcano"
  :license {:name "The MIT License"
            :url  "http://opensource.org/licenses/MIT"}
  :dependencies [[org.clojure/clojurescript "1.12.145" :scope "provided"]
                 [bidi "2.1.6"]
                 [reagent "1.1.1"]
                 [venantius/accountant "0.2.5"]]
  :min-lein-version "2.5.3"
  :source-paths ["src"]
  :deploy-repositories [["clojars" {:sign-releases false
                                    :url           "https://clojars.org/repo"}]])