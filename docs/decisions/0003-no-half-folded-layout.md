# 0003: No special layout for half-folded devices

**Status:** accepted, 2026-12-31

**Context.** Android used to read the hinge and put the board on one side of a half-folded screen, with the controls
on the other. That took a library, a sensor listener, a second layout and its own tests, for a way of playing the
owner does not find useful. Nobody had seen it on a real device.

**Decision.** Removed. The supported screens are phone portrait and landscape, a fully open foldable, tablets, and
the web. A half-folded device simply shows the normal layout for its size.

**Consequences.** One layout for every screen, shared by both clients. The board may cross the hinge while a device is
half folded.
