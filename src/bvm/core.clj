(ns bvm.core
  (:require [clojure.spec.alpha :as s]
            [bvm.specs]
            [bvm.render :as render]))

(defn- do-projection
  "Projects a transform map onto the canvas and returns a
  bvm.specs/drawing-geometry with the projection"
  [transform-map canvas]
  {:pre [(s/valid? :bvm.specs/transform-map transform-map)
         (s/valid? :bvm.specs/canvas canvas)]
   :post (s/valid? :bvm.specs/drawing-geometry %)}

  {:index (:index transform-map)
   :drawing-x (* (:x transform-map) (:canvas-width canvas))
   :drawing-y (* (:y transform-map) (:canvas-height canvas))
   :drawing-width (* (:width transform-map) (:canvas-width canvas))
   :drawing-height (* (:height transform-map) (:canvas-height canvas))
   :drawing-rotation (:rotation transform-map)})

(defn- generate-instructions-for-layer
  "Produces a vector of tuples in which the first item is the projected
  transform map, the second is the style map, and the third is the drawing
  options. Each tuple is meant to be fed to the drawing function. Canvas is
  passed separately to support multi-layer sketches where canvas is shared."
  [layer-conf canvas]
  (let [num-steps (:num-steps layer-conf)
        steps (take num-steps (range))
        layout-options (get layer-conf :layout-options {})
        style-options (get layer-conf :style-options {})
        drawing-options (get layer-conf :drawing-options {})
        transform-maps (mapv
                        #((:layout-fn layer-conf) % num-steps layout-options)
                        steps)
        drawing-geometries (mapv
                            #(do-projection % canvas)
                            transform-maps)
        style-config (:style-config layer-conf)
        style-options-with-num (assoc style-options :num-steps num-steps)
        style-maps (mapv #((:style-fn layer-conf) style-config % style-options-with-num) transform-maps)]
    (mapv vector drawing-geometries style-maps (repeat drawing-options))))

(defn generate-instructions
  "Produces a vector of tuples in which the first item is the projected
  transform map, and the second is the style map. Each tuple is meant to
  be fed to the drawing function."
  [conf]
  (generate-instructions-for-layer conf (:canvas conf)))

(defn- draw-layer!
  "Generates instructions for a layer and draws them using the layer's draw-fn."
  [base-ctx layer-conf canvas]
  (let [instructions (generate-instructions-for-layer layer-conf canvas)
        draw-fn (:draw-fn layer-conf)
        ctx (render/layer-ctx base-ctx (:blend-mode layer-conf :blend))]
    (run! (fn [[geometry style options]] (draw-fn ctx geometry style options))
          instructions)))

(defn vera-multi
  "Renders multiple layers to a single PNG. Takes a multi-sketch config with
  shared canvas settings and a vector of layer configs. Layers are drawn in
  order (later layers render on top)."
  [conf]
  {:pre (s/valid? :bvm.specs/multi-sketch-config conf)}

  (let [canvas (:canvas conf)
        layers (:layers conf)
        width (:canvas-width canvas)
        height (:canvas-height canvas)
        color-space (:color-space conf :srgb)
        filename (str "out/" (:filename conf) ".png")
        start (System/nanoTime)]
    (prn (str "Width: " width " height: " height " filename: " filename
              " color space: " (name color-space)))
    (prn (str "Rendering " (count layers) " layers"))
    (render/render-png!
     {:width width
      :height height
      :background-color (:background-color conf [255 255 255])
      :color-space color-space
      :filename filename}
     (fn [ctx]
       (doseq [layer layers]
         (draw-layer! ctx layer canvas))))
    (prn (format "Done in %.1f s" (/ (- (System/nanoTime) start) 1e9)))))

(defn vera
  "Renders a single-layer sketch config. A thin wrapper over vera-multi."
  [conf]
  {:pre (s/valid? :bvm.specs/sketch-config conf)}

  (vera-multi
   (assoc (select-keys conf [:canvas :filename :background-color :color-space])
          :layers [(select-keys conf [:num-steps :layout-fn :style-fn :draw-fn
                                      :style-config :layout-options
                                      :style-options :drawing-options])])))
