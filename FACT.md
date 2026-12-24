# Despotes FACT 鈥?Project State and Roadmap

> Last updated: 2026-10-05 | Current release: v26.13-Alpha.2 (Pre-Release) | Last stable: v26.12.1

## Current State

### Released versions
- **v26.0** 鈥?five loader lines, input injection, screenshot, overlay, oplog, HTTP/CLI/FileDrop
- **v26.1** 鈥?API Key auth, AI intent translation, AI assistant, world event stream, chat action, container/hotbar
- **v26.2** 鈥?death awareness, perception (self/threats/damage), ASM instrumentation, JavaAgent-for-all (loader mixing), Aprism adaptation, latency telemetry, UX (ping/lookat/long-poll), loader parity
- **v26.3** 鈥?inventory action, recipe query, craft, interact, trade, sort
- **v26.4** 鈥?multiplayer perception (players/server/tablist/scoreboard/coords/whisper)
- **v26.5** 鈥?pathfinding & navigation (goto/follow/stop-nav)
- **v26.6** 鈥?combat system (attack-entity/combat/retreat/shield)
- **v26.7** 鈥?building ops (place-block/dig/fill)
- **v26.8** 鈥?WebSocket transport (RFC 6455, port 25586)
- **v26.9** 鈥?redstone query + schedule/macro/condition automation primitives
- **v26.10-Alpha.1** 鈥?version support expansion: +26.1.2 and +1.21.10 lines (18/20 artifacts; neoforge new lines pending NeoForm build)
- **v26.10** stable: 20/20 artifacts (neoforge-26.1.2 + neoforge-1.21.10 completed)
- **v26.11-Alpha.1** redstone circuit completion (circuit query, redstone-action) + fabric-26.1.2 hardening
- **v26.11** stable: window geometry block (coord conversion), chat title-screen guard, aprism manifest fix, neoforge-1.21.1 classpath fix
- **v26.12-Alpha.1/Alpha.2**: batch control flow (wait/condition/retry), structured error.details, 1.20.1 support across Fabric/Forge/Native (Native via TinyRemapper named→official runtime remap), BC compliance pass (watermarks, version stamps, artifact naming)
- **v26.12-Alpha.3**: fabric-26.1.2 event-stream verified working in-world (prior "silent mixin" was a test-methodology artifact — no code change needed); build de-machining (env-var MDL paths, relative loom-cache paths, JDK hints to machine-global config); neoforge-1.21.4/1.21.10 settings.gradle rootProject.name fix; hermetic GRADLE_USER_HOME workaround documented for NG config bug
- **v26.12-Alpha.4**: Aprism Loader v26.8 adaptation — aprism-26.2 compiles against `Aprism-v26.8-JE-26.2.jar` (com.aprism.api.* unchanged, pure superset; loader adds OfficialMappings + bundled MixinExtras/ASM 9.9); .aje runtime-verified on a vanilla-host 26.2 instance under the v26.8 agent (`performLoad complete`, `DespotesAprismMod onInitialize`, HTTP/WS up, boot line confirmed)
- **v26.12-Alpha.5**: Aprism manifest dependency floor aligned to the adapted loader (`aprism: >=26.8`, previously `>=26.0-Alpha.1` — the stale floor would have let pre-v26.8 loaders attempt to load a v26.8-compiled artifact); `.aje` manifest re-audited (version/id/entrypoint/minecraft+java ranges); 20/20 artifacts + .aje rebuilt on the Alpha.5 stamp
- **v26.12** stable (LTS): batch control flow + structured errors + MC 1.20.1 support across three loaders + Aprism Loader v26.8 adaptation, hardened by production testing. Shutdown fix: `Despotes.shutdown()` was never invoked, so the JDK httpserver's non-daemon dispatcher thread blocked JVM exit and tripped the vanilla client shutdown watchdog — now registered as a JVM shutdown hook with an idempotency guard. Repository robustness: 12 modules (aprism, native ×6, neoforge ×2, plus Mojang-repo additions to native 1.21.x) declared no `repositories`, resolving only via the machine-local `~/.m2`; all now declare explicit `mavenLocal` + `mavenCentral` (+ Mojang/NeoForged where required). 20/20 artifacts + `.aje` built on the v26.12 stamp.
- **v26.12.1** (Sub-Major patch): **multi-instance attribution** — fixes phantom/wrong answers when several Despotes instances run on one machine. `status` now reports `instanceId` (8-hex SHA-256 of the normalised game directory), `instanceName` (folder name) and `gameDir`, plus a `transports.http` block carrying `configuredPort` / `boundPort` / `listening` / `bindError`. The HTTP transport no longer fails silently on a port clash: it logs the clash together with the instance identity and the remedy. Verified by squatting port 25585 with a foreign responder — a caller can now distinguish `instanceId=deadbeef/OTHER-INSTANCE` from the real instance `c9955944`, where the previous release answered identically for both. Ships 17/20 artifacts (see Known issues for the neoforge 1.21.x network block).
- **v26.12.1 + MC 1.21.11** (version expansion on the patch stamp): `native-1.21.11`, `fabric-1.21.11`, `neoforge-1.21.11` modules added (20/21 artifacts). MC 1.21.11 renamed `ResourceLocation` to `net.minecraft.resources.Identifier` and `ResourceKey.location()` to `identifier()` — the two call sites (fabric HudElementRegistry id, player dimension readout) were updated; native/neoforge carry the same one-line dimension fix. Fabric builds against Loader 0.19.5 + fabric-api 0.139.5+1.21.11 on Loom 1.13.6 (Loom 1.11.7 cannot parse the 1.21.11 javadoc format; fabric-api 0.141.x requires Loom >=1.13.3 and newer Looms require Gradle 9). NeoForge builds against NeoForge 21.11.45 with the Vineflower EntitySectionStorage patch hook carried over. All three jars built and verified (173/420/169 KB).
- **v26.13-Alpha.1**: implements the three v26.12 robustness-assessment findings. (1) Application-level shutdown stop: `IGamePlatform.shutdownRequested()` (5 loader impls, MC `isRunning()` probe) is polled from `clientTick()`; the transports stop while the game loop is still alive so the JDK httpserver's non-daemon dispatcher thread ends *before* MC's post-main watchdog fires — the shutdown hook remains as a last-resort net. (2) Unified not-in-world error codes: `awaitOnClientThread` now rethrows `ProtocolError` thrown by the task (previously flattened to null → TIMEOUT); `inventory`/`blocks` now answer `NOT_IN_GAME` exactly like `circuit`/`redstone`; batch condition evaluation catches the rethrown error and takes the else branch. (3) Batch envelope hint: `{"type":"batch"}` now returns an UNKNOWN_TYPE error that names the correct `{"batch":[...]}` envelope. 23/23 artifacts built (7 native incl. 1.21.11, 7 fabric, 6 neoforge, 2 forge, 1 aprism).
- **v26.13-Alpha.1, HUD toggle**: every HUD-bearing loader line (7 fabric, 6 neoforge, 2 forge) registers a "Toggle Despotes HUD" `KeyMapping` under a Despotes controls category, with `en_us`/`zh_cn` label entries; the client tick handler consumes clicks and flips the existing common `Overlay.visible` state, so hide/restore needs no extra render logic. Default key: F8 (fabric reads `visualization.toggleKey` from `despotes.json`; neoforge/forge register F8 directly and let the vanilla Controls screen own rebinding). API notes: MC 1.21.9+ renamed the keybind category to a registered `KeyMapping.Category` (`Category.register(ResourceLocation)` on 1.21.10, `Identifier` on 1.21.11+); fabric-api 26.x renamed the module to `fabric-key-mapping-api-v1` (`KeyMappingHelper.registerKeyMapping`), while 1.20.1-1.21.11 fabric lines use `fabric-key-binding-api-v1` (`KeyBindingHelper.registerKeyBinding`). Runtime-verified end-to-end on fabric-1.21.11 (MDL instance `bpm-l193`, MC 1.21.11, fabric loader 0.19.3): HUD visible -> injected F8 via Despotes `{"type":"key"}` -> hidden -> F8 -> restored (screenshots hud-A/B/C in workspace `.backups`). 15 artifacts rebuilt (fabric x7, neoforge x6, forge x2); the native/aprism lines carry no HUD rendering, so they are unaffected.
- **v26.13-Alpha.1 published (2026-10-04)**: GitHub Pre-Release with 25 assets (23 runtime jars + Aprism `.aje` + Native 1.20.1 `-named`). Tag `v26.13-Alpha.1` is SSH-signed and GitHub-verifies (`verified: true`) - the first Verified tag in this repository (historical tags v26.12.1 and earlier carry no signature; future releases must sign). Additional runtime verification performed on the released build: two graceful `mdl kill` shutdowns logged `[Despotes] client closing; stopping transports...` with no post-main watchdog crash and no crash report; `inventory`/`blocks` at the title screen answer `NOT_IN_GAME`; `{"type":"batch"}` returns the UNKNOWN_TYPE envelope hint while the correct `{"batch":[...]}` envelope executes normally. Pre-Release note lives at `releases/v26.13-Alpha.1/RELEASE_NOTES.md` (gitignored, published to GitHub Releases).
- **v26.13-Alpha.2**: fixes the screenshot endpoint on the 1.21.9+ render pipeline, found while running the v26.13-Alpha.1 release on neoforge-1.21.11. `HttpTransport.handleScreenshot` invokes `IGamePlatform.beginCapture` on the HTTP worker thread, but every platform implementation called `Screenshot.takeScreenshot`/`RenderSystem.getDevice()` directly - MC 1.21.9+ asserts render-thread affinity and rejects worker submissions (`Rendersystem called from wrong thread`), so every screenshot request answered `TIMEOUT`. Fix: all 22 platform `beginCapture` implementations now schedule the capture on the client thread via `mc.execute(...)`, matching the documented contract ("The submission happens on the client thread"); the 26.2/aprism lines wrap their custom GPU-readback pipelines the same way. Runtime-verified on two distinct implementation patterns: neoforge-1.21.11 (`Screenshot.takeScreenshot` path - title-screen capture 427 KB) and fabric-26.2 (custom `GpuBuffer` readback path - title-screen capture 421 KB); both on the released-standby Alpha.2 binaries. 23/23 runtime jars + `.aje` + `-named` built on the Alpha.2 stamp. Note: the local MDL 26.6.0-alpha.3 install of NeoForge 21.11.45 produces a `minecraft-client-patched-21.11.45.jar` whose manifest lacks the `Minecraft-Dists` attribute (21.10.64/26.x have it), which makes FML refuse to boot (`NeoForge dev environment Minecraft jar does not have a Minecraft-Dists attribute`); this is an MDL-side install defect, worked around locally by adding `Minecraft-Dists: client` to that jar's manifest. Report upstream.
- **Open finding (planned for a later alpha): startup focus-yield race.** With `window.grabFocusOnStart=false` the boot path calls `setWindowMinimized(true)` and immediately schedules `setWindowMinimized(false)` on the next client-thread task; on Windows the RESTORE can be swallowed while the minimize animation is still running, leaving the game window stuck minimized (observed once on neoforge-1.21.11; `hwnd minimized=True` while the game ran, screenshots then raced the throttled 10-fps render path). Workaround for tests: set `grabFocusOnStart: true` in `despotes.json`. Candidate fix: drive the restore from a delayed tick (e.g. `dispatcher.scheduleInTicks(10, ...)`) instead of the immediate next-task restore.
- **v26.13-Alpha.2 published (2026-10-05)**: GitHub Pre-Release with 25 assets; tag `v26.13-Alpha.2` SSH-signed and GitHub-verified (`verified: true`). Release note at `releases/v26.13-Alpha.2/RELEASE_NOTES.md` (gitignored). This release carries only the screenshot thread-affinity fix plus the stamp bump; the startup focus-yield race remains the top candidate for the next alpha.
- **native-26.4.1 module + SDL3 non-activating focus yield (2026-12-24, local build)**: new `native-26.4.1` module compiles against the vanilla 26.4.1 client (JDK 25) and adapts the native platform to 26.4.1's SDL3 window backend: `Window.handle()` window handle, SDL3 minimize/restore, GPU readback screenshot API, and SDL3 mouse-button numbering (protocol buttons 0/1/2 left/right/middle mapped to SDL 1/3/2; 3/4 mapped to 4/5). `window.grabFocusOnStart=false` now routes through new `IGamePlatform.restoreWindowWithoutFocus()` (default keeps legacy restore for other modules); `native-26.4.1` overrides it with Win32 `ShowWindow(hwnd, SW_SHOWNOACTIVATE)` using the HWND from SDL3 window properties and JDK FFM `user32.dll` lookup, so the un-minimize does not steal foreground; if the non-activating path fails on Windows it stays minimized instead of calling activating SDL restore. Verified on MDL instance `sails-26.4` (MC 26.4.1): foreground stayed `ChatGPT` before and after launch, game window restored (`iconic=false`), fps ~45, HTTP queries/actions/screenshots working. Caveat: SDL3 `Window.isFocused()` returns true even while minimized, so `status.windowFocused` is unreliable on 26.4.1. Artifact: `native-26.4.1/build/libs/Despotes-v26.13-Alpha.2-native-26.4.1.jar` installed as `sails-26.4/despotes-agent.jar`; not yet committed/published to GitHub Releases. Legacy modules still use the old minimize+immediate-restore path (the neoforge-1.21.11 race note above remains open for them).

