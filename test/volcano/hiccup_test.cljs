(ns volcano.hiccup-test
  (:require [cljs.test :refer [deftest is testing]]
            [volcano.hiccup :as hiccup]))

(deftest expand-resources
  (let [resources {:header [[:h1 :title] [:p "Welcome"]]
                   :title  ["Volcano"]}]
    (is (= [:main [:h1 "Volcano"] [:p "Welcome"] [:p "One"] [:p "Two"]]
           (hiccup/expand-resources resources #{} [:main :header nil (for [s ["One" "Two"]] [:p s])])))))

(deftest replace-paths
  (let [page [:main [:a {:href "/guide/next.html"} "Next"] [:img {:src "/img/logo.svg"}]]
        route "/guide/index.html"]
    (testing "Relative paths account for the shared directory"
      (is (= [:main [:a {:href "next.html"} "Next"] [:img {:src "../img/logo.svg"}]]
             (hiccup/replace-paths route {:relative-paths true} page))))
    (testing "A deployment prefix applies to links and images"
      (is (= [:main [:a {:href "/docs/guide/next.html"} "Next"] [:img {:src "/docs/img/logo.svg"}]]
             (hiccup/replace-paths route {:path-prefix "/docs/"} page))))
    (testing "External URLs, fragments and relative paths remain unchanged"
      (let [links [:nav [:a {:href "https://orgpad.com"}] [:a {:href "#top"}] [:img {:src "logo.svg"}]]]
        (is (= links (hiccup/replace-paths route {:relative-paths true} links)))
        (is (= links (hiccup/replace-paths route {:path-prefix "/docs/"} links)))))))
