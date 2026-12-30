(ns volcano.build-test
  (:require ["fs" :as fs]
            ["os" :as os]
            ["path" :as path]
            [cljs.test :refer [deftest is testing]]
            [clojure.string :as str]
            [volcano.build :as build]))

(deftest build-static-site
  (let [dir (fs/mkdtempSync (path/join (os/tmpdir) "volcano-"))
        resources (str dir "/resources")
        target (str dir "/build")
        read-file (fn [name] (fs/readFileSync (path/join target name) "utf8"))
        config {:resource-dir     resources
                :target-dir       target
                :exclude-files    #{"dev.html"}
                :exclude-dirs     #{"js"}
                :routes           ["" [["/index.html" :home] ["/contact" :contact] ["/snippet" :snippet]]]
                :default-template [:html {:lang "en"} [:head [:script :script/send]] [:body :volcano/hiccups]]
                :scripts          [:script/send]
                :resources        {:script/send ["function send() { return 1 < 2; }"]}
                :pages            {:home    {:hiccups [[:h1 "A & B"] [:button {:volcanoonclick "send()"} "Send"]]}
                                   :contact {:output-path "/contact.html"
                                             :template    [:html [:body :volcano/hiccups]]
                                             :hiccups     [[:p "Contact"]]
                                             :doctype     false}
                                   :snippet {:template [:strong :volcano/hiccups]
                                             :hiccups  ["Hello"]}}}]
    (try
      (fs/mkdirSync (path/join resources "js") #js{:recursive true})
      (fs/writeFileSync (path/join resources "js/main.js") "dev")
      (fs/writeFileSync (path/join resources "dev.html") "preview")
      (fs/writeFileSync (path/join resources "main.css") "body {}")
      (build/build-web! config)
      (testing "Only production assets are copied alongside generated pages"
        (is (= #{"index.html" "contact.html" "snippet" "main.css"} (set (fs/readdirSync target))))
        (is (= "body {}" (read-file "main.css"))))
      (testing "The default document escapes text and preserves inline JavaScript"
        (let [home (read-file "index.html")]
          (is (str/starts-with? home "<!DOCTYPE html>\n<html lang=\"en\">"))
          (is (str/includes? home "<h1>A &amp; B</h1>"))
          (is (str/includes? home "<script>function send() { return 1 < 2; }</script>"))
          (is (str/includes? home "<button onclick=\"send()\">Send</button>"))))
      (testing "Pages can override the template, output path and doctype or render a fragment"
        (is (= "<html><body><p>Contact</p></body></html>" (read-file "contact.html")))
        (is (= "<strong>Hello</strong>" (read-file "snippet"))))
      (testing "Rebuilding removes obsolete pages and respects page overrides of the site defaults"
        (build/build-web! (-> config
                              (update :pages dissoc :snippet)
                              (assoc :doctype false)
                              (assoc-in [:pages :contact :doctype] true)))
        (is (not (fs/existsSync (path/join target "snippet"))))
        (is (str/starts-with? (read-file "index.html") "<html lang=\"en\">"))
        (is (= "<!DOCTYPE html>\n<html><body><p>Contact</p></body></html>" (read-file "contact.html"))))
      (finally
        (fs/rmSync dir #js{:recursive true})))))