### Version scheme
Per BC skill spec: `v{Year}.{Major}-Alpha.{N}` — Major range 0-∞ valid through 2026-12-31 for v26. Each major: Alpha.1-9 (Pre-Release), then bare version (Release).

### Branch model
- `main` — docs/spec only
- `native` — primary dev line (premain javaagent + Mixin + ASM)
- `fabric` / `neoforge` / `forge` / `aprism` — loader branches, ff-merged from native

### Build matrix (20 artifacts)
| Loader | MC versions | JDK |
|---|---|---|
| native | 1.20.1, 1.21.1, 1.21.4, 1.21.10, 26.1.2, 26.2, 26.4.1 (local) | 25 (26.x), 21 (1.21.x), 17 (1.20.x) |
| fabric | 1.20.1, 1.21.1, 1.21.4, 1.21.10, 26.1.2, 26.2 | same |
| neoforge | 1.21.1, 1.21.4, 1.21.10, 26.1.2, 26.2 | same |
| forge | 1.20.1, 1.21.1 | same |
| aprism | 26.2 | 25 |

### Implemented actions
key, type, chat, move, look (delta/absolute/lookat), function, click, use (attack/useItem/placeBlock/drop/pickBlock), mouse, screenshot, status, screen, inventory, self, threats, world, blocks, entities, target, container, hotbar, respawn, ping, ai, pending, config-reload

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

