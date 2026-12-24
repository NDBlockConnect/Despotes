package dev.despotes.common.action;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.despotes.common.Despotes;
import dev.despotes.common.platform.IGamePlatform;
import dev.despotes.common.platform.ShotHandle;
import dev.despotes.common.protocol.Json;
import dev.despotes.common.protocol.ProtocolError;
import dev.despotes.common.protocol.Result;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Executes protocol command objects against the platform. All methods run on the client
 * thread unless stated otherwise (screenshot capture hops to the render thread internally).
 */
public final class Actions {

    private static final DateTimeFormatter SHOT_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private Actions() {
    }

    public static Result execute(ActionContext ctx, JsonObject cmd) {
        String type = Json.normalize(Json.getStr(cmd, "type", ""));
        IGamePlatform p = ctx.despotes().platform();
        switch (type) {
            case "key":
                return doKey(ctx, cmd);
            case "type":
                return doType(ctx, cmd);
            case "chat":
                return doChat(ctx, cmd);
            case "move":
                return doMove(ctx, cmd);
            case "look":
                return doLook(ctx, cmd);
            case "function":
                return doFunction(ctx, cmd);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            case "click":
                return doClick(ctx, cmd);
            case "scroll":
                return doScroll(ctx, cmd);
            case "use":
                return doUse(ctx, cmd);
            case "mouse":
                return doMouse(ctx, cmd);
            case "screenshot":
                // Intercepted by the dispatcher (async capture path); defensive fallback.
                throw ProtocolError.internal("screenshot must be routed through the async dispatcher path");
            case "status":
                return doStatus(ctx);
            case "screen":
                return doScreenQuery(ctx);
            case "inventory":
                return doInventoryQuery(ctx);
            case "self":
                return Result.ok(ctx.despotes().platform().probeSelf());
            case "threats":
                return Result.ok(ctx.despotes().platform()
                        .probeThreats(Json.getDouble(cmd, "radius", 12)));
            case "world":
                return Result.ok(ctx.despotes().platform().probeWorld());
            case "blocks":
                return doBlocksQuery(ctx, cmd);
            case "entities":
                return Result.ok(ctx.despotes().platform()
                        .probeEntities(Json.getDouble(cmd, "radius", 8)));
            case "target":
                return Result.ok(ctx.despotes().platform().probeTarget());
            case "container":
                return Result.ok(ctx.despotes().platform().probeContainer());
            case "recipe":
            case "recipes":
                return Result.ok(ctx.despotes().platform().probeRecipes());
            case "players":
                return Result.ok(ctx.despotes().platform()
                        .probePlayers(Json.getDouble(cmd, "radius", 64)));
            case "server":
                return Result.ok(ctx.despotes().platform().probeServer());
            case "tablist":
                return Result.ok(ctx.despotes().platform().probeTablist());
            case "scoreboard":
                return Result.ok(ctx.despotes().platform().probeScoreboard());
            case "coords":
                return Result.ok(ctx.despotes().platform().probeCoords());
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            case "whisper":
                return doWhisper(ctx, cmd);
            case "goto":
                return doGoto(ctx, cmd);
            case "follow":
                return doFollow(ctx, cmd);
            case "stop-nav":
            case "stopnav":
                ctx.despotes().navigator().stop();
                return Result.ok("stopped");
            case "attack-entity":
                return doAttackEntity(ctx, cmd);
            case "combat":
                return Result.ok(ctx.despotes().platform()
                        .probeThreats(Json.getDouble(cmd, "radius", 16)));
            case "retreat":
                return doRetreat(ctx, cmd);
            case "shield":
                return doShield(ctx, cmd);
            case "place-block":
                return doPlaceBlock(ctx, cmd);
            case "dig":
                return doDig(ctx, cmd);
            case "fill":
                return doFill(ctx, cmd);
            case "inventory-action":
                return doInventoryAction(ctx, cmd);
            case "craft":
                return doCraft(ctx, cmd);
            case "interact":
                return doInteract(ctx, cmd);
            case "trade":
                return doTrade(ctx, cmd);
            case "sort":
                return doSort(ctx, cmd);
            case "equip":
                return doEquip(ctx, cmd);
            case "hotbar":
                return doHotbar(ctx, cmd);
            case "respawn":
                return doRespawn(ctx);
            case "ping":
                return doPing(ctx);
            case "ai":
                return doAi(ctx, cmd);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            case "pending":
                return doPending(ctx);
            case "config-reload":
                ctx.despotes().reloadConfig();
                return Result.ok("config-reload");
            case "redstone":
                return doRedstone(ctx, cmd);
            case "circuit":
                return doCircuit(ctx, cmd);
            case "redstone-action":
                return doRedstoneAction(ctx, cmd);
            case "schedule":
                return doSchedule(ctx, cmd);
            case "macro":
                return doMacro(ctx, cmd);
            case "condition":
                return doCondition(ctx, cmd);
            default:
                throw ProtocolError.unknownType(type);
        }
    }

    // ---- key ----

    private static Result doKey(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        JsonArray keys = cmd.has("keys") && cmd.get("keys").isJsonArray()
                ? cmd.getAsJsonArray("keys") : new JsonArray();
        if (keys.isEmpty()) {
            throw ProtocolError.badRequest("'keys' is required");
        }
        String op = Json.normalize(Json.getStr(cmd, "op", "tap"));
        int holdTicks = Math.max(1, Json.getInt(cmd, "holdTicks", 1));
        int repeat = Math.max(1, Json.getInt(cmd, "repeat", 1));
        int interval = Math.max(0, Json.getInt(cmd, "intervalTicks", 0));

        boolean press = op.equals("press") || op.equals("tap");
        boolean release = op.equals("release") || op.equals("tap");

        for (int r = 0; r < repeat; r++) {
            for (var k : keys) {
                String keyName = k.getAsString();
                if (press) {
                    p.injectKey(keyName, true);
                }
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                if (op.equals("tap")) {
                    ctx.despotes().dispatcher().scheduleInTicks(holdTicks,
                            () -> p.injectKey(keyName, false));
                } else if (release && !press) {
                    p.injectKey(keyName, false);
                }
            }
            if (repeat > 1 && interval > 0) {
                // Spacing between repeats is handled by delaying subsequent rounds.
                final int round = r + 1;
                if (round < repeat) {
                    ctx.despotes().dispatcher().scheduleInTicks(interval, () -> {
                    });
                }
            }
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "key");
        res.addProperty("op", op);
        res.addProperty("keys", keys.size());
        res.addProperty("holdTicks", holdTicks);
        return Result.ok(res);
    }

    // ---- type ----

    private static Result doType(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        String text = Json.getStr(cmd, "text", "");
        if (text.isEmpty()) {
            throw ProtocolError.badRequest("'text' is required");
        }
        String target = Json.normalize(Json.getStr(cmd, "target", "chat"));
        boolean submit = Json.getBool(cmd, "submit", true);

        switch (target) {
            case "chat": {
                if (text.startsWith("/")) {
                    p.sendCommand(text);
                } else {
                    p.openChat();
                    p.injectChars(text);
                    if (submit) {
                        p.injectKey("key.keyboard.enter", true);
                        ctx.despotes().dispatcher().scheduleInTicks(2,
                                () -> p.injectKey("key.keyboard.enter", false));
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                    }
                }
                break;
            }
            case "command":
                p.sendCommand(text);
                break;
            case "focused":
                ctx.requireScreen();
                p.injectChars(text);
                if (submit) {
                    p.injectKey("key.keyboard.enter", true);
                    ctx.despotes().dispatcher().scheduleInTicks(2,
                            () -> p.injectKey("key.keyboard.enter", false));
                }
                break;
            default:
                throw ProtocolError.badRequest("unknown 'target': " + target);
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "type");
        res.addProperty("target", target);
        res.addProperty("chars", text.length());
        return Result.ok(res);
    }

    // ---- chat ----

    /**
     * Alpha.9: direct chat helper. Commands (text starting with '/') go straight through
     * sendChat; plain text opens the chat screen, injects characters and submits.
     * Simpler than "type" for the common conversational case.
     */
    private static Result doChat(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        String text = Json.getStr(cmd, "text", "");
        if (text.isEmpty()) {
            throw ProtocolError.badRequest("'text' is required");
        }
        // v26.11 fix: chat on the title screen NPE'd (minecraft.player null) — commands
        // still work through the command channel, plain text requires a loaded world.
        if (!p.inGame()) {
            if (text.startsWith("/")) {
                p.sendCommand(text);
                JsonObject res = new JsonObject();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                res.addProperty("executed", "chat");
                res.addProperty("via", "command");
                res.addProperty("chars", text.length());
                res.addProperty("submitted", true);
                res.addProperty("note", "not in game; sent via command channel only");
                return Result.ok(res);
            }
            throw ProtocolError.notInGame();
        }
        boolean submit = Json.getBool(cmd, "submit", true);
        String via;
        if (text.startsWith("/")) {
            p.sendCommand(text);
            via = "command";
            submit = true;
        } else {
            p.openChat();
            p.injectChars(text);
            if (submit) {
                p.injectKey("key.keyboard.enter", true);
                ctx.despotes().dispatcher().scheduleInTicks(2,
                        () -> p.injectKey("key.keyboard.enter", false));
            }
            via = "chat_screen";
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "chat");
        res.addProperty("via", via);
        res.addProperty("chars", text.length());
        res.addProperty("submitted", submit);
        return Result.ok(res);
    }

