# Art direction: truck art

The look comes from Pakistani truck art: saturated enamel colours, dark outlines, scalloped borders, fat
symmetrical flowers, and mirror-work dots. The board is the painted panel. Everything around it stays quiet so
the board and pieces are the loudest things on screen.

- **Flat enamel, not gloss.** Layered flat shapes with a dark keyline. No blur, no photo textures.
- **Ornament sits where nothing is read.** Yards, borders and the centre are decorated. Track squares stay plain.
- **Each colour has its own flower** (petal count and shape), so pieces differ by shape as well as colour.
- **Lettering** in the logo is drawn as strokes. UI text uses the system font, so nothing is downloaded.
  The Urdu name لُڈو شریف is live text.

## Pipeline

`art/build.mjs` describes each asset once with a few primitives (path, circle, rectangle, group, stroke).
It writes SVG for the web and VectorDrawable XML for Android, plus the palette as CSS variables and Kotlin
constants. `node art/build.mjs --check` fails if generated files are out of date.

Use only features both formats have: no filters, masks, text, CSS or patterns in the art.
