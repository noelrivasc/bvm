# Bonjour Vera Molnár !

A functional tool for generative art, built in Clojure and rendered with Skia (through the Skija bindings). Sketches are defined as pure data — spec-validated maps describing *where* things go (layout), *how* they look (style), and *what* to draw. These primitives compose into layered visual structures (Particles, Strokes, and Fields) and combine through ordinary Clojure functions, threading, and higher-order transformations. Imperative rendering happens only at the final stage, as a projection of the resolved data onto the canvas.

Inspired by the algorithmic art of Vera Molnár.

<img width="1024" height="683" alt="6b-calming AdobeRGB-scaled" src="https://github.com/user-attachments/assets/7fd20fea-a505-4894-8006-114d25762d86" />

## Sketch structure

The definition of a sketch has evolved with the project. Initially, it was a drawing defined by a configuration map, which included a layout function, a style function and a drawing function. See notes about them below under _Particle drawing_.

In the most recent version, I think of a sketch in the following terms:

### Particles

A Particle is a single object (a square, circle, line... ) that's drawn by a drawing function.

Particles are essential to a sketch, but aren't produced manually; they are the outcomes of processing a Stroke (layer) configuration.

### Strokes

A Stroke is a collection of Particles. It's defined by the triad of layout, style and drawing function.

In the configuration spec and the core functions, it's referred to as a _layer_.

Strokes are essential to a sketch. Even for single-particle drawing, a stroke has to be used to generate its configuration.

### Fields

A Field is a collection of Strokes. The concept is derived from the wave_depth sketch, in which I used a function to produce a set of layers, which define something that looks like a color field (or plane, passage, patch, whatever you want to call an identifiable surface on a painting).

Fields are not essential for a sketch; they are helpers that aid in the creation of stroke progressions.

## Particle drawing

### Layout function

Determines the size, position and rotation of objects to be drawn.

Takes a step and num-steps as input, and produces a Transform Map.

### Style function

Determines the visual properties (colors, stroke, etc) for each object.

Takes a transform map and a style config, and produces a Style Map.

### Drawing function

Actually draws objects on the canvas. Takes a render context, a geometry map (which is the result of projecting the Transform Map to the canvas), a style map and an options map.

The render context (see `bvm.render`) holds the Skia canvas and two paints, one for fill and one for stroke, already set up with the layer's blend mode. `render/fill-paint` and `render/stroke-paint` set a paint's colour from the style map, and return nil when there's nothing to draw.

See specs.clj

## Running a sketch

See bvm.sketches.minimal.

```bash
# bvm.sketches.minimal has its own -main function so it can be called directly
# Running through Lein is required to use the dependencies defined in project.clj 
lein run -m bvm.sketches.minimal
```

## Interactive development

Start the REPL server. The simplest way is to do that with Leiningen:

```bash
lein repl
```

While you can use the REPL server directly, Rebel readline provides a better experience. You caon connect to a running REPL server with:

```bash
./scripts/nrebel.sh
```

Vim-fireplace allows you to run expressions from within Vim.

- `cqq` prepopulate the command window with the expression under the cursor.
- `cqc` blank line in command window
- 

## Intended output

Sketches render to PNG files in `out/`. Rendering happens off-screen, so no window opens.

The PNG gets an embedded colour profile. Set `:color-space` in the sketch config to choose it:

- `:srgb` (default)
- `:adobe-rgb`
- `:display-p3`

Colour values are stored as-is and only tagged with the profile, so use the same space you pass to `bvm.utils.color` (for example, `(color/lch->rgb-bytes lch :adobe-rgb)` with `:color-space :adobe-rgb`).

## Running a sketch

Run the `vera` function with a valid configuration object:

```clojure
(bvm.core/vera bvm.sketches.minimal/config)
```