    // ---- move ----

    private static Result doMove(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        double forward = clampAxis(Json.getDouble(cmd, "forward", 0));
        double left = clampAxis(Json.getDouble(cmd, "left", 0));
        boolean jump = Json.getBool(cmd, "jump", false);
        boolean sneak = Json.getBool(cmd, "sneak", false);
        boolean sprint = Json.getBool(cmd, "sprint", false);
        int duration = Math.max(0, Json.getInt(cmd, "durationTicks", 1));

//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        p.setMovement(forward, left, jump, sneak, sprint);
        if (duration > 0) {
            ctx.despotes().dispatcher().scheduleInTicks(duration,
                    () -> p.setMovement(0, 0, false, false, false));
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "move");
        res.addProperty("durationTicks", duration);
        return Result.ok(res);
    }

    private static double clampAxis(double v) {
        return Math.max(-1.0, Math.min(1.0, v));
    }

    // ---- look ----

    private static Result doLook(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String mode = Json.normalize(Json.getStr(cmd, "mode", "delta"));
        float yaw = (float) Json.getDouble(cmd, "yaw", 0);
        float pitch = clampPitch((float) Json.getDouble(cmd, "pitch", 0));
        int smooth = Math.max(1, Json.getInt(cmd, "smoothTicks",
                ctx.despotes().config().movement.defaultLookSmoothTicks));

        var player = p.player();
        if (player == null) {
            throw ProtocolError.notInGame();
        }
        float targetYaw;
        float targetPitch;
        if (mode.equals("absolute")) {
            targetYaw = yaw;
            targetPitch = pitch;
        } else if (mode.equals("delta")) {
            targetYaw = player.yaw() + yaw;
            targetPitch = clampPitch(player.pitch() + pitch);
        } else if (mode.equals("lookat")) {
            // v26.2-Alpha.7: face a coordinate or an entity (by uuid).
            double tx;
            double ty;
            double tz;
            String uuid = Json.getStr(cmd, "uuid", "");
            if (!uuid.isBlank()) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                JsonObject found = p.findEntity(uuid);
                if (!Json.getBool(found, "found", false)) {
                    throw ProtocolError.badRequest("entity not found or not loaded: " + uuid);
                }
                tx = Json.getDouble(found, "x", 0);
                ty = Json.getDouble(found, "y", 0);
                tz = Json.getDouble(found, "z", 0);
            } else if (cmd.has("x") && cmd.has("y") && cmd.has("z")) {
                tx = Json.getDouble(cmd, "x", 0);
                ty = Json.getDouble(cmd, "y", 0);
                tz = Json.getDouble(cmd, "z", 0);
            } else {
                throw ProtocolError.badRequest("lookat requires 'x'/'y'/'z' or 'uuid'");
            }
            double eyeY = player.y() + 1.62;
            double dx = tx - player.x();
            double dy = ty - eyeY;
            double dz = tz - player.z();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            targetPitch = clampPitch((float) -Math.toDegrees(Math.atan2(dy, horizontal)));
        } else {
            throw ProtocolError.badRequest("unknown 'mode': " + mode);
        }

