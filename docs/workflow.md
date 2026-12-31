# Workflow for AI-driven development

The idea: people review intent (short specs), machines enforce correctness (tests and `check.sh`).

## Which path

| Change | Path |
|---|---|
| Typo, styling tweak, obvious bug | Failing test if it is logic → fix → `check.sh` |
| New or changed rule | `docs/rules.md` → test named after the rule ID → engine → `check.sh` |
| New feature or screen | Full loop below |
| New dependency, tool, module or platform | Decision record in `docs/decisions/`, then the full loop |

## The loop

1. **Specify.** Copy `specs/_template/` to `specs/NNN-name/`. `spec.md` says what and why, never how.
   Every acceptance criterion must be checkable by a test, a command, or a named screen to look at.
   Put guesses under *Assumptions* and unknowns under *Open questions*.
2. **Plan.** `plan.md` says how: files touched, data shapes, risks. A person approves spec and plan here,
   because this is the cheapest place to be wrong.
3. **Tasks.** `tasks.md` splits the plan into steps that each leave the build green. Each names its check.
4. **Implement** one task at a time, test first for anything in `core`.
5. **Verify.** Run `./scripts/check.sh`. For UI, also look at it in the size matrix in `docs/architecture.md`.
6. **Close.** Tick the tasks, move anything durable from the spec into `docs/`, note what was not verified.

## Keeping context useful

- `AGENTS.md` holds only what applies to every change. Details go in `docs/` and are linked.
- One fact, one home. Rules are in `docs/rules.md`; specs cite the ID and do not restate it.
- Anything that must always hold belongs in a test or script, not only in prose.
- Finished specs are history. If they conflict with `docs/`, `docs/` wins.
- Independent tasks may run in parallel only if they touch different modules. `core` changes go first.

## Definition of done

- `./scripts/check.sh` passes.
- Each acceptance criterion is ticked, or listed as not verified with the reason.
- Both clients still behave the same, or the spec says why they differ.