### Implemented queries
status (incl. lifecycle/latency), screen (incl. kind:death), inventory, self (30+ vitals), threats (hostile+projectile, targetingYou), world (biome/time/difficulty/isDay), blocks, entities, target, container, pending

### Event stream (GET /events?since=N and wait=MS)
chat, system, overlay, death, respawn, world_joined, world_left, damage

### MDL test instances
- despotes-neo-26.2 (neoforge 26.2.0.51-beta, MC 26.2)
- despotes-neo-1214 (neoforge 21.4.157, MC 1.21.4)
- despotes-neo-1211 (neoforge 21.1.248, MC 1.21.1)
- despotes-fab-1201 (fabric, MC 1.20.1)
- despotes-fab-1211 (fabric, MC 1.21.1)
- despotes-fab-1214 (fabric, MC 1.21.4)
- despotes-test-26.2 (fabric 0.19.3, MC 26.2)
- despotes-forge-1201 (forge 47.1.3, MC 1.20.1)
- despotes-forge-1211 (forge, MC 1.21.1)
- despotes-nat-262 (vanilla, MC 26.2) 鈥?for javaagent
- despotes-nat-1214 (vanilla, MC 1.21.4)
- despotes-nat-1211 (vanilla, MC 1.21.1)
- apr-test (aprism, MC 26.2)

