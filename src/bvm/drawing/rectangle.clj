(ns bvm.drawing.rectangle
  (:require [bvm.render :as render])
  (:import [java.util Random]
           [io.github.humbleui.skija Canvas PathBuilder]))

(defn- rotate-point
  "Rotate a point (x, y) around origin by angle (in radians)."
  [x y angle]
  (let [cos-a (Math/cos angle)
        sin-a (Math/sin angle)]
    [(- (* x cos-a) (* y sin-a))
     (+ (* x sin-a) (* y cos-a))]))

(defn rectangle
  "Draws a rectangle (as a polygon) with optional vertex and size variance.

  Options:
    :vertex-variance - Float 0-1. How much corners can be offset from ideal
                       positions. At 1, offset can equal object dimensions.
                       Default: 0.0 (perfect rectangle)
    :size-variance   - Positive float. Random size multiplier added to base size.
                       Total multiplier is (1 + random * size-variance).
                       Default: 0.0 (exact size from transform)
    :seed            - Random seed for reproducibility. Default: 42"
  [ctx drawing-geometry style-map options]
  (let [;; Extract geometry
        cx (:drawing-x drawing-geometry)
        cy (:drawing-y drawing-geometry)
        base-width (:drawing-width drawing-geometry)
        base-height (:drawing-height drawing-geometry)
        rotation (Math/toRadians (:drawing-rotation drawing-geometry))
        index (:index drawing-geometry)
        ;; Extract options with defaults
        vertex-variance (get options :vertex-variance 0.0)
        size-variance (get options :size-variance 0.0)
        seed (get options :seed 42)
        ;; Create seeded random generator for this shape
        rng (Random. (+ seed (* index 1000)))
        ;; Apply size variance: multiply by (1 + random * size-variance)
        size-multiplier (+ 1.0 (* (.nextDouble rng) size-variance))
        width (* base-width size-multiplier)
        height (* base-height size-multiplier)
        half-w (/ width 2.0)
        half-h (/ height 2.0)
        ;; Calculate base corner positions (relative to center)
        ;; Top-left, top-right, bottom-right, bottom-left
        base-corners [[(- half-w) (- half-h)]
                      [half-w (- half-h)]
                      [half-w half-h]
                      [(- half-w) half-h]]
        ;; Apply vertex variance to each corner
        corners (mapv (fn [[bx by]]
                        (let [x-offset (* vertex-variance width (- (* 2.0 (.nextDouble rng)) 1.0))
                              y-offset (* vertex-variance height (- (* 2.0 (.nextDouble rng)) 1.0))]
                          [(+ bx x-offset) (+ by y-offset)]))
                      base-corners)
        ;; Apply rotation and translate to canvas position
        final-corners (mapv (fn [[x y]]
                              (let [[rx ry] (rotate-point x y rotation)]
                                [(+ cx rx) (+ cy ry)]))
                            corners)]
    ;; Draw a closed polygon: fill first, then stroke on top (same order as
    ;; Processing). For a future curve implementation, use .cubicTo / .quadTo
    ;; on the builder instead of .lineTo.
    (let [^Canvas canvas (:canvas ctx)
          [[x0 y0] & more] final-corners
          builder (PathBuilder.)]
      (.moveTo builder (float x0) (float y0))
      (doseq [[x y] more]
        (.lineTo builder (float x) (float y)))
      (.closePath builder)
      (with-open [path (.build builder)]
        (when-let [paint (render/fill-paint ctx style-map)]
          (.drawPath canvas path paint))
        (when-let [paint (render/stroke-paint ctx style-map)]
          (.drawPath canvas path paint)))
      (.close builder))))
