# Art direction: truck art

The look comes from Pakistani truck art: saturated enamel colours, dark outlines, scalloped borders, fat
symmetrical flowers, and mirror-work dots. The board is the painted panel. Everything around it stays quiet so
the board and pieces are the loudest things on screen.

- **Flat enamel, not gloss.** Layered flat shapes with a dark keyline. No blur, no photo textures.
- **Ornament sits where nothing is read.** Yard corners and the thin frame are decorated. Squares, and
  the places where pieces wait, stay plain.
- **One plain symbol per colour**: red flower, green star, yellow triangle, blue crescent. Pieces are about 25 dp
  wide on a phone, so a piece gets one symbol, one colour and a dark outline, and nothing else.
- **A kill shows in two places.** A black and white barrier closes the entrance to a home column; after a kill an
  arrow takes its place. Beside each player, an empty medal turns gold. Both change shape as well as colour, and
  neither uses a player's colour.
- **Fit for children.** The game says "capture", never "kill". No weapons, blood or hurt faces in the art, so that the app stores can rate it for everyone.
- **A piece never hides that its square is safe.** The points of a star show around it.
- **Dice show dots.** The flower face means "not rolled yet" and is never used for a number.
- **Pieces and dice are flat, seen from straight above**, because the device lies on a table with people on every side. They
  stand out by a pale rim, a thick dark edge and a band of shine, not by depth or shadow.
- **The board looks right from every side.** It is turned to suit the players, so nothing on it has a top.
- **Lettering** in the logo is drawn as strokes. UI text uses the system font, so nothing is downloaded.
  The Urdu name لُڈو شریف is live text.

## Pipeline

`art/build.mjs` describes each asset once with a few primitives (path, circle, rectangle, group, stroke).
It writes SVG for the web and VectorDrawable XML for Android, plus the palette as CSS variables and Kotlin
constants. `node art/build.mjs --check` fails if generated files are out of date.

Use only features both formats have: no filters, masks, text, CSS or patterns in the art.