### MDL launch with agent
```
mdl launch <instance> --agent --agent-port 25585 --detach
mdl game status <instance>
```

### BC skill compliance audit (2026-08-26)
- SSH signing: ACTIVE (commit.gpgsign=true + ssh signing key registered on GitHub; local allowedSignersFile configured, git log %G?=G). Historical commits verified Good.
- RELEASE_NOTES.md: untracked from repo per Git Control rule 2 (notes live on GitHub Releases); future files gitignored.
- Release criteria gap: v26.11 stable had 1 formal regression round + Alpha.1 full-chain tests; spec requires 3+ rounds for a Release. Future stables must accumulate 3 rounds (log each in FACT.md).
- Robustness assessment: REQUIRED before planning each new Major Version — 30-min simulated usage + malicious-attack test against the previous Major. Not yet performed for v26.11; must precede v26.12 planning.
- Annual Edition: v26.2026 planning starts early December 2026, committed no later than 2026-12-31.
- Branch model: loader-branch model (Aprism docs §12) intentionally supersedes the skill's per-Major-branch rule for this repo.

### v26.11 robustness assessment (2026-08-26, input for v26.12 planning)
- Hostile-input attack (17 malformed/malicious payloads against live fabric-26.2 instance): 14 handled gracefully by the protocol layer (ok:true with sane defaults or structured 4xx errors) — nonexistent types, empty type, missing required fields, wrong types (keys as string), out-of-range (hotbar 999), missing params, non-JSON body (400 BAD_REQUEST). No crash from any payload.
- Session terminated early by HOST OOM: parallel-session instances (acb_prod x2, -Xmx8G each) left 1.1GB free; game died during chunk render (exit -1, zero Despotes exceptions in log) — environmental, not attack-induced.
- Assessment: protocol layer robust; no Serious-level findings. v26.12 may proceed. Re-test recommended when host memory is free.

