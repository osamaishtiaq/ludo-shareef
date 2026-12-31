# Ludo Shareef · لُڈو شریف

Ludo with Pakistani house rules, for Android and the browser. No server, no accounts, no network.

**[Play it in your browser](https://osamaishtiaq.github.io/ludo-shareef/)**

- **No capture, no home**: capture a piece before any of yours can enter the home column.
- **Roll first, then move**: bank every number from your sixes, then spend them in any order.
- **A jori is safe**, and **three sixes burn** the turn.

Some of these can be switched off under Settings.

Full rules: [docs/rules.md](docs/rules.md)

## Run it

**Web** (needs Python 3 and a JDK 17+, or Android Studio installed). Opens on http://localhost:8080:

```bash
./scripts/web.sh
```

**Android**: open this folder in Android Studio and run the `android` configuration.

**All checks**:

```bash
./scripts/check.sh
```

The web game must be served over HTTP; opening `index.html` as a file will not load its modules.
Add `?speed=5` to the address to play faster while testing.

**A signed app to share**: see [docs/releasing.md](docs/releasing.md).

## Working on it

Start with [AGENTS.md](AGENTS.md) (the guide for AI agents and people) and [docs/workflow.md](docs/workflow.md).
