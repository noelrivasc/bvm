(ns bvm.specs
  (:require [clojure.spec.alpha :as s]))

; **************************************
; TRANSFORM MAP
; **************************************
; A transform map describes the normalized position, rotation and size of the object
; The position (x,y) and dimensions (width, height) are expressed as floats between 0 and 1,
; and represent a fraction of the canvas
;
; For example, if width is 0.25 and the canvas has a width of 600px, the object will have
; a width of 75px (600/4)
(s/def ::index int?)
(s/def ::x (s/and float? #(<= 0 % 1)))
(s/def ::y (s/and float? #(<= 0 % 1)))
(s/def ::rotation (s/and float? #(<= -360 % 360))) ; Rotation in degrees; can be negative
(s/def ::width (s/and float? #(<= 0 % 1)))
(s/def ::height (s/and float? #(<= 0 % 1)))

(s/def ::transform-map
  (s/keys :req-un [::index ::x ::y ::rotation ::width ::height]))

; **************************************
; STYLE MAP
; **************************************
; A Style map describes the visual characteristics of an object
(s/def ::rgb-color (s/tuple (s/int-in 0 256) (s/int-in 0 256) (s/int-in 0 256)))
(s/def ::fill-color ::rgb-color)
(s/def ::fill-opacity (s/int-in 0 256))
(s/def ::stroke-color ::rgb-color)
(s/def ::stroke-width int?)
(s/def ::stroke-opacity (s/int-in 0 256))

(s/def ::style-map
  (s/keys :req-un [::fill-color ::fill-opacity ::stroke-color ::stroke-width ::stroke-opacity]))

; **************************************
; DRAWING GEOMETRY
; **************************************
; The drawing geometry map describes the actual dimensions and position of an object in
; the canvas. These are not floats between 0 and 1 that represent a fraction of the canvas,
; but actual pixel values that can be used directly for drawing.
(s/def ::drawing-x int?)
(s/def ::drawing-y int?)
(s/def ::drawing-rotation (s/and float? #(<= -360 % 360)))
(s/def ::drawing-width int?)
(s/def ::drawing-height int?)

(s/def ::drawing-geometry
  (s/keys :req-un [::drawing-x ::drawing-y ::drawing-rotation ::drawing-width ::drawing-height ::index]))

; **************************************
; SKETCH CONFIGURATION OBJECT
; **************************************
(s/def ::style-defaults ::style-map)
(s/def ::style-config
  (s/keys :req-un [::style-defaults]))

; Colour space the sketch's RGB values are expressed in. It's used to tag
; the canvas and embed an ICC profile in the PNG. Defaults to :srgb.
(s/def ::color-space #{:srgb :adobe-rgb :display-p3})

(s/def ::canvas-width int?)
(s/def ::canvas-height int?)
(s/def ::canvas
  (s/keys :req-un [::canvas-width ::canvas-height]))

; The number of objects to draw / steps to iterate on
(s/def ::num-steps int?)

(s/def ::draw-fn ifn?)
(s/def ::layout-fn ifn?)
(s/def ::style-fn ifn?)

; Options maps for layout, style, and drawing functions
; These are open-ended maps that allow passing configuration to the functions
(s/def ::layout-options map?)
(s/def ::style-options map?)
(s/def ::drawing-options map?)

(s/def ::background-color ::rgb-color)

(s/def ::sketch-config
  (s/keys :req-un [::canvas ::filename ::num-steps ::layout-fn ::style-fn ::draw-fn]
          :opt-un [::style-config ::layout-options ::style-options ::drawing-options ::background-color ::color-space]))

; **************************************
; LAYER CONFIGURATION (for multi-layer sketches)
; **************************************
; A layer config is like a sketch config but without canvas/filename
; since those are shared across all layers
(s/def ::blend-mode #{:blend :add :darkest :lightest :difference :exclusion :multiply :screen :replace})

(s/def ::layer-config
  (s/keys :req-un [::num-steps ::layout-fn ::style-fn ::draw-fn]
          :opt-un [::style-config ::layout-options ::style-options ::drawing-options ::blend-mode]))

(s/def ::layers (s/coll-of ::layer-config :min-count 1))

(s/def ::multi-sketch-config
  (s/keys :req-un [::canvas ::filename ::layers]
          :opt-un [::background-color ::color-space]))

; **************************************
; FUNCTION SPECS
; **************************************
; Layout function
; Takes index, num-steps, and an optional options map
(s/def ::index (s/or :positive-integer pos-int? :zero #(= % 0)))
(s/def ::layout-fn-spec
  (s/fspec :args (s/cat :index ::index :num-steps ::num-steps :options (s/? ::layout-options))
           :ret ::transform-map))

; Style function
; Takes style-config, transform-map, and an optional options map
(s/def ::style-fn-spec
  (s/fspec :args (s/cat :style-config ::style-config :transform-map ::transform-map :options (s/? ::style-options))
           :ret ::style-map))

; Drawing function
; Takes a render context (see bvm.render), drawing-geometry, style-map, and
; an options map
(s/def ::render-ctx map?)
(s/def ::draw-fn-spec
  (s/fspec :args (s/cat :ctx ::render-ctx :drawing-geometry ::drawing-geometry :style-map ::style-map :options (s/? ::drawing-options))
           :ret nil?))