### v26.12 robustness assessment (2026-09-17, input for v26.13 planning)
- Setup: MC 26.2 / Fabric Loader 0.19.3, `bct-a262-fab` with the released `Despotes-v26.12-fabric-26.2.jar`; HTTP 25585 + WS 25586, security gate enabled (token not required).
- Simulated usage (title-screen and in-world contexts): 14 query/action probes — `status`/`self`/`world`/`screen`/`target`/`pending`/`container`/`hotbar`/`threats` answered normally; `circuit`/`redstone` returned the correct structured `NOT_IN_GAME` (v26.11 guard); `inventory`/`blocks` returned `TIMEOUT` rather than `NOT_IN_GAME`. All replies kept the stable `ok`/`error.code` envelope; no crash from any query.
- Finding 1 (LOW, consistency): `inventory` and `blocks` answer `TIMEOUT` when queried outside a world, whereas `circuit`/`redstone` answer `NOT_IN_GAME`. Same precondition, two different codes — worth unifying in v26.13 so agents can branch on one code.
- Finding 2 (MEDIUM, documented below): the post-main shutdown watchdog crash is reproducible on demand (`mdl kill` / any external close). Root cause re-characterised with an isolated JDK probe (see Known issues) — the v26.12 shutdown hook is inert by construction; an application-level stop is required.
- Finding 3 (LOW, docs): the batch control flow introduced in v26.12 uses the `{"batch":[...]}` envelope, not `{"type":"batch"}`; a first probe with `type:batch` was answered `UNKNOWN_TYPE` (correct behaviour, but the docs/examples are the only discoverable place — consider an explicit hint in the error message).
- Environmental note: two of three launches died during the mixin/atlas phase because parallel sessions held the host at ~1.3 GB free (a peer instance ran with `-Xmx8022M`); no Despotes exception in any log. Re-runs required `--no-queue` to bypass MDL's global instance lock.
- Assessment: **no Serious-level findings**; protocol layer stable, structured-error contract holds, no crash attributable to Despotes input handling. v26.13 planning inputs: (a) unify not-in-world error codes, (b) application-level shutdown stop, (c) minor protocol hint for unknown batch envelopes.
### v26.12-A2 Minecraft 1.20.1 support audit (2026-08-27)
- Fabric 1.20.1: clean Java 17 build + MDL world test passed (self, world, inventory, circuit, screenshot).
- Forge 1.20.1: clean Java 17 build passed; existing MDL instance exits at ModLauncher with LoadLibrary runtime_path not defined before Despotes loads. This is an MDL/instance runtime layout issue, not a mod failure.
- Native 1.20.1: previous agent was build-only (transformer targeted named 
et/minecraft/client/Minecraft, while vanilla runtime is obfuscated enn). Fixed with a TinyRemapper named-to-official packaging task plus official transformer targets (enn.s() / ex.a). Runtime validation: transformer hit and reported Minecraft transform OK, native core booted, HTTP 25599 came up, tick hook activated, ping/screen passed.

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

### Known issues

