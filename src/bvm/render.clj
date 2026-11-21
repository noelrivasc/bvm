(ns bvm.render
  "Skia (Skija) rendering. Everything that touches the graphics library lives
  here or in the drawing functions; the rest of the project is pure data.

  A render context (ctx) is passed to every drawing function. It holds the
  Skia canvas, the colour space and two reusable paints (fill and stroke)
  already configured with the layer's blend mode."
  (:require [clojure.java.io :as io])
  (:import [io.github.humbleui.skija
            BlendMode Color4f ColorSpace EncoderPNG ImageInfo Matrix33 Paint
            PaintMode Surface TransferFunction]))

; **************************************
; COLOUR SPACES
; **************************************
; Colour values in a sketch are plain bytes. The colour space says how those
; bytes should be interpreted: the surface is tagged with it, colours are
; declared in it (so Skia never converts them), and the PNG gets the matching
; ICC profile embedded. Use the same space you pass to bvm.utils.color.

(def ^:private adobe-rgb
  ;; Adobe RGB (1998): gamma 563/256 (the same value bvm.utils.color uses) and
  ;; Skia's D50-adapted primaries (SkNamedGamut::kAdobeRGB, in 16.16 fixed
  ;; point). Skia names the embedded profile "Google/Skia/<hash>"; the name is
  ;; cosmetic, the numbers are what colour management reads.
  (let [fixed #(float (/ % 65536.0))]
    (ColorSpace/makeRGB
     (TransferFunction. (float (/ 563.0 256.0)) 1 0 0 0 0 0)
     (Matrix33. (float-array (map fixed [0x9c18 0x348d 0x2631
                                         0x4fa5 0xa02c 0x102f
                                         0x0410 0x0f95 0xbe9c]))))))

(def color-spaces
  {:srgb (ColorSpace/getSRGB)
   :adobe-rgb adobe-rgb
   :display-p3 (ColorSpace/getDisplayP3)})

; **************************************
; BLEND MODES
; **************************************
; Names kept from the Quil days so existing sketches keep working.
(def blend-modes
  {:blend BlendMode/SRC_OVER
   :add BlendMode/PLUS
   :multiply BlendMode/MULTIPLY
   :screen BlendMode/SCREEN
   :difference BlendMode/DIFFERENCE
   :exclusion BlendMode/EXCLUSION
   :darkest BlendMode/DARKEN
   :lightest BlendMode/LIGHTEN
   :replace BlendMode/SRC})

; **************************************
; PAINTS
; **************************************
(defn- color4f
  "Converts an [r g b] byte tuple plus an alpha byte to a Skia Color4f."
  [[r g b] a]
  (Color4f. (/ r 255.0) (/ g 255.0) (/ b 255.0) (/ a 255.0)))

(defn- make-paint [mode blend-mode]
  (doto (Paint.)
    (.setAntiAlias true)
    (.setMode mode)
    (.setBlendMode (blend-modes blend-mode))))

(defn layer-ctx
  "Returns a render context for drawing one layer with the given blend mode."
  [base-ctx blend-mode]
  (assoc base-ctx
         :fill-paint (make-paint PaintMode/FILL blend-mode)
         :stroke-paint (make-paint PaintMode/STROKE blend-mode)))

(defn fill-paint
  "The context's fill paint set to the style map's fill, or nil when the fill
  is fully transparent (so there's nothing to draw)."
  [ctx style-map]
  (let [opacity (:fill-opacity style-map)]
    (when (pos? opacity)
      (doto ^Paint (:fill-paint ctx)
        (.setColor4f (color4f (:fill-color style-map) opacity)
                     ^ColorSpace (:color-space ctx))))))

(defn stroke-paint
  "The context's stroke paint set to the style map's stroke, or nil when the
  stroke is fully transparent. A stroke width of 0 draws a hairline."
  [ctx style-map]
  (let [opacity (:stroke-opacity style-map)]
    (when (pos? opacity)
      (doto ^Paint (:stroke-paint ctx)
        (.setColor4f (color4f (:stroke-color style-map) opacity)
                     ^ColorSpace (:color-space ctx))
        (.setStrokeWidth (float (:stroke-width style-map)))))))

; **************************************
; RENDERING
; **************************************
(defn render-png!
  "Creates a surface, paints the background, calls (draw! base-ctx) to draw
  everything, and saves the result as a PNG with an embedded colour profile."
  [{:keys [width height background-color color-space filename]} draw!]
  (let [cs (color-spaces color-space)
        surface (Surface/makeRaster (ImageInfo/makeN32Premul width height cs))
        canvas (.getCanvas surface)
        ctx {:canvas canvas :color-space cs}]
    ;; canvas.clear takes an sRGB int, so paint the background in our space.
    (.drawPaint canvas (doto (Paint.)
                         (.setBlendMode BlendMode/SRC)
                         (.setColor4f (color4f background-color 255) cs)))
    (draw! ctx)
    (io/make-parents filename)
    (let [image (.makeImageSnapshot surface)
          data (EncoderPNG/encode image)]
      (with-open [out (io/output-stream filename)]
        (.write out (.getBytes data)))
      (.close image)
      (.close surface))))