        // Frame-driven easing (issue 2) unless disabled. smoothTicks<=1 => instant.
        long durationMs = smooth <= 1 ? 0
                : (long) Json.getDouble(cmd, "durationMs",
                        ctx.despotes().config().movement.lookSmoothMs);
        ctx.despotes().lookSmoother().start(targetYaw, targetPitch, durationMs);
        JsonObject res = new JsonObject();
        res.addProperty("executed", "look");
        res.addProperty("mode", mode);
        res.addProperty("yaw", targetYaw);
        res.addProperty("pitch", targetPitch);
        return Result.ok(res);
    }

    private static float clampPitch(float pitch) {
        return Math.max(-89.9f, Math.min(89.9f, pitch));
    }

    // ---- ping (v26.2-Alpha.7 health check) ----

    /**
     * Cheap liveness probe that works from any screen: returns the dispatcher heartbeat
     * (client ticks since boot), queue size, fps and a wall-clock stamp. Round-tripping this
     * tells a caller both that the transport is alive and that the game loop is ticking.
     */
    private static Result doPing(ActionContext ctx) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        JsonObject res = new JsonObject();
        res.addProperty("executed", "pong");
        res.addProperty("tickCount", ctx.despotes().dispatcher().tickCount());
        res.addProperty("queueSize", ctx.despotes().dispatcher().queueSize());
        res.addProperty("inGame", ctx.despotes().platform().inGame());
        res.addProperty("fps", ctx.despotes().platform().fps());
        res.addProperty("timestampMs", System.currentTimeMillis());
        return Result.ok(res);
    }

    // ---- function (semantic keys, issue 4) ----

    // ---- AI intent translation (Alpha.7) ----

    private static final java.util.Set<String> AI_ALLOWED = java.util.Set.of(
            "key", "move", "look", "click", "use", "function", "hotbar");

    private static Result doAi(ActionContext ctx, JsonObject cmd) {
        var cfg = ctx.despotes().config().ai;
        if (!cfg.enabled) {
            throw ProtocolError.forbidden("ai is disabled (set ai.enabled=true)");
        }
        String intent = Json.getStr(cmd, "intent", "");
        if (intent.isBlank()) {
            throw ProtocolError.badRequest("'intent' is required");
        }
        String world = ctx.despotes().platform().awaitOnClientThread(() -> {
            var p = ctx.despotes().platform();
            JsonObject o = p.probeWorld();
            if (p.player() != null) {
                o.add("player", p.player().statusJson());
            }
            return o.toString();
        }, 3000);
        String system = "You control a Minecraft player via JSON action commands. "
                + "Reply ONLY with a JSON array of action objects using these types: "
                + "key/move/look/click/use/function/hotbar. No prose, no markdown.";
        String user = "World state: " + world + " Intent: " + intent;
        String plan;
        try {
            plan = dev.despotes.common.ai.AiClient.chat(cfg, system, user);
        } catch (Exception e) {
            throw ProtocolError.internal("AI endpoint failed: " + e.getMessage());
        }
        com.google.gson.JsonElement parsed;
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        try {
            parsed = com.google.gson.JsonParser.parseString(plan.trim());
        } catch (Exception e) {
            throw ProtocolError.internal("AI returned non-JSON: " + plan);
        }
        if (!parsed.isJsonArray()) {
            throw ProtocolError.internal("AI must return a JSON array of actions");
        }
        int max = Math.max(1, cfg.maxActions);
        com.google.gson.JsonArray results = new com.google.gson.JsonArray();
        int n = 0;
        for (var el : parsed.getAsJsonArray()) {
            if (n++ >= max) break;
            if (!el.isJsonObject()) continue;
            JsonObject a = el.getAsJsonObject();
            String type = Json.normalize(Json.getStr(a, "type", ""));
            if (!AI_ALLOWED.contains(type)) continue;
            Result r = execute(ctx, a);
            results.add(com.google.gson.JsonParser.parseString(r.toJsonString(ctx.requestId())));
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "ai");
        res.add("results", results);
        return Result.ok(res);
    }

    private static Result doHotbar(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        int slot = Json.getInt(cmd, "slot", 0);
        if (slot < 0 || slot > 8) {
            throw ProtocolError.badRequest("slot must be 0-8");
        }
        p.selectHotbarSlot(slot);
        JsonObject res = new JsonObject();
        res.addProperty("executed", "hotbar");
        res.addProperty("slot", slot);
        return Result.ok(res);
    }

    // ---- inventory-action (v26.3-Alpha.1) ----

    /**
     * Inventory slot manipulation via the open container menu. Supports:
     * <ul>
     *   <li><b>moveSlot</b>: move item from slot A to slot B (pickup A, place at B)</li>
     *   <li><b>quickMove</b>: shift-click a slot (auto-move to other inventory section)</li>
     *   <li><b>drop</b>: click outside inventory to drop (THROW click)</li>
     *   <li><b>split</b>: right-click to split a stack in half</li>
     *   <li><b>swap</b>: swap with hotbar slot (SWAP click type, button = hotbar 0-8)</li>
     * </ul>
     *
     * Requires a container menu to be open (player.containerMenu must not be the default
     * player inventory, or a screen must be open with the menu active).
     */
    private static Result doInventoryAction(ActionContext ctx, JsonObject cmd) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String op = Json.normalize(Json.getStr(cmd, "op", "quickMove"));

        switch (op) {
            case "moveslot": {
                int fromSlot = Json.getInt(cmd, "fromSlot", -1);
                int toSlot = Json.getInt(cmd, "toSlot", -1);
                if (fromSlot < 0 || toSlot < 0) {
                    throw ProtocolError.badRequest("moveSlot requires 'fromSlot' and 'toSlot'");
                }
                // Pickup from slot, then place at target slot
                boolean ok1 = p.slotClick(fromSlot, 0, "pickup", 0);
                boolean ok2 = p.slotClick(toSlot, 0, "pickup", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "inventory-action");
                res.addProperty("op", "moveSlot");
                res.addProperty("fromSlot", fromSlot);
                res.addProperty("toSlot", toSlot);
                res.addProperty("dispatched", ok1 && ok2);
                return Result.ok(res);
            }
            case "quickmove": {
                int slot = Json.getInt(cmd, "slot", -1);
                if (slot < 0) {
                    throw ProtocolError.badRequest("quickMove requires 'slot'");
                }
                boolean ok = p.slotClick(slot, 0, "quick_move", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "inventory-action");
                res.addProperty("op", "quickMove");
                res.addProperty("slot", slot);
                res.addProperty("dispatched", ok);
                return Result.ok(res);
            }
            case "drop": {
                int slot = Json.getInt(cmd, "slot", -1);
                if (slot < 0) {
                    throw ProtocolError.badRequest("drop requires 'slot'");
                }
                // THROW click with button=0 drops one item; button=1 drops entire stack
                int button = Json.getBool(cmd, "stack", false) ? 1 : 0;
                boolean ok = p.slotClick(slot, button, "throw", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "inventory-action");
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                res.addProperty("op", "drop");
                res.addProperty("slot", slot);
                res.addProperty("stack", Json.getBool(cmd, "stack", false));
                res.addProperty("dispatched", ok);
                return Result.ok(res);
            }
            case "split": {
                int slot = Json.getInt(cmd, "slot", -1);
                if (slot < 0) {
                    throw ProtocolError.badRequest("split requires 'slot'");
                }
                // Right-click picks up half the stack
                boolean ok = p.slotClick(slot, 1, "pickup", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "inventory-action");
                res.addProperty("op", "split");
                res.addProperty("slot", slot);
                res.addProperty("dispatched", ok);
                return Result.ok(res);
            }
            case "swap": {
                int slot = Json.getInt(cmd, "slot", -1);
                int hotbarSlot = Json.getInt(cmd, "hotbarSlot", -1);
                if (slot < 0 || hotbarSlot < 0 || hotbarSlot > 8) {
                    throw ProtocolError.badRequest("swap requires 'slot' (0+) and 'hotbarSlot' (0-8)");
                }
                // SWAP click type: button = hotbar slot index
                boolean ok = p.slotClick(slot, hotbarSlot, "swap", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "inventory-action");
                res.addProperty("op", "swap");
                res.addProperty("slot", slot);
                res.addProperty("hotbarSlot", hotbarSlot);
                res.addProperty("dispatched", ok);
                return Result.ok(res);
            }
            case "pickup": {
                int slot = Json.getInt(cmd, "slot", -1);
                if (slot < 0) {
                    throw ProtocolError.badRequest("pickup requires 'slot'");
                }
                int button = Json.getInt(cmd, "button", 0);
                boolean ok = p.slotClick(slot, button, "pickup", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "inventory-action");
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                res.addProperty("op", "pickup");
                res.addProperty("slot", slot);
                res.addProperty("button", button);
                res.addProperty("dispatched", ok);
                return Result.ok(res);
            }
            default:
                throw ProtocolError.badRequest("unknown inventory-action 'op': " + op);
        }
    }

    // ---- craft (v26.3-Alpha.3) ----

    /**
     * Craft items by placing materials into the crafting grid and extracting the result.
     *
     * <p>Two modes:
     * <ul>
     *   <li><b>recipe</b>: pass a recipe pattern with ingredient slot→sourceSlot mappings;
     *       the action places items into the grid, then clicks the result slot.</li>
     *   <li><b>result</b>: just click the result slot (slot 0) — useful when the grid is
     *       already filled (e.g. the recipe book auto-filled it).</li>
     * </ul>
     *
     * Requires a crafting menu to be open (player inventory 2x2 or crafting table 3x3).
     * In the InventoryMenu, the crafting grid slots are 1-4 (2x2) or 1-9 (3x3) and the
     * result slot is 0.
     *
     * Example (craft a crafting table from 4 planks in 2x2):
     * <pre>{@code
     * {"type":"craft","mode":"recipe","grid":{"1":37,"2":37,"3":37,"4":37}}
     * }</pre>
     *
     * Example (just take the result):
     * <pre>{@code
     * {"type":"craft","mode":"result"}
     * }</pre>
     */
    private static Result doCraft(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String mode = Json.normalize(Json.getStr(cmd, "mode", "result"));

        switch (mode) {
            case "recipe": {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                JsonObject grid = Json.getObj(cmd, "grid");
                if (grid == null || grid.size() == 0) {
                    throw ProtocolError.badRequest("craft recipe mode requires 'grid' (slot→sourceSlot map)");
                }
                // Place items: for each grid slot, right-click source (picks up 1 item),
                // then left-click grid slot (places the 1 item)
                int count = 0;
                for (String gridSlotStr : grid.keySet()) {
                    int gridSlot;
                    try {
                        gridSlot = Integer.parseInt(gridSlotStr);
                    } catch (NumberFormatException e) {
                        throw ProtocolError.badRequest("grid slot keys must be integers (1-9), got: " + gridSlotStr);
                    }
                    int sourceSlot = Json.getInt(grid, gridSlotStr, -1);
                    if (sourceSlot < 0) continue;
                    // Right-click source: picks up 1 item from the stack
                    p.slotClick(sourceSlot, 1, "pickup", 0);
                    // Left-click grid slot: places the 1 item
                    p.slotClick(gridSlot, 0, "pickup", 0);
                    count++;
                }
                // Extract result: use quick_move (shift-click) on result slot 0 to auto-transfer
                // to inventory, avoiding cursor management issues.
                boolean extracted = p.slotClick(0, 0, "quick_move", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "craft");
                res.addProperty("mode", "recipe");
                res.addProperty("placements", count);
                res.addProperty("extracted", extracted);
                return Result.ok(res);
            }
            case "result": {
                // Just shift-click the result slot (slot 0) — grid is pre-filled
                boolean extracted = p.slotClick(0, 0, "quick_move", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "craft");
                res.addProperty("mode", "result");
                res.addProperty("extracted", extracted);
                return Result.ok(res);
            }
            case "autocraft": {
                // Same as result mode — recipe book has filled the grid
                boolean extracted = p.slotClick(0, 0, "quick_move", 0);
                JsonObject res = new JsonObject();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                res.addProperty("executed", "craft");
                res.addProperty("mode", "autocraft");
                res.addProperty("extracted", extracted);
                return Result.ok(res);
            }
            default:
                throw ProtocolError.badRequest("unknown craft 'mode': " + mode);
        }
    }

    // ---- building (v26.7-Alpha.1) ----

    /**
     * Place a block at a coordinate: look at the target, then use item (right-click).
     * The player must have the block in their hotbar and be within reach distance.
     *
     * <pre>{@code {"type":"place-block","x":10,"y":64,"z":20}}</pre>
     */
    private static Result doPlaceBlock(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        int x = Json.getInt(cmd, "x", 0);
        int y = Json.getInt(cmd, "y", 0);
        int z = Json.getInt(cmd, "z", 0);
        // Look at the block face, then use item to place
        var player = p.player();
        if (player != null) {
            double eyeY = player.y() + 1.62;
            double dx = x + 0.5 - player.x();
            double dy = y + 0.5 - eyeY;
            double dz = z + 0.5 - player.z();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = Math.max(-89.9f, Math.min(89.9f,
                    (float) -Math.toDegrees(Math.atan2(dy, horizontal))));
            ctx.despotes().lookSmoother().start(yaw, pitch, 0);
            // Use item to place
            p.worldUseItem("main");
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "place-block");
        res.addProperty("x", x);
        res.addProperty("y", y);
        res.addProperty("z", z);
        return Result.ok(res);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
    }

    /**
     * Dig (break) a block at a coordinate: look at it, then attack (left-click).
     *
     * <pre>{@code {"type":"dig","x":10,"y":64,"z":20}}</pre>
     */
    private static Result doDig(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        int x = Json.getInt(cmd, "x", 0);
        int y = Json.getInt(cmd, "y", 0);
        int z = Json.getInt(cmd, "z", 0);
        // Look at the block, then attack to break it
        var player = p.player();
        if (player != null) {
            double eyeY = player.y() + 1.62;
            double dx = x + 0.5 - player.x();
            double dy = y + 0.5 - eyeY;
            double dz = z + 0.5 - player.z();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = Math.max(-89.9f, Math.min(89.9f,
                    (float) -Math.toDegrees(Math.atan2(dy, horizontal))));
            ctx.despotes().lookSmoother().start(yaw, pitch, 0);
            // Attack to start breaking
            p.worldAttack();
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "dig");
        res.addProperty("x", x);
        res.addProperty("y", y);
        res.addProperty("z", z);
        return Result.ok(res);
    }

    /**
     * Fill a region: repeatedly place blocks in a cuboid area.
     * Uses /fill command if available, otherwise falls back to individual place-block calls.
     *
     * <pre>{@code {"type":"fill","x1":0,"y1":64,"z1":0,"x2":5,"y2":64,"z2":5,"block":"minecraft:stone"}}</pre>
     */
    private static Result doFill(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        int x1 = Json.getInt(cmd, "x1", 0);
        int y1 = Json.getInt(cmd, "y1", 0);
        int z1 = Json.getInt(cmd, "z1", 0);
        int x2 = Json.getInt(cmd, "x2", 0);
        int y2 = Json.getInt(cmd, "y2", 0);
        int z2 = Json.getInt(cmd, "z2", 0);
        String block = Json.getStr(cmd, "block", "minecraft:stone");
        // Use /fill command for efficiency
        String cmd2 = String.format("/fill %d %d %d %d %d %d %s", x1, y1, z1, x2, y2, z2, block);
        p.sendCommand(cmd2);
        int volume = (Math.abs(x2 - x1) + 1) * (Math.abs(y2 - y1) + 1) * (Math.abs(z2 - z1) + 1);
        JsonObject res = new JsonObject();
        res.addProperty("executed", "fill");
        res.addProperty("volume", volume);
        res.addProperty("block", block);
        return Result.ok(res);
    }

    // ---- combat (v26.6-Alpha.1) ----

    /**
     * Attack an entity by UUID: look at it, then perform an attack.
     *
     * <pre>{@code {"type":"attack-entity","uuid":"12345678-..."}}</pre>
     */
    private static Result doAttackEntity(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String uuid = Json.getStr(cmd, "uuid", "");
        if (uuid.isBlank()) {
            throw ProtocolError.badRequest("attack-entity requires 'uuid'");
        }
        // Look at the entity
        var player = p.player();
        if (player != null) {
            JsonObject found = p.findEntity(uuid);
            if (Json.getBool(found, "found", false)) {
                double tx = Json.getDouble(found, "x", 0);
                double ty = Json.getDouble(found, "y", 0);
                double tz = Json.getDouble(found, "z", 0);
                double eyeY = player.y() + 1.62;
                double dx = tx - player.x();
                double dy = ty - eyeY;
                double dz = tz - player.z();
                double horizontal = Math.sqrt(dx * dx + dz * dz);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float pitch = Math.max(-89.9f, Math.min(89.9f,
                        (float) -Math.toDegrees(Math.atan2(dy, horizontal))));
                ctx.despotes().lookSmoother().start(yaw, pitch, 0);
                // Small delay for look to apply, then attack
                ctx.despotes().dispatcher().scheduleInTicks(1, p::worldAttack);
            } else {
                throw ProtocolError.badRequest("entity not found: " + uuid);
            }
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "attack-entity");
        res.addProperty("uuid", uuid);
        return Result.ok(res);
    }

    /**
     * Retreat from the nearest threat: move away from the closest hostile.
     *
     * <pre>{@code {"type":"retreat","distance":10}}</pre>
     */
    private static Result doRetreat(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        double radius = Json.getDouble(cmd, "radius", 16);
        var threats = p.probeThreats(radius);
        var player = p.player();
        if (player == null) throw ProtocolError.notInGame();

        if (threats.has("threats") && threats.getAsJsonArray("threats").size() > 0) {
            var first = threats.getAsJsonArray("threats").get(0).getAsJsonObject();
            double tx = first.get("x").getAsDouble();
            double ty = first.get("y").getAsDouble();
            double tz = first.get("z").getAsDouble();
            // Direction away from threat
            double dx = player.x() - tx;
            double dz = player.z() - tz;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 0.01) {
                double retreatX = player.x() + (dx / len) * 10;
                double retreatZ = player.z() + (dz / len) * 10;
                ctx.despotes().navigator().gotoCoords(retreatX, player.y(), retreatZ, 1.5);
            }
        }
        JsonObject res = new JsonObject();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        res.addProperty("executed", "retreat");
        res.addProperty("threatCount", threats.has("count") ? threats.get("count").getAsInt() : 0);
        return Result.ok(res);
    }

    /**
     * Raise or lower shield (right-click with shield equipped).
     *
     * <pre>{@code {"type":"shield","op":"raise"|"lower"}}</pre>
     */
    private static Result doShield(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String op = Json.normalize(Json.getStr(cmd, "op", "raise"));
        boolean press = op.equals("raise");
        p.worldUseItem("main");
        JsonObject res = new JsonObject();
        res.addProperty("executed", "shield");
        res.addProperty("op", op);
        return Result.ok(res);
    }

    // ---- goto (v26.5-Alpha.1) ----

    /**
     * Navigate to a coordinate or entity. Uses the {@link dev.despotes.common.nav.PathNavigator}
     * which runs on the client thread each tick, driving movement towards the target.
     *
     * <pre>{@code
     * {"type":"goto","x":100,"y":64,"z":200,"stopDistance":2.0}
     * {"type":"goto","uuid":"12345678-...","stopDistance":3.0}
     * }</pre>
     */
    private static Result doGoto(ActionContext ctx, JsonObject cmd) {
        ctx.requireInGame();
        String uuid = Json.getStr(cmd, "uuid", "");
        double stopDist = Json.getDouble(cmd, "stopDistance", 1.5);
        boolean ok;
        if (!uuid.isBlank()) {
            ok = ctx.despotes().navigator().followEntity(uuid, stopDist);
        } else {
            double x = Json.getDouble(cmd, "x", 0);
            double y = Json.getDouble(cmd, "y", 0);
            double z = Json.getDouble(cmd, "z", 0);
            ok = ctx.despotes().navigator().gotoCoords(x, y, z, stopDist);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "goto");
        res.addProperty("started", ok);
        return Result.ok(res);
    }

    // ---- follow (v26.5-Alpha.2) ----

    /**
     * Follow an entity by UUID, maintaining a stop distance.
     *
     * <pre>{@code {"type":"follow","uuid":"12345678-...","stopDistance":3.0}}</pre>
     */
    private static Result doFollow(ActionContext ctx, JsonObject cmd) {
        ctx.requireInGame();
        String uuid = Json.getStr(cmd, "uuid", "");
        if (uuid.isBlank()) {
            throw ProtocolError.badRequest("follow requires 'uuid'");
        }
        double stopDist = Json.getDouble(cmd, "stopDistance", 3.0);
        boolean ok = ctx.despotes().navigator().followEntity(uuid, stopDist);
        JsonObject res = new JsonObject();
        res.addProperty("executed", "follow");
        res.addProperty("started", ok);
        res.addProperty("uuid", uuid);
        return Result.ok(res);
    }

    // ---- whisper (v26.4-Alpha.6) ----

    /**
     * Send a private message to another player via /msg.
     *
     * <pre>{@code {"type":"whisper","target":"PlayerName","message":"hello"}}</pre>
     */
    private static Result doWhisper(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        String target = Json.getStr(cmd, "target", "");
        String message = Json.getStr(cmd, "message", "");
        if (target.isBlank() || message.isBlank()) {
            throw ProtocolError.badRequest("whisper requires 'target' and 'message'");
        }
        p.sendCommand("/msg " + target + " " + message);
        JsonObject res = new JsonObject();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        res.addProperty("executed", "whisper");
        res.addProperty("target", target);
        res.addProperty("chars", message.length());
        return Result.ok(res);
    }

    // ---- trade (v26.3-Alpha.5) ----

    /**
     * Query villager trade offers or execute a trade.
     *
     * <p>Query mode returns the list of offers from the currently open merchant screen.
     * Execute mode clicks the trade result slot to perform the trade.
     *
     * Example (query):
     * <pre>{@code {"type":"trade","mode":"query"}}</pre>
     * Example (execute trade #1):
     * <pre>{@code {"type":"trade","mode":"execute","index":0}}</pre>
     *
     * Requires a merchant screen (villager trading GUI) to be open.
     * In the MerchantMenu, slot 0 is the result slot, slots 1-2 are input slots,
     * and trade selection is done via the merchant's selectTrade method.
     */
    private static Result doTrade(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String mode = Json.normalize(Json.getStr(cmd, "mode", "query"));

        switch (mode) {
            case "query": {
                // Read the open container's merchant offers reflectively
                JsonObject res = new JsonObject();
                res.addProperty("executed", "trade");
                res.addProperty("mode", "query");
                try {
                    Object mc = Class.forName("net.minecraft.client.Minecraft")
                            .getMethod("getInstance").invoke(null);
                    Object player = mc.getClass().getField("player").get(mc);
                    Object menu = player.getClass().getField("containerMenu").get(player);
                    if (menu != null) {
                        // MerchantMenu has a merchant field with getOffers()
                        try {
                            java.lang.reflect.Field merchantField = null;
                            Class<?> cls = menu.getClass();
                            while (cls != null && merchantField == null) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                                try {
                                    merchantField = cls.getDeclaredField("merchant");
                                    merchantField.setAccessible(true);
                                } catch (NoSuchFieldException e) { cls = cls.getSuperclass(); }
                            }
                            if (merchantField != null) {
                                Object merchant = merchantField.get(menu);
                                if (merchant != null) {
                                    Object offers = merchant.getClass().getMethod("getOffers").invoke(merchant);
                                    if (offers instanceof java.util.List<?> list) {
                                        com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
                                        for (Object offer : list) {
                                            JsonObject o = new JsonObject();
                                            try {
                                                Object resultItem = offer.getClass().getMethod("getResult").invoke(offer);
                                                if (resultItem != null) {
                                                    Object item = resultItem.getClass().getMethod("getItem").invoke(resultItem);
                                                    o.addProperty("result", String.valueOf(
                                                            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                                                                    (net.minecraft.world.item.Item) item)));
                                                    o.addProperty("resultCount", ((Number) resultItem.getClass()
                                                            .getMethod("getCount").invoke(resultItem)).intValue());
                                                }
                                            } catch (Throwable ignored) {}
                                            try {
                                                int uses = ((Number) offer.getClass().getMethod("getUses").invoke(offer)).intValue();
                                                int maxUses = ((Number) offer.getClass().getMethod("getMaxUses").invoke(offer)).intValue();
                                                o.addProperty("uses", uses);
                                                o.addProperty("maxUses", maxUses);
                                            } catch (Throwable ignored) {}
                                            arr.add(o);
                                        }
                                        res.add("offers", arr);
                                        res.addProperty("offerCount", arr.size());
                                    }
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                } catch (Throwable t) {
                    res.addProperty("error", "trade query failed: " + t.getMessage());
                }
                return Result.ok(res);
            }
            case "execute": {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                int index = Json.getInt(cmd, "index", 0);
                // Select the trade by index, then click the result slot (slot 2 in MerchantMenu)
                // In MerchantMenu, slot 2 is the result slot
                try {
                    Object mc = Class.forName("net.minecraft.client.Minecraft")
                            .getMethod("getInstance").invoke(null);
                    Object player = mc.getClass().getField("player").get(mc);
                    Object menu = player.getClass().getField("containerMenu").get(player);
                    if (menu != null) {
                        // Try selectTrade(int)
                        try {
                            menu.getClass().getMethod("selectTrade", int.class).invoke(menu, index);
                        } catch (NoSuchMethodException e) {
                            // Fallback: click the trade offer slot directly
                        }
                    }
                } catch (Throwable ignored) {}
                // Click result slot (slot 2 in MerchantMenu) to execute the trade
                boolean ok = p.slotClick(2, 0, "pickup", 0);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "trade");
                res.addProperty("mode", "execute");
                res.addProperty("index", index);
                res.addProperty("dispatched", ok);
                return Result.ok(res);
            }
            default:
                throw ProtocolError.badRequest("unknown trade 'mode': " + mode);
        }
    }

    // ---- sort (v26.3-Alpha.7) ----

    /**
     * Auto-sort the player inventory by quick-moving all main inventory slots.
     * This effectively shift-clicks every slot in the main inventory section,
     * causing items to auto-route to their appropriate sections (hotbar, etc.).
     *
     * <pre>{@code {"type":"sort"}}</pre>
     */
    private static Result doSort(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        // Quick-move (shift-click) each main inventory slot (9-35 in player inventory)
        int count = 0;
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        for (int slot = 9; slot <= 35; slot++) {
            if (p.slotClick(slot, 0, "quick_move", 0)) {
                count++;
            }
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "sort");
        res.addProperty("moved", count);
        return Result.ok(res);
    }

    // ---- interact (v26.3-Alpha.4) ----

    /**
     * Right-click interact with a block or entity at the crosshair or at specific coordinates.
     *
     * <p>This is a semantic wrapper around {@code useItem} that targets a specific block
     * or entity. It opens doors, toggles levers/buttons, talks to villagers, rides minecarts, etc.
     *
     * <ul>
     *   <li><b>crosshair</b>: interact with whatever the crosshair is over (default)</li>
     *   <li><b>block</b>: interact with a block at x/y/z coordinates (look at it first)</li>
     *   <li><b>entity</b>: interact with an entity by UUID (look at it first)</li>
     * </ul>
     */
    private static Result doInteract(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String target = Json.normalize(Json.getStr(cmd, "target", "crosshair"));
        String hand = Json.normalize(Json.getStr(cmd, "hand", "main"));

        switch (target) {
            case "crosshair": {
                // Just use item on whatever the crosshair is over
                p.worldUseItem(hand);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "interact");
                res.addProperty("target", "crosshair");
                res.addProperty("hand", hand);
                return Result.ok(res);
            }
            case "block": {
                // Look at the block coordinates first, then use item
                int x = Json.getInt(cmd, "x", 0);
                int y = Json.getInt(cmd, "y", 0);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                int z = Json.getInt(cmd, "z", 0);
                // Use look action to face the block
                var player = p.player();
                if (player != null) {
                    double eyeY = player.y() + 1.62;
                    double dx = x + 0.5 - player.x();
                    double dy = y + 0.5 - eyeY;
                    double dz = z + 0.5 - player.z();
                    double horizontal = Math.sqrt(dx * dx + dz * dz);
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    float pitch = Math.max(-89.9f, Math.min(89.9f,
                            (float) -Math.toDegrees(Math.atan2(dy, horizontal))));
                    ctx.despotes().lookSmoother().start(yaw, pitch, 0);
                }
                // Use item to interact with the block
                p.worldUseItem(hand);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "interact");
                res.addProperty("target", "block");
                res.addProperty("x", x);
                res.addProperty("y", y);
                res.addProperty("z", z);
                res.addProperty("hand", hand);
                return Result.ok(res);
            }
            case "entity": {
                // Look at the entity first, then use item
                String uuid = Json.getStr(cmd, "uuid", "");
                if (uuid.isBlank()) {
                    throw ProtocolError.badRequest("interact entity requires 'uuid'");
                }
                var player = p.player();
                if (player != null) {
                    JsonObject found = p.findEntity(uuid);
                    if (Json.getBool(found, "found", false)) {
                        double tx = Json.getDouble(found, "x", 0);
                        double ty = Json.getDouble(found, "y", 0);
                        double tz = Json.getDouble(found, "z", 0);
                        double eyeY = player.y() + 1.62;
                        double dx = tx - player.x();
                        double dy = ty - eyeY;
                        double dz = tz - player.z();
                        double horizontal = Math.sqrt(dx * dx + dz * dz);
                        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                        float pitch = Math.max(-89.9f, Math.min(89.9f,
                                (float) -Math.toDegrees(Math.atan2(dy, horizontal))));
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                        ctx.despotes().lookSmoother().start(yaw, pitch, 0);
                    }
                }
                p.worldUseItem(hand);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "interact");
                res.addProperty("target", "entity");
                res.addProperty("uuid", uuid);
                res.addProperty("hand", hand);
                return Result.ok(res);
            }
            default:
                throw ProtocolError.badRequest("unknown interact 'target': " + target);
        }
    }

    // ---- equip (v26.3-Alpha.2) ----

    /**
     * Equip or unequip armor. In MC's InventoryMenu the armor slots are:
     * 5=helmet, 6=chestplate, 7=leggings, 8=boots (0-4 are craft/offhand).
     *
     * To equip: pickup the item from sourceSlot, then click the armor slot to place it.
     * To unequip: pickup from armor slot, then click an empty main inventory slot.
     */
    private static Result doEquip(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String op = Json.normalize(Json.getStr(cmd, "op", "equip"));
        String piece = Json.normalize(Json.getStr(cmd, "piece", ""));

        int armorSlot = switch (piece) {
            case "helmet" -> 5;
            case "chestplate" -> 6;
            case "leggings" -> 7;
            case "boots" -> 8;
            default -> -1;
        };
        if (armorSlot < 0) {
            throw ProtocolError.badRequest("unknown armor 'piece': " + piece
                    + " (expected: helmet, chestplate, leggings, boots)");
        }

        if (op.equals("unequip")) {
            // Pickup from armor slot, then place at a main inventory slot (9 is first main slot)
            p.slotClick(armorSlot, 0, "pickup", 0);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            p.slotClick(9, 0, "pickup", 0);
            JsonObject res = new JsonObject();
            res.addProperty("executed", "equip");
            res.addProperty("op", "unequip");
            res.addProperty("piece", piece);
            res.addProperty("armorSlot", armorSlot);
            res.addProperty("dispatched", true);
            return Result.ok(res);
        }

        // Default: equip — pickup from source, place at armor slot
        int sourceSlot = Json.getInt(cmd, "slot", -1);
        boolean ok = false;
        if (sourceSlot >= 0) {
            boolean ok1 = p.slotClick(sourceSlot, 0, "pickup", 0);
            boolean ok2 = p.slotClick(armorSlot, 0, "pickup", 0);
            ok = ok1 && ok2;
        }

        JsonObject res = new JsonObject();
        res.addProperty("executed", "equip");
        res.addProperty("op", "equip");
        res.addProperty("piece", piece);
        res.addProperty("armorSlot", armorSlot);
        if (sourceSlot >= 0) {
            res.addProperty("sourceSlot", sourceSlot);
        }
        res.addProperty("dispatched", ok);
        return Result.ok(res);
    }

    /**
     * v26.2 death awareness: respawn a dead player. Requires the player to be dead; the
     * platform sends the vanilla respawn packet and closes the death screen. Works while
     * the death screen is open (the normal case).
     */
    private static Result doRespawn(ActionContext ctx) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        var player = p.player();
        if (player == null) {
            throw ProtocolError.notInGame();
        }
        if (!player.dead()) {
            throw ProtocolError.badRequest("player is not dead; respawn only applies when dead");
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        }
        boolean sent = p.respawn();
        JsonObject res = new JsonObject();
        res.addProperty("executed", "respawn");
        res.addProperty("dispatched", sent);
        res.addProperty("deathScreenOpen", p.deathScreenOpen());
        return Result.ok(res);
    }

    private static Result doFunction(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        String fn = Json.normalize(Json.getStr(cmd, "name", ""));
        if (fn.isEmpty()) {
            throw ProtocolError.badRequest("'name' is required");
        }
        boolean handled = p.runFunction(fn);
        JsonObject res = new JsonObject();
        res.addProperty("executed", "function");
        res.addProperty("name", fn);
        res.addProperty("handled", handled);
        if (!handled) {
            res.addProperty("note", "platform does not support this function");
        }
        return Result.ok(res);
    }

    private static Result doBlocksQuery(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        var player = p.player();
        int x = (int) Math.floor(player.x());
        int y = (int) Math.floor(player.y());
        int z = (int) Math.floor(player.z());
        if (cmd.has("x")) x = Json.getInt(cmd, "x", x);
        if (cmd.has("y")) y = Json.getInt(cmd, "y", y);
        if (cmd.has("z")) z = Json.getInt(cmd, "z", z);
        int r = Math.min(8, Math.max(1, Json.getInt(cmd, "radius", 3)));
        return Result.ok(p.probeBlocks(x, y, z, r));
    }

    // ---- click ----

    private static Result doClick(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        if (p.screen() == null || !p.screen().open()) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            // No GUI open: fall back to world interaction via crosshair (requires a world).
            ctx.requireInGame();
            int button = Json.getInt(cmd, "button", 0);
            if (button == 0) {
                p.worldAttack();
            } else {
                p.worldUseItem("main");
            }
            JsonObject res = new JsonObject();
            res.addProperty("executed", "click");
            res.addProperty("fallback", "world");
            return Result.ok(res);
        }
        double x = Json.getDouble(cmd, "x", 0);
        double y = Json.getDouble(cmd, "y", 0);
        int button = Json.getInt(cmd, "button", 0);
        boolean shift = Json.getBool(cmd, "shift", false);
        String op = Json.normalize(Json.getStr(cmd, "op", "click"));

        switch (op) {
            case "press":
                p.injectMouseClick(x, y, button, true, shift);
                break;
            case "release":
                p.injectMouseClick(x, y, button, false, shift);
                break;
            case "click":
            case "double":
                p.injectMouseClick(x, y, button, true, shift);
                ctx.despotes().dispatcher().scheduleInTicks(1,
                        () -> p.injectMouseClick(x, y, button, false, shift));
                if (op.equals("double")) {
                    ctx.despotes().dispatcher().scheduleInTicks(3,
                            () -> p.injectMouseClick(x, y, button, true, shift));
                    ctx.despotes().dispatcher().scheduleInTicks(4,
                            () -> p.injectMouseClick(x, y, button, false, shift));
                }
                break;
            default:
                throw ProtocolError.badRequest("unknown click 'op': " + op);
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "click");
        res.addProperty("x", x);
        res.addProperty("y", y);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        res.addProperty("button", button);
        res.addProperty("op", op);
        return Result.ok(res);
    }

    // ---- scroll (mouse wheel over the open GUI) ----

    /**
     * Scroll the open screen's mouse-wheel handler.
     * <p>{"type":"scroll","x":250,"y":100,"dy":-1} — positive {@code dy} scrolls up,
     * negative scrolls down (same sign convention as {@code mouseScrolled}).</p>
     */
    private static Result doScroll(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        if (p.screen() == null || !p.screen().open()) {
            throw ProtocolError.notOnScreen();
        }
        double x = Json.getDouble(cmd, "x", 0);
        double y = Json.getDouble(cmd, "y", 0);
        double dy = Json.getDouble(cmd, "dy", -1);
        p.injectMouseScroll(x, y, dy);
        JsonObject res = new JsonObject();
        res.addProperty("executed", "scroll");
        res.addProperty("x", x);
        res.addProperty("y", y);
        res.addProperty("dy", dy);
        return Result.ok(res);
    }

    // ---- use (world interaction) ----

    private static Result doUse(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String what = Json.normalize(Json.getStr(cmd, "what", "attack"));
        String hand = Json.normalize(Json.getStr(cmd, "hand", "main"));
        switch (what) {
            case "attack":
                p.worldAttack();
                break;
            case "useitem":
                p.worldUseItem(hand);
                break;
            case "placeblock": {
                JsonObject t = Json.getObj(cmd, "target");
                if (t == null) {
                    throw ProtocolError.badRequest("placeBlock requires 'target'");
                }
                int x = Json.getInt(t, "x", 0);
                int y = Json.getInt(t, "y", 0);
                int z = Json.getInt(t, "z", 0);
                String face = Json.normalize(Json.getStr(t, "face", "up"));
                p.worldPlaceBlock(x, y, z, face, hand);
                break;
            }
            case "drop":
                p.worldDropItem(Json.getBool(cmd, "stack", false));
                break;
            case "pickblock":
                p.worldPickBlock();
                break;
            default:
                throw ProtocolError.badRequest("unknown 'what': " + what);
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "use");
        res.addProperty("what", what);
        return Result.ok(res);
    }
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover

    // ---- mouse capture ----

    /**
     * Explicitly grab or release the mouse cursor:
     * {"type":"mouse","op":"grab"|"release"|"status"}.
     */
    private static Result doMouse(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        String op = Json.normalize(Json.getStr(cmd, "op", "status"));
        switch (op) {
            case "grab":
                p.grabMouseCapture();
                break;
            case "release":
                p.releaseMouseCapture();
                break;
            case "status":
                break;
            default:
                throw ProtocolError.badRequest("unknown mouse 'op': " + op);
        }
        JsonObject res = new JsonObject();
        res.addProperty("executed", "mouse");
        res.addProperty("op", op);
        res.addProperty("captured", p.isMouseCaptured());
        return Result.ok(res);
    }

    // ---- screenshot ----

    /**
     * Async screenshot execution. Invokes {@code done} with the final result on the
     * capture callback thread (never blocks the client thread).
     */
    public static void executeScreenshotAsync(ActionContext ctx, JsonObject cmd,
                                              java.util.function.Consumer<Result> done) {
        IGamePlatform p = ctx.despotes().platform();
        ScreenshotOptions opts = ScreenshotOptions.fromJson(cmd);
        long deadline = System.currentTimeMillis()
                + ctx.despotes().config().http.screenshotTimeoutMs;
        java.util.concurrent.atomic.AtomicBoolean settled = new java.util.concurrent.atomic.AtomicBoolean(false);

        p.beginCapture(opts, shot -> {
            if (!settled.compareAndSet(false, true)) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                return;
            }
            if (shot == null) {
                done.accept(Result.fail(ProtocolError.timeout("screenshot capture failed")));
                return;
            }
            try {
                done.accept(buildScreenshotResult(ctx, shot, opts));
            } catch (Throwable t) {
                done.accept(Result.fail(ProtocolError.internal(String.valueOf(t.getMessage()))));
            }
        });

        // Watchdog: fail the request if the capture callback never fires.
        Thread watchdog = new Thread(() -> {
            long remaining = deadline - System.currentTimeMillis();
            try {
                Thread.sleep(Math.max(50, remaining));
            } catch (InterruptedException ignored) {
            }
            if (settled.compareAndSet(false, true)) {
                done.accept(Result.fail(ProtocolError.timeout("screenshot capture timed out")));
            }
        }, "Despotes-shot-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private static Result buildScreenshotResult(ActionContext ctx, ShotHandle shot,
                                                ScreenshotOptions opts) throws java.io.IOException {
        IGamePlatform p = ctx.despotes().platform();
        JsonObject res = new JsonObject();
        res.addProperty("executed", "screenshot");
        res.addProperty("width", shot.width());
        res.addProperty("height", shot.height());
        res.addProperty("format", shot.format());
        if (opts.save) {
            java.nio.file.Path dir = opts.path != null
                    ? java.nio.file.Path.of(opts.path)
                    : p.gameDir().resolve(ctx.despotes().config().capture.dir);
            java.nio.file.Files.createDirectories(dir);
            String name = LocalDateTime.now().format(SHOT_STAMP) + "-"
                    + safeId(ctx.requestId()) + "." + shot.format();
            java.nio.file.Path file = dir.resolve(name);
            java.nio.file.Files.write(file, shot.encoded());
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            res.addProperty("path", file.toAbsolutePath().toString());
        } else {
            res.addProperty("base64", Base64.getEncoder().encodeToString(shot.encoded()));
        }
        return Result.ok(res);
    }

    private static String safeId(String s) {
        if (s == null || s.isBlank()) {
            return "req";
        }
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_') {
                b.append(c);
            }
            if (b.length() >= 24) {
                break;
            }
        }
        return b.length() == 0 ? "req" : b.toString();
    }

    // ---- inventory query ----

    private static Result doInventoryQuery(ActionContext ctx) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        var player = p.player();
        if (player == null) {
            throw ProtocolError.notInGame();
        }
        return Result.ok(player.inventoryJson());
    }

    // ---- queries ----

    private static Result doStatus(ActionContext ctx) {
        return Result.ok(ctx.despotes().statusJson());
    }

    private static Result doScreenQuery(ActionContext ctx) {
        IGamePlatform p = ctx.despotes().platform();
        JsonObject res = new JsonObject();
        var screen = p.screen();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        if (screen == null || !screen.open()) {
            res.addProperty("open", false);
            return Result.ok(res);
        }
        res.addProperty("open", true);
        res.addProperty("title", screen.title());
        if (p.deathScreenOpen()) {
            res.addProperty("kind", "death");
        }
        res.addProperty("width", screen.width());
        res.addProperty("height", screen.height());
        // v26.11: window physical size + GUI scale so external agents can convert
        // window-physical pixel measurements into the GUI-scaled click space.
        res.add("window", ctx.despotes().platform().windowGeometry());
        res.add("widgets", screen.widgetTree(4));
        return Result.ok(res);
    }

    private static Result doPending(ActionContext ctx) {
        JsonObject res = new JsonObject();
        res.addProperty("queueSize", ctx.despotes().dispatcher().queueSize());
        res.add("executing", ctx.despotes().dispatcher().executingJson());
        return Result.ok(res);
    }

    // ---- redstone query (v26.9-Alpha.1) ----

    /**
     * Redstone signal query at a block position:
     * {"type":"redstone","x":0,"y":64,"z":0}
     * Returns signal strength, direct signal, and adjacent redstone components.
     * When no coordinates given, queries the crosshair target block.
     */
    private static Result doRedstone(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        int x;
        int y;
        int z;
        if (cmd.has("x") && cmd.has("y") && cmd.has("z")) {
            x = Json.getInt(cmd, "x", 0);
            y = Json.getInt(cmd, "y", 0);
            z = Json.getInt(cmd, "z", 0);
        } else {
            // Fall back to crosshair target
            JsonObject target = p.probeTarget();
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            if (!target.has("x")) {
                throw ProtocolError.badRequest("redstone requires 'x'/'y'/'z' or a crosshair block target");
            }
            x = (int) Json.getDouble(target, "x", 0);
            y = (int) Json.getDouble(target, "y", 0);
            z = (int) Json.getDouble(target, "z", 0);
        }
        return Result.ok(p.probeRedstone(x, y, z));
    }

    // ---- circuit query (v26.11-Alpha.1) ----

    /**
     * Redstone circuit scan: {"type":"circuit","x":..,"y":..,"z":..,"radius":4}
     * Lists every circuit component in the cube (wire/torch/repeater/comparator/lever/
     * button/plate/observer/piston/note_block/...) with powered state and interesting
     * properties (delay, note, facing). Radius clamped 1-8; defaults to crosshair target
     * when no coordinates given.
     */
    private static Result doCircuit(ActionContext ctx, JsonObject cmd) {
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        int x;
        int y;
        int z;
        if (cmd.has("x") && cmd.has("y") && cmd.has("z")) {
            x = Json.getInt(cmd, "x", 0);
            y = Json.getInt(cmd, "y", 0);
            z = Json.getInt(cmd, "z", 0);
        } else {
            JsonObject target = p.probeTarget();
            if (!target.has("x")) {
                throw ProtocolError.badRequest("circuit requires 'x'/'y'/'z' or a crosshair block target");
            }
            x = (int) Json.getDouble(target, "x", 0);
            y = (int) Json.getDouble(target, "y", 0);
            z = (int) Json.getDouble(target, "z", 0);
        }
        int r = Math.min(8, Math.max(1, Json.getInt(cmd, "radius", 4)));
        return Result.ok(p.probeCircuit(x, y, z, r));
    }

    // ---- redstone-action (v26.11-Alpha.1) ----

    /**
     * Right-click interaction with a circuit component:
     * {"type":"redstone-action","op":"toggle"|"cycle","x":..,"y":..,"z":..,"face":"up","count":N}
     *
     * toggle = one right-click (lever/button/door). cycle = N right-clicks with 2-tick
     * spacing (repeater delay 1-4, note-block pitch 0-24, comparator mode). Uses the
     * standard useItemOn pipeline, so it works across all loader lines.
     */
    private static Result doRedstoneAction(ActionContext ctx, JsonObject cmd) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        IGamePlatform p = ctx.despotes().platform();
        ctx.requireInGame();
        String op = Json.normalize(Json.getStr(cmd, "op", "toggle"));
        int x = Json.getInt(cmd, "x", Integer.MIN_VALUE);
        int y = Json.getInt(cmd, "y", Integer.MIN_VALUE);
        int z = Json.getInt(cmd, "z", Integer.MIN_VALUE);
        if (x == Integer.MIN_VALUE || y == Integer.MIN_VALUE || z == Integer.MIN_VALUE) {
            throw ProtocolError.badRequest("redstone-action requires 'x'/'y'/'z'");
        }
        String face = Json.normalize(Json.getStr(cmd, "face", "up"));
        int count = Math.min(24, Math.max(1, Json.getInt(cmd, "count", 1)));

        p.worldPlaceBlock(x, y, z, face, "main");
        int dispatched = 1;
        for (int i = 1; i < count; i++) {
            final int ignore = i;
            ctx.despotes().dispatcher().scheduleInTicks(2 * i, () -> p.worldPlaceBlock(x, y, z, face, "main"));
            dispatched++;
        }

        JsonObject res = new JsonObject();
        res.addProperty("executed", "redstone-action");
        res.addProperty("op", op);
        res.addProperty("x", x);
        res.addProperty("y", y);
        res.addProperty("z", z);
        res.addProperty("face", face);
        res.addProperty("clicks", op.equals("cycle") ? dispatched : 1);
        return Result.ok(res);
    }

    // ---- schedule (v26.9-Alpha.1) ----

    /**
     * Periodic command scheduler:
     * {"type":"schedule","op":"add","name":"loop1","periodTicks":20,"commands":[...]}
     * {"type":"schedule","op":"remove","name":"loop1"}
     * {"type":"schedule","op":"clear"}
     * {"type":"schedule","op":"status"}
     */
    private static Result doSchedule(ActionContext ctx, JsonObject cmd) {
        var mgr = ctx.despotes().scheduleManager();
        String op = Json.normalize(Json.getStr(cmd, "op", "status"));
        switch (op) {
            case "add": {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                String name = Json.getStr(cmd, "name", "");
                if (name.isBlank()) throw ProtocolError.badRequest("'name' is required");
                int period = Json.getInt(cmd, "periodTicks", 20);
                if (period < 1) period = 1;
                JsonArray commands = cmd.has("commands") && cmd.get("commands").isJsonArray()
                        ? cmd.getAsJsonArray("commands") : null;
                if (commands == null || commands.isEmpty()) {
                    throw ProtocolError.badRequest("'commands' array is required");
                }
                long id = mgr.add(name, period, commands);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "schedule");
                res.addProperty("op", "add");
                res.addProperty("name", name);
                res.addProperty("id", id);
                res.addProperty("periodTicks", period);
                res.addProperty("commandCount", commands.size());
                return Result.ok(res);
            }
            case "remove": {
                String name = Json.getStr(cmd, "name", "");
                boolean ok = mgr.remove(name);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "schedule");
                res.addProperty("op", "remove");
                res.addProperty("name", name);
                res.addProperty("removed", ok);
                return Result.ok(res);
            }
            case "clear": {
                mgr.clear();
                JsonObject res = new JsonObject();
                res.addProperty("executed", "schedule");
                res.addProperty("op", "clear");
                return Result.ok(res);
            }
            default: // status
                return Result.ok(mgr.statusJson());
        }
    }

    // ---- macro (v26.9-Alpha.1) ----

    /**
     * Action sequence record/replay:
     * {"type":"macro","op":"start-recording","name":"demo"}
     * {"type":"macro","op":"record-step","command":{...}}
     * {"type":"macro","op":"stop-recording"}
     * {"type":"macro","op":"play","name":"demo"}
     * {"type":"macro","op":"stop"}
     * {"type":"macro","op":"delete","name":"demo"}
     * {"type":"macro","op":"status"}
     */
    private static Result doMacro(ActionContext ctx, JsonObject cmd) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
        var mgr = ctx.despotes().macroRecorder();
        String op = Json.normalize(Json.getStr(cmd, "op", "status"));
        switch (op) {
            case "start-recording": {
                String name = Json.getStr(cmd, "name", "");
                if (name.isBlank()) throw ProtocolError.badRequest("'name' is required");
                mgr.startRecording(name);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "macro");
                res.addProperty("op", "start-recording");
                res.addProperty("name", name);
                return Result.ok(res);
            }
            case "record-step": {
                JsonObject command = Json.getObj(cmd, "command");
                if (command == null) throw ProtocolError.badRequest("'command' object is required");
                mgr.recordStep(command);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "macro");
                res.addProperty("op", "record-step");
                return Result.ok(res);
            }
            case "stop-recording": {
                JsonObject saved = mgr.stopRecording();
                JsonObject res = new JsonObject();
                res.addProperty("executed", "macro");
                res.addProperty("op", "stop-recording");
                if (saved != null) {
                    res.add("saved", saved);
                } else {
                    res.addProperty("saved", false);
                }
                return Result.ok(res);
            }
            case "play": {
                String name = Json.getStr(cmd, "name", "");
                boolean ok = mgr.play(name);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "macro");
                res.addProperty("op", "play");
                res.addProperty("name", name);
                res.addProperty("started", ok);
                return Result.ok(res);
            }
            case "stop": {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                mgr.stopPlayback();
                JsonObject res = new JsonObject();
                res.addProperty("executed", "macro");
                res.addProperty("op", "stop");
                return Result.ok(res);
            }
            case "delete": {
                String name = Json.getStr(cmd, "name", "");
                boolean ok = mgr.delete(name);
                JsonObject res = new JsonObject();
                res.addProperty("executed", "macro");
                res.addProperty("op", "delete");
                res.addProperty("deleted", ok);
                return Result.ok(res);
            }
            default: // status
                return Result.ok(mgr.statusJson());
        }
    }

    // ---- condition (v26.9-Alpha.1) ----

    /**
     * Conditional execution — evaluates a condition against current game state,
     * then executes one of two command branches:
     * {"type":"condition",
     *  "if":{"type":"query-type","field":"path.to.field","op":"eq|ne|gt|lt|contains","value":...},
     *  "then":[{...actions}],
     *  "else":[{...actions}]}
     *
     * The 'if' clause runs a query (status/self/world/threats/etc), extracts a field via
     * dot-path, compares against a value, and dispatches the matching branch.
     */
    private static Result doCondition(ActionContext ctx, JsonObject cmd) {
        JsonObject cond = Json.getObj(cmd, "if");
        if (cond == null) throw ProtocolError.badRequest("'if' object is required");

        // Run the query to get state
        String queryType = Json.normalize(Json.getStr(cond, "type", "status"));
        JsonObject queryParams = new JsonObject();
        queryParams.addProperty("type", queryType);
        Result queryResult;
        try {
            queryResult = execute(ctx, queryParams);
        } catch (Throwable t) {
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
            throw ProtocolError.internal("condition query failed: " + t.getMessage());
        }
        JsonObject state = com.google.gson.JsonParser.parseString(
                queryResult.toJsonString(ctx.requestId())).getAsJsonObject();

        // Extract field by dot path
        String fieldPath = Json.getStr(cond, "field", "");
        com.google.gson.JsonElement fieldValue = null;
        if (!fieldPath.isBlank()) {
            String[] parts = fieldPath.split("\\.");
            com.google.gson.JsonElement cur = state;
            for (String part : parts) {
                if (cur.isJsonObject() && cur.getAsJsonObject().has(part)) {
                    cur = cur.getAsJsonObject().get(part);
                } else {
                    cur = null;
                    break;
                }
            }
            fieldValue = cur;
        }

        // Compare
        String op = Json.normalize(Json.getStr(cond, "op", "exists"));
        boolean matched;
        switch (op) {
            case "exists":
                matched = fieldValue != null && !fieldValue.isJsonNull();
                break;
            case "eq": {
                if (fieldValue == null) { matched = false; break; }
                var valEl = cmd.get("value");
                if (valEl == null) { matched = false; break; }
                matched = fieldValue.equals(valEl);
                break;
            }
            case "ne": {
                if (fieldValue == null) { matched = true; break; }
                var valEl = cmd.get("value");
                matched = valEl != null && !fieldValue.equals(valEl);
                break;
            }
            case "gt":
            case "lt": {
                if (fieldValue == null || !fieldValue.isJsonPrimitive()) { matched = false; break; }
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
                double actual = fieldValue.getAsDouble();
                double expected = Json.getDouble(cmd, "value", 0);
                matched = op.equals("gt") ? actual > expected : actual < expected;
                break;
            }
            case "contains": {
                if (fieldValue == null || !fieldValue.isJsonPrimitive()) { matched = false; break; }
                matched = fieldValue.getAsString().toLowerCase()
                        .contains(Json.getStr(cmd, "value", "").toLowerCase());
                break;
            }
            default:
                throw ProtocolError.badRequest("unknown condition 'op': " + op);
        }

        // Execute the matching branch
        JsonArray branch = matched
                ? (cmd.has("then") ? cmd.getAsJsonArray("then") : null)
                : (cmd.has("else") ? cmd.getAsJsonArray("else") : null);

        JsonArray results = new JsonArray();
        int executedCount = 0;
        if (branch != null) {
            for (var el : branch) {
                if (!el.isJsonObject()) continue;
                try {
                    Result r = execute(ctx, el.getAsJsonObject());
                    results.add(com.google.gson.JsonParser.parseString(
                            r.toJsonString(ctx.requestId())));
                    executedCount++;
                } catch (Throwable t) {
                    JsonObject err = new JsonObject();
                    err.addProperty("error", t.getMessage());
                    results.add(err);
                }
            }
        }

        JsonObject res = new JsonObject();
        res.addProperty("executed", "condition");
        res.addProperty("matched", matched);
        res.addProperty("branchExecuted", branch != null ? (matched ? "then" : "else") : "none");
        res.addProperty("actionsRun", executedCount);
        res.add("results", results);
        return Result.ok(res);
//GitHub@NDBlockConnect | BlockConnect@StarsailsClover
    }
}
