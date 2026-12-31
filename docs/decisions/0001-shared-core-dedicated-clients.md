# 0001: One shared rules core, two dedicated clients

**Status:** accepted, 2026-12-31

**Context.** Android and web must play by identical rules, and both should feel made for their platform.

**Options**
1. *Compose Multiplatform for both.* Least UI code, but its web target is
   [still Beta](https://kotlinlang.org/docs/multiplatform/faq.html), draws to a canvas and ships a large download.
2. *Two separate codebases.* Simple builds, but every rule is written and debugged twice.
3. *Shared Kotlin core, native UI on each side.* One rules engine; Compose on Android, HTML/SVG on web.

**Decision.** Option 3. The web client is plain ES modules, so there is no npm toolchain to maintain.

**Consequences.** UI features are built twice. Rules, bots, geometry and saves are built once.
