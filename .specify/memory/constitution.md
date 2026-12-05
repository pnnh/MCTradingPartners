<!--
Sync Impact Report
- Version change: (none) → 1.0.0
- Modified principles: initial ratification
- Added sections: Purpose, Core Principles I–V, Additional Constraints,
  Development Workflow, Governance
- Removed sections: none
- Follow-up TODOs: trading-partner feature principles land with the first
  ratified feature specification
-->

# MCTradingPartners Constitution

## Purpose

MCTradingPartners is a **NeoForge Minecraft 1.21.1 mod** scaffold that will grow
into trading-partner related gameplay or pack tooling. Until a feature
specification says otherwise, the repository MUST stay a buildable empty mod
with the same toolchain discipline as sibling project MCMessageEvents.

## Core Principles

### I. Spec Before Code

Behavior lands only through Spec Kit: specify → plan → tasks → implement.
Agents MUST NOT invent product requirements outside an active feature
specification. Scaffold and toolchain changes that keep the empty mod green MAY
land without a feature folder when they do not change player-facing behavior.

Rationale: keeps Claude and Cursor work comparable across Windows and macOS and
avoids silent scope creep in an empty starter repo.

### II. Shared NeoForge Toolchain

Development MUST stay aligned with the pinned stack in `gradle.properties`
unless a feature plan intentionally retargets it: Minecraft 1.21.1, NeoForge
21.1.251, ModDevGradle 2.0.148, Java 21. Script automation for Spec Kit MUST use
the Python entry points under `.specify/scripts/python/` so the same commands
work on Windows and macOS.

Rationale: sibling mods share one mental model; shell-only scripts break one of
the two developer hosts.

### III. Empty Mod Stays Green

`./gradlew build` MUST succeed. Changes that claim client behavior MUST be
exercised with `./gradlew runClient`. Changes that claim dedicated-server
behavior MUST be exercised with `./gradlew runServer`. Pure helpers MAY use
unit tests without launching the game.

Rationale: the scaffold is the baseline smoke test for every later feature.

### IV. Soft Dependencies Stay Soft

Optional integrations (for example KubeJS or other pack tooling) MUST NOT be
hard load requirements unless a feature specification says so. Types from
optional mods MUST stay off the main `@Mod` entrypoint path so missing jars
cannot crash startup.

Rationale: pack authors often install bridges on only one side or without
scripting runtimes.

### V. Prefer Observation and Contracts Over Silent Mutation

Until a feature specification explicitly allows mutating vanilla or other-mod
behavior, new code SHOULD prefer explicit APIs, events, and documented
contracts. Cancelling, rewriting, or suppressing vanilla systems MUST be called
out in the feature plan's complexity tracking.

Rationale: trading features that touch economy or NPC flows are high-risk for
compatibility; mutation needs an explicit decision.

## Additional Constraints

- Mod id `mctradingpartners`, package `pnnh.mctradingpartners`, distribution BOTH
  unless a feature plan narrows the side.
- `third_part/` holds local reference checkouts and MUST stay gitignored.
- Spec Kit integrations for Claude (`.claude/skills`) and Cursor
  (`.cursor/skills`) MUST stay in sync when skills are upgraded; both MUST
  invoke the Python scripts.
- `displayTest` and dual-side install policy follow each feature's contract; do
  not assume client and server always require each other.
- Feature specs live under `specs/`; one active feature at a time for Spec Kit
  workflows.

## Development Workflow

Work follows Spec Kit:

1. Specify observable behavior and success criteria (`/speckit-specify`).
2. Plan design (`research.md`, `data-model.md`, `contracts/`, `quickstart.md`)
   via `/speckit-plan`.
3. Generate tasks only when implementation is requested (`/speckit-tasks`).
4. Implement only the active feature's tasks (`/speckit-implement`).

Agent skills live under `.claude/skills/speckit-*` and `.cursor/skills/speckit-*`.
Invoke them from Claude Code or Cursor chat (for example `/speckit-specify`).

## Governance

This constitution overrides conflicting local practice. Feature plans MUST pass
the Constitution Check before implementation. A violation needs an entry in that
plan's Complexity Tracking.

Amendments change this file and bump the version:

- MAJOR: remove or redefine a principle.
- MINOR: add a principle or a constraint.
- PATCH: wording that does not change a rule.

**Version**: 1.0.0 | **Ratified**: 2026-12-05 | **Last Amended**: 2026-12-05
