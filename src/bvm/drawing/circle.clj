(ns bvm.drawing.circle
  (:require [bvm.render :as render])
  (:import [io.github.humbleui.skija Canvas]
           [io.github.humbleui.types Rect]))

(defn circle
  "Draws an ellipse centred on the geometry's position."
  [ctx drawing-geometry style-map _options]
  (let [^Canvas canvas (:canvas ctx)
        w (:drawing-width drawing-geometry)
        h (:drawing-height drawing-geometry)
        rect (Rect/makeXYWH (- (:drawing-x drawing-geometry) (/ w 2.0))
                            (- (:drawing-y drawing-geometry) (/ h 2.0))
                            w h)]
    ;; Fill first, then stroke on top (same order as Processing).
    (when-let [paint (render/fill-paint ctx style-map)]
      (.drawOval canvas rect paint))
    (when-let [paint (render/stroke-paint ctx style-map)]
      (.drawOval canvas rect paint))))
