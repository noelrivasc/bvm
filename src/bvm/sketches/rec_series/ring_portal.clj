(ns bvm.sketches.rec-series.ring-portal
  (:require
   [bvm.core :as bvm]
   [bvm.utils.color :as color]
   [bvm.fields.rec-ring-progression :refer [rec-ring-progression]]
   [clojure.java.io :as io])
  (:import
   [java.util SplittableRandom]))

(def palettes
  {:chromo
   {:bg [80.56 10.76 101.48]
    :c1 [80 54.13 255]
    :c2 [75.59 102.47 70.94]}})

(def base-ring ;; a configuration map for the rec-ring-progression field
  {:num-rings 67
   :particles-per-ring-initial 90
   :particles-per-ring-final 360
   :blend-mode :multiply

   :align-to-path true

   ;; Inner -> outer ring
   ;; :ellipse-width-initial 0.08
   ;; :ellipse-width-final 0.43
   ;; :ellipse-height-initial 0.08
   ;; :ellipse-height-final 0.43

   ;; Full ring, slight rotational drift across field
   :start-initial 0.0
   :start-final 0.15
   :completion-initial 1.0

   :center-x-initial 0.5
   :center-y-initial 0.5

   ;; Small tangent-aligned rects; grow slightly outward
   :obj-width-initial 0.04
   :obj-height-initial 0.02
   :obj-width-final 0.02
   :obj-height-final 0.004

   ;; Layout jitter grows outward
   :layout-variance-initial 0.0
   :layout-variance-final 0.22

   :vertex-variance-initial 0.0
   :vertex-variance-final 0.25

   :size-variance-initial 0.0
   :size-variance-final 0.2

   ;; Fill off, stroke carries the colour.
   :fill-opacity-initial-start 0
   :fill-opacity-initial-end 0
   :fill-opacity-final-start 0
   :fill-opacity-final-end 0

   :fill-color-initial-start nil
   :fill-color-final-start nil
   :stroke-color-initial-start nil
   :stroke-color-initial-end nil
   :stroke-color-final-start nil
   :stroke-color-final-end nil

   :stroke-width-initial-start 1
   :stroke-width-initial-end 1
   :stroke-width-final-start 2
   :stroke-width-final-end 2

   :stroke-opacity-initial-start 200
   :stroke-opacity-initial-end 40
   :stroke-opacity-final-start 220
   :stroke-opacity-final-end 60

   :seed-base-layout 100
   :seed-step-layout 17
   :seed-base-drawing 500
   :seed-step-drawing 23})

(defn colorize [ring palette]
  (assoc ring
         :fill-color-initial-start (:c1 palette)
         :fill-color-final-start (:c1 palette)

         :stroke-color-initial-start (:c1 palette)
         :stroke-color-initial-end   (:c1 palette)
         :stroke-color-final-start   (:c2 palette)
         :stroke-color-final-end     (:c2 palette)))

(defn random-ring
  ([base seed] (random-ring base seed 0.9))
  ([base seed max-size]
   (let [rng (SplittableRandom. seed)
         ;; get-scaled-dimension (fn [] (* max-size (.nextDouble rng)))
         ;; Per-axis dimensions, between 0 and 1
         wi (.nextDouble rng)
         hi (.nextDouble rng)
         wf (.nextDouble rng)
         hf (.nextDouble rng)
         ;; Scale them so that the larges is always 1
         ;; then multiply by scale to limit the max size
         ;; within the artwork
         scale-factor (/ 1 (max wi hi wf hf))
         wis (* max-size scale-factor wi)
         his (* max-size scale-factor hi)
         wfs (* max-size scale-factor wf)
         hfs (* max-size scale-factor hf)

         ;; Object sizes
         min-size 0.01
         size-variation 0.25
         get-random-object-size (fn [] (+ min-size
                                          (* size-variation (.nextDouble rng))))]
     (assoc base
            :ellipse-width-initial wis
            :ellipse-height-initial his
            :ellipse-width-final wfs
            :ellipse-height-final hfs

            :obj-width-initial (get-random-object-size)
            :obj-height-initial (get-random-object-size)
            :obj-width-final (get-random-object-size)
            :obj-height-final (get-random-object-size)

            :seed-base-layout 100
            :seed-step-layout 17
            :seed-base-drawing 500
            :seed-step-drawing 23))))

(defn build-ring-definition [{:keys [seed palette-id]}]
  (rec-ring-progression (colorize (random-ring base-ring seed 0.5)
                                  (palette-id palettes))))

(defn get-filename [{:keys [directory seed width height palette-id]}]
  (str directory "/ring-portal--s" seed "--" (name palette-id) "--" width "x" height))

(defn build-sketch-config [{:keys [seed width height palette-id] :as options}]
  {:filename (get-filename options)
   :background-color (color/lch->rgb-bytes (:bg (palette-id palettes)) :srgb)
   :canvas {:canvas-width width :canvas-height height}
   :layers (build-ring-definition {:seed seed :palette-id palette-id})})

(comment
  ;; TESTS
  (def test-seeds (take 250 (range 21000 22000)))
  (doseq [seed test-seeds] ;
    (bvm/vera-multi (build-sketch-config {:directory "ring-portal/low-res-tests"
                                          :seed seed
                                          :width 1200
                                          :height 1200
                                          :palette-id :chromo})))

  ;; RENDER
  (def print-tests [21273 21003 21011 21014 21016 21020 21021 21032 21036 21041 21046 21047 21055 21063 21067 21068 21072 21073 21077 21081 21089 21092 21100 21103 21108 21118 21130 21140 21158 21175 21179 21192 21225 21227 21231 21255 21267 21268])
  (def sig-requests [35])

  (def seeds-selection sig-requests)
  (doseq [seed seeds-selection] ;
    (let [options {:directory "ring-portal/hi-res"
                   :seed seed
                   :width 2400
                   :height 2400
                   :palette-id :chromo}
          file-name (get-filename options)]
      (when (not (.exists (io/file file-name)))
        (bvm/vera-multi (build-sketch-config options))))))