- **neoforge 1.21.x rebuild blocked by network environment (2026-09-17, v26.12.1)**: `piston-meta.mojang.com` is unreachable from this host (TLS handshake reset, direct *and* via the local proxy), so NeoGradle cannot refresh its version manifest. Secondary damage compounds it: partially-downloaded archives leave `zip END header not found` in the isolated Gradle home, and re-seeding the machine-local `~/.m2` re-triggers the NeoGradle 7.1.38 MavenLocal descriptor mutation bug. `neoforge-26.1.2` and `neoforge-26.2` rebuilt fine (their pipeline artifacts were already resident). v26.12.1 therefore ships **17/20** artifacts; `neoforge-1.21.1/1.21.4/1.21.10` remain at their v26.12 builds — they carry the same `common/` code minus this patch's instance-identity fields. Rebuild them when `piston-meta.mojang.com` is reachable again.
- **Post-main shutdown watchdog crash (open, LOW–MEDIUM; re-characterised 2026-09-17)**: the vanilla client shutdown watchdog can still kill the process with `Client shutdown from post-main` when the JVM is asked to exit while Despotes' HTTP transport is listening. Root cause pinned down with an isolated probe: the JDK `HttpServer` spawns a **non-daemon** `HTTP-Dispatcher` thread; `Runtime.addShutdownHook` therefore **never runs** (a hook only executes after all non-daemon threads end), so `Despotes.shutdown()` cannot rescue the exit path — crash-report dumps show `DestroyJavaVM` with no `Despotes-Shutdown` thread. Empirically: the probe hangs with **and** without the hook; calling `server.stop(0)` from a normal thread does terminate the dispatcher (verified), so an application-level stop before MC's post-main watchdog is the viable fix. Planned for v26.13: expose a `shutdownRequested()` probe on `IGamePlatform` (5 loader impls) and call `shutdown()` from `clientTick()` when the client begins closing, or replace the JDK httpserver with a daemon-threaded implementation. Impact: cosmetic crash report + slight exit delay; the game still exits and no world data is lost (MC saves before the watchdog fires).
- **Aprism v26.8 × fabric-hosted launches broken (upstream, found 2026-09-05)**: the refreshed Aprism agent jar bundles ASM 9.9 while MDL's game classpath carries `mdl/libraries org.ow2.asm:asm:9.10.1`; Fabric Loader 0.19.3 `LoaderUtil.verifyClasspath` hard-fails on ANY duplicate ASM source (`Knot.<clinit>` → `ExceptionInInitializerError`). MDL (26.5.0-alpha.7) auto-restores removed libraries, so file-level workarounds do not persist. Verified workarounds: run the Aprism line on a **vanilla-host instance** (`--loader none` + `--aprism`) — the v26.8 agent bootstraps vanilla directly and Despotes .aje loads fully; also note Aprism's manifest resolver is stricter on fabric hosts (modmenu required an unresolvable `fabric-resource-loader-v1`). Needs upstream fix (MDL classpath dedup or Aprism ASM relocation).
  - **RESOLVED (2026-09-16)**: upstream shipped `Aprism-v26.9-Alpha.8-JE-26.2-fabric-host.jar` with relocated ASM (base-asm=0, packages moved to `aprism/libs/asm/`); Fabric Loader 0.19.3 `verifyClasspath` passes and 48 fabric mods load cleanly. Attach recipe via MDL `--javaagent "<jar>=aprismVersion=v26.9-Alpha.8;mcEdit=JE;mcVersion=26.2;gameRoot=<gameRoot>"` (arg format per `AprismAgent.parseArgs`; MDL `--aprism` still auto-attaches the non-relocated v26.8 agent). End-to-end verified: `runtime initialized: v26.9-Alpha.8 / JE / 26.2`, `performLoad complete: 2 mod(s)`, boot report `[OK] mod despotes 26.12.0 (76 ms)` — Despotes `.aje` fully initializes on a fabric host for the first time in the v26.12 era. Vanilla-host (`--loader none` + `--aprism`) remains the zero-args path. Upstream-provided fix; no Despotes code change required.
