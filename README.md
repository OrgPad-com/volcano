# Building static web with hot-code reloading

![Volcano](doc/volcano.png)

[![Clojars Project](https://img.shields.io/clojars/v/orgpad/volcano.svg)](https://clojars.org/orgpad/volcano)

> Remind me that the most fertile lands were built by the fires of volcanoes.”
> ― Andrea Gibson, The Madness Vase

**Breaking change:** *Since the version 0.2.0, we use NodeJS and server-side rendering with React and Reagent to build
static HTML files for production. There are multiple reasons. Builds with NodeJS are much faster. Further, we use the
same library for rendering in development and in production. This removes a lot of random differences.
**Consult the changes below.***

Well, we really love hot-code reloading while developing single page applications (SPA) in ClojureScript. It was
introduced by Figwheel, and well, if you haven't seen these amazing videos you should watch them:
[Figwheel introduction](https://www.youtube.com/watch?v=j-kj2qwJa_E) and
[coding Flappy Bird](https://www.youtube.com/watch?v=KZjFVdU8VLI). We mean it, you should go to watch them right now!
In [OrgPad](https://orgpad.com), we were happily using this in development and didn't even have data persistence for the
first two months.

We wanted to rebuild our [landing page](https://orgpad.com/l/intro). The requirements are that it should consist of a
few static webpages linked together, with the minimum amount of Javascript and CSS, so they load really fast even on a
slow mobile connection. We wanted to use Clojure(Script) to be able to connect them to the rest of our codebase. So we
were originally generating HTML using [Hiccup library](https://github.com/weavejester/hiccup). You do a change, you
reload the file in REPL, then you reload the browser, and you see the result. It's incredibly slow and tedious if you
are used to instant code reloading from your SPA. If you use CSS generators such as
[Less](https://github.com/montoux/lein-less) or [Garden](https://github.com/noprompt/lein-garden), you also have to
reload the browser after every change.

We were looking into existing Clojure solutions: [Stasis](https://github.com/magnars/stasis),
[Oz](https://github.com/metasoarous/oz), and a few others. They were either build for a different purpose:
generating large webs, generating easy blogs, scientific visualizations. They were difficult to set up. They were either
very restrictive or just giving a few functions which you should use to build your own infrastructure. Hot-code
reloading and auto-updating of CSS files which we wanted was not included. Therefore, we build Volcano which is a
microframework for generating static web. If you are familiar with Clojure(Script), you should get it running in 5
minutes.

## How it works

You just write a single config map describing your entire website. Each page is a sequence of data in Hiccup format. In
development, Volcano runs your Web as an SPA using ClojureScript, [Shadow-cljs](http://shadow-cljs.org/) and
[Reagent](https://github.com/reagent-project/reagent). When you do any changes to the config map, you see them
immediately. For production, Volcano builds static HTML files of your Web using server-side rendering with
ClojureScript, NodeJS, React and Reagent.

## Quick start

You can use [Volcano Leiningen template](https://github.com/OrgPad-com/volcano-template) to quickly start a static
website project:

```shell script
lein new volcano <project-name>
```

Use optional `+less` or `+garden` for CSS generators. You will get a project with two example pages and all
configuration needed to run Volcano. Consult the generated README.md.

## Setting up on your own

Next, we explain how to setup Volcano as part of your existing project. You can consult `example` directory in this
repository. First, include this dependency into your project:

[![Clojars Project](http://clojars.org/orgpad/volcano/latest-version.svg)](http://clojars.org/orgpad/volcano)

### Defining website config

Define the site in `src/my_web/config.cljs`. This example loads the counter script from
`src/my_web/counter.js`, which you can copy from [the example](src/volcano/example/counter.js).

```clojure
(ns my-web.config
  (:require [bidi.bidi :as b]
            [shadow.resource :as resource]))

(def routes
  ["" [["/index.html" :page/index]
       ["/contact.html" :page/contact]]])

(defn index []
  (list
    [:h1.colored "Index"]
    [:img {:width  747
           :height 454
           :src    "/img/volcano.png"}]
    [:div {:style {:color "green"}} "Some introductory text: "
     [:a {:href (b/path-for routes :page/contact)} "Go to contacts"]]
    [:div
     [:button {:on-click       #(js/incrementCounter)
               :volcanoonclick "incrementCounter()"}
      "Click me!"]
     [:span#counter "Button not yet clicked!"]]
    [:ul
     (for [index (range 10)]
       [:li "Element " (inc index)])]))

(defn contact []
  (list
    [:h1.colored "Contact"]
    [:div "My email address is " [:b "info@orgpad.com"]]
    [:a {:href (b/path-for routes :page/index)} "Back to index"]))

(defn config []
  {:resource-dir     "resources"
   :target-dir       "build"
   :pages            {:page/index   {:hiccups (index)}
                      :page/contact {:hiccups (contact)}}
   :routes           routes
   :default-route    :page/index
   :default-template [:html
                      [:head
                       [:title "Your website title"]
                       [:meta {:charset "utf-8"}]
                       [:link {:href "/css/my-web.css" :rel "stylesheet" :type "text/css"}]
                       [:script :script/counter]]
                      [:body :volcano/hiccups]]
   :resources        {:script/counter [(resource/inline "my_web/counter.js")]}
   :scripts          [:script/counter]
   :exclude-files    #{"index.html"}
   :exclude-dirs     #{"js"}})
```

We are defining routing for our website using [Bidi](https://github.com/juxt/bidi), giving hiccup for two pages and
putting everything together into a single config map.

### Live code reloading in development

To do live code reloading in development, write the following code in a .cljs file:

```clojure
(ns my-web.dev
  (:require [volcano.dev :as volcano]
            [my-web.config :as config]))

(defn mount-root
  "Rendering of the current page inside :div#app element."
  []
  (volcano/mount-root! (config/config)))

(defn init
  "Init function of the dev."
  []
  (volcano/init! (config/config)))
```

The function `init` is called when dev is loaded in the browser, setting the HTML5 routing and history. Everytime a code
is changed, `mount-root` function is called, rerendering the page content.

Inside `resources` subdirectory, add `index.html` template having the following:

```html
<!doctype html>
<html lang="en">
<head>
    <title>My-web - dev</title>
    <meta charset='utf-8'>
    <link href="/css/my-web.css" rel="stylesheet" type="text/css">
</head>
<body>
<div id="app"></div>
<script src="/js/main.js"></script>
</body>
</html>
```

If you are unfamiliar with [Shadow-cljs](http://shadow-cljs.org/), you need to install [NodeJS](https://nodejs.org/en/).
After that, run the following in the project directory:

```shell script
npm install --save-dev shadow-cljs@3.7.1
npm install react@17.0.2 react-dom@17.0.2
```

Write your `shadow-cljs.edn` file looking like this:

```clojure
{:source-paths ["src"]
 :dependencies [[reagent "1.1.1"]
                [bidi "2.1.6"]
                [orgpad/volcano "0.2.2"]
                [venantius/accountant "0.2.5"]
                [binaryage/devtools "1.0.7"]]
 :nrepl        {:port 9500}
 :builds       {:web   {:target     :browser
                        :output-dir "resources/js"
                        :asset-path "/js"
                        :modules    {:main {:init-fn my-web.dev/init}}
                        :devtools   {:http-root      "resources"
                                     :http-port      3500
                                     :after-load     my-web.dev/mount-root
                                     :watch-dir      "resources"
                                     :browser-inject :main}}
                :build {:target           :node-script
                        :main             my-web.build/build
                        :output-to        "target/my-web.js"
                        :devtools         {:autoload true}
                        :compiler-options {:optimizations :simple}}}}
```

You run it in development as:

```shell script
npx shadow-cljs watch web
```

Open [http://localhost:3500](http://localhost:3500) in your browser to see the website immediately. If you click on a
link, it will change the current page shown. Only when you change routing or add a new page, you will need to reload the
browser. It also runs you nREPL server on port 9500 which is great for interactive development.

Also, if you update any used CSS file inside `resources`, for instance by running
[Lein Less](https://github.com/montoux/lein-less) or [Garden](https://github.com/noprompt/lein-garden), the changes will
immediately show in the browser.

If your code is spread through multiple namespaces, we recommend either using functions with zero arguments instead of
defining symbols, or using Vars: `#'config` instead of `config`. Otherwise hot-code reloading might not propagate
changes correctly. Alternatively, you can add `:reload-strategy :full` into `:devtools` in `shadow-cljs.edn`, but for a
larger web it might slow down everything.

### Building static web for production

You create another file like this:

```clojure
(ns my-web.build
  (:require [volcano.build :as build]
            [my-web.config :as config]))

(defn build
  []
  (build/build-web! (config/config))
  (.exit js/process))
```

To build the static web, run the following from the shell:

```shell
npx shadow-cljs release build
node target/my-web
```

It will copy the non-excluded static resources to the build directory. Then, it builds a single html file for each
defined page. The output may look like this:

```
Building website into build ...
Copying static resources to build ...
Building page :page/index ...
Building page :page/contact ...
Build done in 478 ms.
```

Alternatively, to allow faster iterations for the production build, for example when changing production `:template`,
you can run watch on both builds:

```shell
npx shadow-cljs watch web build
```

Then to rebuild the web, you can rerun

```shell
node target/my-web
```

or even remove the line `(.exit js/process)` and rebuild the web from REPL.

The following files show the HTML generated by `my-web.config/config`, formatted with the inline counter code omitted for brevity.

#### index.html

```html
<!DOCTYPE html>
<html>
<head>
    <title>Your website title</title>
    <meta charset="utf-8"/>
    <link href="/css/my-web.css" rel="stylesheet" type="text/css"/>
</head>
<body>
<h1 class="colored">Index</h1>
<img width="747" height="454" src="/img/volcano.png"/>
<div style="color:green">Some introductory text: <a href="/contact.html">Go to contacts</a></div>
<ul>
    <li>Element 1</li>
    <li>Element 2</li>
    <li>Element 3</li>
    <li>Element 4</li>
    <li>Element 5</li>
    <li>Element 6</li>
    <li>Element 7</li>
    <li>Element 8</li>
    <li>Element 9</li>
    <li>Element 10</li>
</ul>
</body>
</html>
```

#### contact.html

```html
<!DOCTYPE html>
<html>
<head>
    <title>Your website title</title>
    <meta charset="utf-8"/>
    <link href="/css/my-web.css" rel="stylesheet" type="text/css"/>
</head>
<body>
<h1>Contact</h1>
<div>My email address is <b>info@orgpad.com</b></div>
<a href="/index.html">Back to index</a>
</body>
</html>
```

## Structure of config map

The following keys are currently used:

* `:resource-dir` - A path to the resource directory from which static files (images, CSS, etc.) are copied.
* `:target-dir` - A path in which `build/build-web!` function builds the static web. The directory itself is erased on
  the start.
* `:routes` - A [Bidi data structure](https://github.com/juxt/bidi) describing the routes on your web. Not all routes
  have to be used by static pages, so you can easily link your static websites to your SPA.
* `:doctype` - Since 0.2.2, production builds prepend `<!DOCTYPE html>` to pages with an `<html>` root by default.
  Fragments are unchanged. If your server already adds a doctype, set `:doctype false` in the site configuration
  or on individual pages.
* `:pages` - A map from pages-id to a map describing a single generated page. Each page-id is a keyword. Each such map
  uses these keys:
    * `:hiccups` - A sequence of hiccup, one for each top element in the page. In development, they are inserted inside
      `<div id="app">` in `index.html`. In production, they replace `:volcano/hiccups` in page template. For styles, you
      can use Reagent maps, they are automatically expanded into strings, i.e.,
      `:style {:color "red" :padding 2}` becomes `:style "color:red;paddding:2px"`.
    * `:template` - When set, it is used for this page instead of the default template. See below how template works.
    * `:doctype` - Overrides the site setting for this page. Use `:doctype true` to opt back in.
    * `:output-path` - When set, this output path is used instead of the route path. For instance, we might have the
      route `/intro` but set the output path to `/intro.html`.
* `:default-template` - An arbitrary hiccup used to generate your page in production. The ocurrence
  of `:volcano/hiccups`
  is replaced by the sequence of page's hiccups. Also, resource keys are replaced recursively.
* `:default-route` - The page-id which is displayed in development when the address does not match any page's route.
* `:resources` - A map from resource-ids to sequences of hiccups. When a resource-id is used within any hiccup or
  template, it is replaced by this sequence. The replacement works recursively.
* `:scripts` - A sequences of resource-ids whose code is evaluated in development, so it can be tested in development.
* `:exclude-dirs` - A set of dirs which are excluded for copying from `:resource-dir` to `:target-dir` in production.
* `:exclude-files` - A set of files which are excluded, as above.
* `:relative-paths` - When set, the absolute paths are replaced by relative paths.
* `:path-prefix` - It replaces the absolute path prefix `/`.
* `:nav-bar` - When set true, a navigation bar for all pages is placed at the top of the pages in development. This is
  useful when the pages are not linked together (for instance, when generating email templates).

### Loading static files

Since the development runs as a SPA in browser, we cannot easily load files from disk. But we can use
`shadow.resource/inline` macro which loads the file in compilation time and inlines is content as a string. Your file
has to be placed inside of your src directory. For instance, suppose that we have `src/my-web/test.txt`. To get its
content, call the following:

```clojure
(resource/inline "my-web/test.txt")
```

We can use `:resources` map to easily include the loaded content into your page. We can store it using the resource-id
`:resource/test` in `:resources` map and place this id anywhere inside your hiccups or templates. When you update
`src/my-web/test.txt`, its value is immediately changed in the browser as well. You can use this to include script,
pieces of code, etc. Down the road, we might add markdown parsing as well.

### Including scripts

To include external scripts, we can just add `<script>` tag with `src` inside your HTML. For development, you can add it
to `index.html`, even if it is not needed for all generated pages. For static website, you can add it inside your page
templates.

To include inline scripts, you need to eval them in development to be able to access them from ClojureScript. Load your
inline script from a file as a resource and add its resource-id into `:scripts`. In development, the script will get
evaluated during hot code reloading whenever any code is updated. For building static websites, include this resource-id
into your template.

To attach a JS function to an event, you have to write different code for development and for building the static
website. In development, attach a ClojureScript function calling the JS function using JS interop. For production
building, use the same event with volcano prefix, without dashes, and just call the JS function from string.

```clojure
[:div.button {:on-click       #(js/send)
              :volcanoonclick "send()"}
 "Send"]
```

### Adding ClojureScript to static pages

The [OrgPad landing page](https://orgpad.com/) uses Volcano to render the page at build time. A separate Shadow CLJS
browser build adds interactions such as video controls and the billing period switch. The browser can display the
HTML before the script loads. The script works directly with existing DOM elements, so it can leave React, Reagent
and the Volcano preview out of the browser bundle.

In the example above, replace the whole `[:div ...]` containing the counter button and span in `index` with:

```clojure
[:button#counter {:type "button" :data-count 0} "Count 0"]
```

Create `src/my_web/runtime.cljs`. Listening on the document keeps the counter working when the development preview
switches pages and replaces the button.

```clojure
(ns my-web.runtime)

(defn- handle-click [event]
  (let [button (.-target event)]
    (when (= "counter" (.-id button))
      (let [n (inc (js/Number (.getAttribute button "data-count")))]
        (.setAttribute button "data-count" n)
        (set! (.-textContent button) (str "Count " n))))))

(defn init []
  (.addEventListener js/document "click" handle-click))

(defn stop []
  (.removeEventListener js/document "click" handle-click))
```

Add this entry to `:builds` in `shadow-cljs.edn`. The module name determines the JavaScript filename.

```clojure
:runtime {:target     :browser
          :output-dir "build/js"
          :asset-path "/js"
          :modules    {:runtime {:init-fn my-web.runtime/init}}}
```

In the default template's `:head`, replace `[:script :script/counter]` with the following tag. Remove the old
`:script/counter` entries from `:resources` and `:scripts`. The browser runs the deferred script after parsing the HTML.

```clojure
[:script {:src "/js/runtime.js" :defer true}]
```

Build the HTML first because Volcano clears `:target-dir` at the start of each build. Then compile the browser
bundle into the generated site and serve `build` as the web root.

```sh
npx shadow-cljs release build
node target/my-web.js
npx shadow-cljs release runtime
```

OrgPad keeps the browser bundle outside Volcano's target directory. This lets it compile the bundle first and pass
a versioned URL such as `/js/compiled/landing.abc123.js` into the template when building the HTML.

#### Sharing the runtime with the development preview

OrgPad's development entry point requires the same runtime namespace that Shadow CLJS compiles separately for
production. In this example, `my-web.dev` requires `my-web.runtime`, so `npx shadow-cljs watch web` includes the
runtime in the preview bundle and recompiles it when you edit it. Only the `:web` build needs to run during
development. Keep the existing `/js/main.js` script in `resources/index.html` as the sole entry point.

```clojure
(ns my-web.dev
  (:require [volcano.dev :as volcano]
            [my-web.config :as config]
            [my-web.runtime :as runtime]))

(defn mount-root []
  (volcano/mount-root! (config/config))
  (runtime/init))

(defn init []
  (volcano/init! (config/config))
  (runtime/init))
```

In the `:web` build's `:devtools`, add `:before-load my-web.runtime/stop` alongside `:after-load my-web.dev/mount-root`.
Shadow CLJS removes the old listener before loading the updated code. After Volcano remounts the page,
`runtime/init` attaches the new listener.

### Escaping HTML and how to insert &amp;nbsp;

Reagent automatically escapes certain characters, so for example `<html>` string turns into `&lt;html&gt;`. This mostly
works just fine, but to insert non-breaking space, it is not possible to use `&nbsp;`. Instead, use the `&nbsp;`
character directly using `\u00A0`. To simplify inserting this, you can use `volcano.hiccup/nbsp`.

## Testing Volcano

From the repository root, run the tests with Node.js and a JDK (tested with Node.js 22 and JDK 21).

```sh
npm ci
npx shadow-cljs compile test
```

The tests build a temporary site twice to check generated HTML, asset copying and cleanup.
They also cover nested resources and path rewriting.

## Example websites

Have you built something with Volcano? Let us know, so we can add it here:

* [OrgPad landing page](https://orgpad.com/l/intro)
* [Law and accountant office Klavík](https://www.klavik.cz)
* [Jiří Šmíd's personal web](https://www.smid-interim.cz/)