- ~~Root gradle.properties still at v26.0-Alpha.2~~ RESOLVED (v26.12-Alpha.2 compliance pass: stamp aligned, stale JDK paths moved to machine-global `~/.gradle/gradle.properties`)
- neoforge-1.21.1 config-time NG bug: NeoGradle 7.1.38's `CommonProjectPlugin` exclusiveContent realization (line ~131-134, lwjgl-freetype filter) mutates all repository descriptors including MavenLocal; if any resolution preceded it in the container, the build dies with "Cannot mutate content repository descriptor MavenLocal after repository has been used". RELIABLE WORKAROUND (v26.12-Alpha.3): run the build under an isolated `GRADLE_USER_HOME` (e.g. workspace `.gradle-hermetic/`) + `JAVA_TOOL_OPTIONS` proxy for central/neoforged maven; transient central TLS resets may require 1-2 retries per module. Additionally, `neoforge-1.21.4`/`1.21.10` settings.gradle carried a copy-pasted rootProject.name (fixed in Alpha.3).
- v26.2 14-artifact full runtime verification never completed
- MDL instances have older mod versions installed
- neoforge-1.21.10: needs the Vineflower decompile-failure patch hook (added in its build.gradle: neoFormTransformSource doLast rewrites the illegal `$VF: Couldn't be decompiled` lambda in EntitySectionStorage.java:120); recompile passes after patch. Legacy NeoForge 21.1.248 jars must NOT be on its compile classpath (they shadow 21.10 classes). Artifact built and shipped.
- **fabric-26.1.2 event-stream RESOLVED (v26.12-Alpha.3)**: the MessageCaptureMixin was never broken. Root cause of the "silently not applied" diagnosis: test sessions never entered a world, so `ClientPacketListener` never loaded and the mixin never had a chance to apply. In-world verification (v26.12-Alpha.2 artifact, identical code): static-block + ctor-inject logs fire on world join, `handleSystemChat`/`handleDisguisedChat`/`handlePlayerChat` injections publish `system`/`chat` events to the event stream end-to-end (verified via `type` action + `GET /events`). Lesson: event-stream verification MUST include an in-world step; title-screen-only sessions cannot exercise packet-handler mixins.
- **neoforge-1.21.4 RESOLVED (v26.12)**: the mapping divergence was classpath pollution (stale 21.1.248 jars + mdl/libraries fileTree shadowing neoform 21.4.157). Clean classpath compiles unmodified; first true-21.4 artifact (167KB) shipped in v26.11 release, superseding legacy builds.
- Cross-project FACT audit (2026-08-26) outcomes:
  - Aprism [FINDING] empty MANIFEST.MF 鈫?FIXED: aprism jar/.aje now carry Implementation-* metadata (Gradle 9 removed project.manifest/Zip.metaInf 鈥?manifest generated as file, placed via from+into).
  - Aprism [BLOCKER] click coordinate space 鈫?ADDRESSED: screen query embeds `window` block {physicalWidth, physicalHeight, width, height, guiScale}; conversion formula physical/guiScale. Verified 854x480 / 427x240 / scale 2.
  - Refact report "process vanished after death" 鈫?LifeCycleMonitor audited: publishes events only, no process control. Death-time disappearance attributed to mdl idle-timeout on quiet death screens.
  - Prismate blocked-on-tooling 鈫?RESOLVED: fabric-26.2 artifacts exist since v26.10.
  - v26.12 diagnosis: fabric-api 0.155.2 message-api has NO client-side mixins (server-only: MinecraftServerMixin/PlayerListMixin) 鈥?ClientReceiveMessageEvents can never fire. A packet-level MessageCaptureMixin (handleSystemChat/handlePlayerChat/handleDisguisedChat, with ctor-injection diagnostics) compiles and ships but its class never loads under fabric loader 0.19.2 on 26.1.2 鈥?the mixin config is silently not applied. Static-block and ctor-inject logs never appear; no mixin errors in log. Next lever: run with JVM mixin debug flags via a custom launch script (mdl has no JVM-arg passthrough), or check whether fabric loader 0.19.2 requires a refmap/`minVersion` in mixins.json for non-remapped environments. Chat sending unaffected; 26.2+ lines unaffected.

### RESOLVED 鈥?v26.1-native + Aprism dual-agent crash (reported 2026-08-23)
- Symptom: Despotes-v26.1-native-26.2.jar attached alongside Aprism agent on MC 26.2 鈫?game silently dies ~2 s after title screen (no crash report, no hs_err, log truncates after texture-atlas creation). Reproduced 3x by reporting agent; isolation confirmed Despotes as the killer (Aprism-only run survives).
- Root cause: v26.1 native predates the v26.2-Alpha.4 loader-mixing guard. Its transformer weaves hooks into game classes defined by Aprism's classloader; woven callbacks then reference agent classes invisible from that loader 鈫?hard crash inside the game loop. (v26.2-Alpha.4 release notes documented this exact historical failure mode.)
- Fix verification (2026-08-23): Vanilla 26.2 instance, Aprism v26.6 agent + Despotes v26.10-Alpha.1 native co-attached 鈫?process alive 4+ min past title screen, boot OK, HTTP 25585 responds `v26.10-Alpha.1 loader=native` (companion/pump mode). v26.10 clean.
- **v26.10** stable: 20/20 artifacts (neoforge-26.1.2 + neoforge-1.21.10 completed)
- **v26.11-Alpha.1** redstone circuit completion (circuit query, redstone-action) + fabric-26.1.2 hardening
- **v26.11** stable: window geometry block (coord conversion), chat title-screen guard, aprism manifest fix, neoforge-1.21.1 classpath fix
- Disposition: v26.1-native-26.2.jar must NOT be used with Aprism (or any loader) co-attached 鈥?superseded by v26.2+ native artifacts which carry the guard. Reporting agent should register Despotes-v26.10-Alpha.1-native-26.2.jar (or later) for the JEI in-world activation verification.
- **v26.10** stable: 20/20 artifacts (neoforge-26.1.2 + neoforge-1.21.10 completed)
- **v26.11-Alpha.1** redstone circuit completion (circuit query, redstone-action) + fabric-26.1.2 hardening
- **v26.11** stable: window geometry block (coord conversion), chat title-screen guard, aprism manifest fix, neoforge-1.21.1 classpath fix

---

## Roadmap (v26.3 to v27.2, 10 minor versions)

### v26.3 鈥?Interaction: Inventory and World Interaction
- A1: inventory action (moveSlot, drop stack, split)
- A2: equip action (armor equip/unequip)
- A3: recipe query (recipe book)
- A4: craft action (crafting table + result extraction)
- A5: interact action (right-click block/entity: doors, levers, villagers)
- A6: trade query+action (villager offers, execute trade)
- A7: drop enhancement (specific count)
- A8: sort action (inventory auto-sort)
- A9: RC full regression

### v26.4 鈥?Multiplayer Server Perception
- A1: players query (nearby players, name/UUID/distance/health/gear)
- A2: server query (MOTD, TPS estimate, online count, ping)
- A3: tablist query (tab list with latency)
- A4: scoreboard query (teams, scores, objectives)
- A5: player join/leave/death events
- A6: whisper action (/msg + private message events)
- A7: coords query (spawn, world border, key locations)
- A8: AFK guard (auto-respond config.afkGuard)
- A9: RC full regression

<!-- GitHub@NDBlockConnect | BlockConnect@StarsailsClover -->

### v26.5 鈥?Pathfinding and Navigation
- A1-A9: A* pathfinding, follow entity, avoid threats, walkable/climbable/hazard tags, jump/fall/swim, goto composite, nav events, waypoints

### v26.6 鈥?Combat System
- A1-A9: Attack entity by UUID, combat query, auto-combat, retreat, weapon switch, shield, combat events, PvP detection

### v26.7 鈥?Building and Block Operations
- A1-A9: Precise place, blueprint build, schematic loading, fill, mine, materials query, build events, undo

### v26.8 鈥?WebSocket Transport and Real-time Streaming
- MUST complete 1.20.x-26.x version support expansion before this
- A1-A9: WS transport, event push, screen stream, status push, multi-client, reconnect, config, HTTP compat

### v26.9 鈥?Redstone and Automation (v26 line finale)
- A1-A9: Redstone query/action, repeater/notepad, circuit topology, schedule cron, macro record/replay, condition rules

### Version Support Expansion (before v26.8)
Expand MC version coverage: add 1.20.x (beyond 1.20.1), 1.21.x intermediate versions, 26.1.x where feasible. Target: support 1.20.x through 26.x across all loaders.

### v27.0 鈥?Cross-version Major Upgrade
- A1-A9: MC 27.x adapt, protocol v2, batch control flow, loader ecosystem, Aprism 27.x, backward compat, unified stream, perf baseline

### v27.1 鈥?Multi-task and State Management
- A1-A9: Named tasks, scheduler, tasks query, persistence, task events, sequence action, interrupt handling, config

### v27.2 鈥?Plugin System and Extension Ecosystem
- A1-A9: Plugin SPI, JAR loading, custom actions/events, plugin config, lifecycle events, API docs, MCP bridge
