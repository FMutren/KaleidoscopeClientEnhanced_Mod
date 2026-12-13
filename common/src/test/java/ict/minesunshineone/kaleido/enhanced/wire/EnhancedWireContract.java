package ict.minesunshineone.kaleido.enhanced.wire;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Offline wire contract, config, effect catalog, layout, and math tests for :common. */
public final class EnhancedWireContract {
    private EnhancedWireContract() { }

    public static void main(String[] args) {
        testTracked();
        testBindings();
        testOilMotion();
        testEffectSync();
        testBlockHud();
        testHudOptionsAndCache();
        testShakerUse();
        testTreasureSense();
        testAmplifierAndGlassware();
        testMathAndStateMachines();
        testConfigJson();
        EnhancedConfigContract.run();
        EffectStatusContract.run();
        testEffectCatalogAndLayout();
        System.out.println("EnhancedWireContract: ALL PASSED");
    }

    private static void testOilMotion() {
        OilMotion oil = new OilMotion();
        byte[] empty = new byte[0];
        byte[] cell = java.nio.ByteBuffer.allocate(20).putInt(42).putInt(-7).putInt(-32).putInt(9).putFloat(0.75F).array();
        oil.receive(cell, 10, 0);
        check(!oil.hasContact(), "Oil state cannot negotiate prediction");
        check(!oil.offer(false, empty) && !oil.offer(true, null) && !oil.offer(true, new byte[1]), "Oil offer gate");
        check(oil.offer(true, empty) && !oil.offer(true, empty), "One oil ACK per connection");
        oil.receive(cell, 10, 0);
        check(oil.depth(42, -7, -32, 9, -31.75, 13, 150_000_000L) == 0.5, "Oil depth at negative coordinates");
        check(oil.depth(42, -7, -32, 9, -31.75, 14, 200_000_000L) == 0, "Oil tick expiry");
        oil.receive(cell, 10, 0);
        check(oil.depth(42, -7, -32, 9, -31.75, 11, 400_000_000L) == 0, "Oil stall expiry");
        oil.receive(cell, 10, 0);
        check(oil.depth(43, -7, -32, 9, -31.75, 11, 1) == 0, "Wrong oil owner");
        oil.receive(cell, 10, 0);
        check(oil.depth(42, -8, -32, 9, -31.75, 11, 1) == 0 && !oil.hasContact(), "Leaving oil cell clears lease");
        oil.receive(cell, 10, 0);
        check(oil.depth(42, -7, -32, 9, -31.25, 11, 1) == 0, "Above actual oil surface");
        for (float height : new float[] {0, -1, 1.01F, Float.NaN, Float.POSITIVE_INFINITY}) {
            oil.receive(java.nio.ByteBuffer.wrap(cell.clone()).putFloat(16, height).array(), 10, 0);
            check(!oil.hasContact(), "Invalid oil height");
        }
        for (byte[] bad : new byte[][] {null, empty, new byte[19], new byte[21]}) {
            oil.receive(cell, 10, 0);
            oil.receive(bad, 11, 1);
            check(!oil.hasContact(), "Oil reset or malformed update revokes contact");
        }
        oil.receive(cell, 10, 0);
        oil.reset(false);
        check(!oil.hasContact(), "No oil prediction across respawn");
        oil.receive(cell, 12, 0);
        check(oil.hasContact(), "Respawn retains negotiation");
        oil.reset(true);
        oil.receive(cell, 12, 0);
        check(!oil.hasContact(), "Disconnect forgets negotiation");
        check(!OilMotion.fluidJump(0, false, 0.4) && !OilMotion.fluidJump(0.4, true, 0.4)
                && OilMotion.fluidJump(0.41, true, 0.4) && OilMotion.fluidJump(0.01, false, 0.4), "Oil jump threshold");
        check(OilMotion.IMPULSE == (double) 0.04F, "Default non-water vertical impulse");
    }

    private static void testBindings() {
        var aliases = new CapabilityBindings(Set.of("motion/jumps", "fluid/walk"));
        var ascii = java.nio.charset.StandardCharsets.US_ASCII;
        byte[] source = "motion/jumps=example/self_v1\n".getBytes(ascii);
        check(aliases.accept(source) && aliases.accept(source), "Idempotent capability offer");
        check(!aliases.accept("fluid/walk=test/tracked\nmotion/jumps=collision".getBytes(ascii))
                && aliases.lookup("test/tracked") == null, "Conflicting binding rejects entire batch");
        check(!aliases.accept("fluid/walk=other:channel".getBytes(ascii)), "Namespace escape");
        check(!aliases.accept("unknown/path=foo".getBytes(ascii)), "Unknown capability");
        check(!aliases.accept(new byte[4097]), "Oversized capability table");
        check(aliases.accept("fluid/walk=example/walk\r\n".getBytes(ascii))
                && "motion/jumps".equals(aliases.lookup("example/self_v1")), "Independent providers");
        check(new CapabilityBindings(Set.of("motion/jumps")).lookup("example/self_v1") == null, "Session isolation");
    }

    private static void testTracked() {
        UUID uuid = UUID.fromString("12345678-9abc-def0-1234-56789abcdef0");
        EnhancedWire.Tracked src = new EnhancedWire.Tracked(42, uuid, true);
        byte[] encoded = src.encode();
        check(encoded.length == 21, "Tracked must be 21 bytes");
        EnhancedWire.Tracked decoded = EnhancedWire.Tracked.read(encoded);
        check(src.equals(decoded), "Tracked round-trip mismatch");
        byte[] invalid = encoded.clone();
        invalid[20] = 2;
        check(EnhancedWire.Tracked.read(invalid) == null, "Invalid enabled byte must reject");
        check(EnhancedWire.Tracked.read(new byte[20]) == null, "Truncated tracked must reject");
    }

    private static void testEffectSync() {
        EnhancedWire.EffectSyncPacket pkt = new EnhancedWire.EffectSyncPacket(
                "kaleidoscope_tavern",
                List.of(
                        new EnhancedWire.EffectEntry("kaleidoscope_tavern:slightly_tipsy", 0, 900, EnhancedWire.CAT_NEUTRAL, 0xFFD94A, "effect.kaleidoscope_tavern.slightly_tipsy"),
                        new EnhancedWire.EffectEntry("example:custom", 1, 180, EnhancedWire.CAT_BENEFICIAL, 0x65534F, "示例"),
                        new EnhancedWire.EffectEntry("kaleidoscope_grilling:heavy_metal_poisoning", 0, 12000, EnhancedWire.CAT_HARMFUL, 0x4F555D, "")
                )
        );
        byte[] encoded = pkt.encode();
        EnhancedWire.EffectSyncPacket decoded = EnhancedWire.EffectSyncPacket.decode(encoded);
        check(pkt.equals(decoded), "EffectSync round-trip mismatch");

        EnhancedWire.EffectSyncPacket empty = new EnhancedWire.EffectSyncPacket("kaleidoscopecookery", List.of());
        check(empty.equals(EnhancedWire.EffectSyncPacket.decode(empty.encode())), "Empty EffectSync source clear must round-trip");

        byte[] badVer = encoded.clone();
        badVer[0] = 2;
        check(EnhancedWire.EffectSyncPacket.decode(badVer) == null, "Wrong version must reject");
        check(EnhancedWire.EffectSyncPacket.decode(Arrays.copyOf(encoded, encoded.length - 1)) == null, "Truncated EffectSync must reject");
    }

    private static void testBlockHud() {
        EnhancedWire.BlockHudPacket pkt = new EnhancedWire.BlockHudPacket(
                "@tr:block.kaleidoscope_cookery.kitchen_shelf|厨架",
                0xFFD4A75A,
                "",
                "129 / 256",
                List.of(
                        new EnhancedWire.BlockHudItem("minecraft:grass_block", "", 0, -1, 0, 129, "@tr:block.minecraft.grass_block|草方块"),
                        new EnhancedWire.BlockHudItem("", "kaleidoscope_tavern:gui/rhombus", 0, 0xFFFF6B35, EnhancedWire.ITEM_FLAG_COMPACT_GRID, 1, "")
                ),
                List.of(new EnhancedWire.BlockHudBar("进度", 0.5f, 0xFF4CAF50, "50%")),
                List.of(new EnhancedWire.BlockHudLine("已调味", 0xFFE0E0E0))
        );
        byte[] encoded = pkt.encode();
        EnhancedWire.BlockHudPacket decoded = EnhancedWire.BlockHudPacket.decode(encoded);
        check(pkt.equals(decoded), "BlockHud round-trip mismatch");
        check(EnhancedWire.BlockHudPacket.decode(new byte[0]) == null, "Clear has no card");
        check(EnhancedWire.BlockHudPacket.decode(Arrays.copyOf(encoded, encoded.length + 1)) == null, "Reject trailing bytes");
        check(EnhancedWire.BlockHudPacket.decode(new byte[EnhancedWire.MAX_VARIABLE_PAYLOAD_BYTES + 1]) == null, "Reject oversized card");
        check(decoded.items().get(1).isSpriteMode(), "Sprite mode check failed");
        check(decoded.items().get(1).compactGrid(), "Compact grid flag failed");
        check(EnhancedWire.BlockHudPacket.decode(Arrays.copyOf(encoded, encoded.length - 1)) == null, "Truncated BlockHud must reject");
    }

    private static void testHudOptionsAndCache() {
        check(EnhancedWire.ackChannel(false, false).equals("client_enhanced/v1"), "Legacy server keeps enhanced ACK");
        check(EnhancedWire.ackChannel(true, true).equals("client_enhanced/v1"), "Re-enable uses original ACK");
        check(EnhancedWire.ackChannel(true, false).equals("client_enhanced_no_hud/v1"), "Disable only the block HUD");
        HudLookupCache<String, String> cache = new HudLookupCache<>(2);
        check(cache.get("primary", key -> "alias").equals("alias"), "Alias resolved");
        check(cache.get("missing", key -> null) == null, "Missing texture");
        check(cache.get("missing", key -> { throw new AssertionError("miss probed twice"); }) == null, "Cached miss");
        check(cache.get("primary", key -> { throw new AssertionError("hit probed twice"); }).equals("alias"), "Cached hit");
        cache.get("third", key -> key);
        check(cache.get("missing", key -> key).equals("missing"), "Least recently used entry evicted");
        cache.get("removed", key -> null);
        cache.clear();
        check(cache.get("removed", key -> key).equals("removed"), "Reload invalidates misses");
        check(cache.get("missing", key -> null) == null, "Reload invalidates hits");
    }

    private static void testShakerUse() {
        EnhancedWire.ShakerUsePacket pkt = new EnhancedWire.ShakerUsePacket(true, 45, 120);
        byte[] encoded = pkt.encode();
        check(encoded.length == 9, "ShakerUse must be 9 bytes");
        check(pkt.equals(EnhancedWire.ShakerUsePacket.decode(encoded)), "ShakerUse round-trip mismatch");
        check(EnhancedWire.ShakerUsePacket.decode(new byte[]{2, 0, 0, 0, 1, 0, 0, 0, 1}) == null, "Invalid active byte must reject");
    }

    private static void testTreasureSense() {
        EnhancedWire.TreasureSensePacket pkt = new EnhancedWire.TreasureSensePacket(
                List.of(new EnhancedWire.BlockCoord(10, 64, -20), new EnhancedWire.BlockCoord(-5, 32, 100)),
                new int[]{101, 202}
        );
        byte[] encoded = pkt.encode();
        EnhancedWire.TreasureSensePacket decoded = EnhancedWire.TreasureSensePacket.decode(encoded);
        check(decoded != null && decoded.blocks().equals(pkt.blocks()) && Arrays.equals(decoded.entityIds(), pkt.entityIds()),
                "TreasureSense round-trip mismatch");
        check(EnhancedWire.TreasureSensePacket.decode(Arrays.copyOf(encoded, encoded.length - 2)) == null, "Truncated TreasureSense must reject");
    }

    private static void testAmplifierAndGlassware() {
        check(Integer.valueOf(-1).equals(EnhancedWire.readAmplifier(EnhancedWire.encodeAmplifier(-1))), "Amp -1");
        check(Integer.valueOf(3).equals(EnhancedWire.readAmplifier(EnhancedWire.encodeAmplifier(3))), "Amp 3");
        check(EnhancedWire.readAmplifier(EnhancedWire.encodeAmplifier(-2)) == null, "Amp -2 reject");
        check(EnhancedWire.readAmplifier(EnhancedWire.encodeAmplifier(256)) == null, "Amp 256 reject");
        check(EnhancedWire.glasswareCarrier(new byte[]{2}) == 2, "Glassware 2");
        check(EnhancedWire.glasswareCarrier(new byte[]{9}) == 0, "Glassware invalid -> 0");
    }

    private static void testMathAndStateMachines() {
        check(Math.abs(EnhancedWire.tundraSpeed(0.6f) - 1.3f) < 1e-6f, "Tundra speed");
        check(Math.abs(EnhancedWire.tipsyRoll(0.0) - 0.3f) < 1e-5f, "Tipsy roll at t=0");
        check(Math.abs(EnhancedMath.tipsyRoll(0.0, 2.0f) - 0.6f) < 1e-5f, "Scaled tipsy roll");
        check(EnhancedMath.tipsyVignetteAlpha(1.0f, 1.0f, 0.0) > 0.1f, "Tipsy vignette alpha");

        EnhancedMath.OhhYeYePose oyy = EnhancedMath.ohhYeYeTransform(5.0, 1.8f);
        check(oyy.scaleY() >= 0.75f && oyy.scaleY() <= 1.25f, "OhhYeYe squash bounds");
        check(oyy.halfHeight() > 0.0f, "OhhYeYe halfHeight");

        EnhancedMath.NumbGaitPose flail = EnhancedMath.numbFlailPose(0.5f, 10.0f);
        check(flail.active() && flail.rightArmX() == -flail.leftArmX(), "Numb flail symmetry");
        check(!EnhancedMath.numbFlailPose(0.01f, 10.0f).active(), "Numb idle threshold");

        EnhancedMath.VelocityXZ boatFast = EnhancedMath.boatingMasterVelocity(1.0, 0.0, true, 2);
        check(boatFast.changed() && Math.abs(boatFast.x() - 1.2) < 1e-6, "Boating speed cap");
        EnhancedMath.VelocityXZ boatBrake = EnhancedMath.boatingMasterVelocity(0.4, 0.0, false, 0);
        check(boatBrake.changed() && Math.abs(boatBrake.x() - 0.34) < 1e-5, "Boating brake");

        check(EnhancedMath.argb(0x80, 0xFF, 0xB8, 0x5C) == 0x80FFB85C, "ARGB pack");
        check(EnhancedMath.argbWhite(1.0f) == 0xFFFFFFFF && EnhancedMath.argbWhite(0.0f) == 0x00FFFFFF, "ARGB white");

        EnhancedWire.SelfEffect self = new EnhancedWire.SelfEffect();
        Object conn = new Object();
        Object actor = new Object();
        UUID uid = UUID.fromString("12345678-9abc-def0-1234-56789abcdef0");
        self.accept(conn, conn, actor, 7, uid, new EnhancedWire.Tracked(7, uid, true).encode());
        check(self.enabled(conn, actor), "SelfEffect enabled");
        self.clear();
        check(!self.enabled(conn, actor), "SelfEffect cleared");

        EnhancedWire.Session session = new EnhancedWire.Session();
        session.accept(conn, conn, true, List.of(1), List.of(1), 1);
        check(session.enabled(conn) && session.syntheticSnow(conn), "Session enabled");
        session.clear();
        check(!session.enabled(conn) && !session.syntheticSnow(conn), "Session cleared");

        EnhancedWire.MultiJump mj = new EnhancedWire.MultiJump();
        check(!mj.step(0, true, false, false, false, false), "Ground refill");
        check(mj.step(0, false, false, true, true, true), "First air jump");
        check(!mj.step(0, false, false, true, true, false), "Release jump");
        check(!mj.step(0, false, false, true, true, true), "Exhausted jump");
    }

    private static void testConfigJson() {
        EnhancedConfigData src = new EnhancedConfigData();
        src.inventoryEffectPanelEnabled = false;
        src.blockHudEnabled = false;
        src.blockHudOffsetX = -48;
        src.blockHudOffsetY = 24;
        src.tipsyRollMultiplier = 2.5f;
        src.tipsyVignetteStrength = 1.5f;
        src.ohhYeYeMusicEnabled = false;
        EnhancedConfigData parsed = EnhancedConfigData.fromJson(src.toJson());
        check(!parsed.blockHudEnabled && !parsed.inventoryEffectPanelEnabled && parsed.vanillaTopRightEffectHud, "Config bool round-trip");
        check(parsed.blockHudOffsetX == -48 && parsed.blockHudOffsetY == 24, "Config blockHud offsets round-trip");
        check(Math.abs(parsed.tipsyRollMultiplier - 2.5f) < 1e-6f, "Config roll round-trip");
        check(Math.abs(parsed.tipsyVignetteStrength - 1.5f) < 1e-6f, "Config vignette round-trip");
        check(!parsed.ohhYeYeMusicEnabled && parsed.treasureSenseXrayEnabled, "Config feature flags");

        EnhancedConfigData clamped = EnhancedConfigData.fromJson(
                "{\"tipsyRollMultiplier\": 99.0, \"tipsyVignetteStrength\": -5.0, \"blockHudOffsetX\": 9999, \"blockHudOffsetY\": -9999}");
        check(Math.abs(clamped.tipsyRollMultiplier - 3.0f) < 1e-6f, "Roll clamp upper");
        check(Math.abs(clamped.tipsyVignetteStrength - 1.0f) < 1e-6f, "Vignette clamp negative->default");
        check(clamped.blockHudOffsetX == 400 && clamped.blockHudOffsetY == -300, "BlockHud offset clamps");
    }

    private static void testEffectCatalogAndLayout() {
        Set<String> keys = Set.of("effect.kaleidoscope_nether.ghost_buff");
        var ghost = EnhancedEffectNames.resolve("kaleidoscope_nether", "ghost", "", "zh_cn", keys::contains);
        check(ghost.kind() == EnhancedEffectNames.ResolutionKind.TRANSLATABLE
                && "effect.kaleidoscope_nether.ghost_buff".equals(ghost.value()), "Legacy Nether _buff fallback");

        var legacy = EnhancedEffectNames.resolve("example", "custom", "", "zh_cn",
                "effect.example.custom.zh_cn_legacy"::equals);
        check(legacy.kind() == EnhancedEffectNames.ResolutionKind.TRANSLATABLE
                && legacy.value().equals("effect.example.custom.zh_cn_legacy"), "Pack-provided localized alias");
        var fallback = EnhancedEffectNames.resolve("example", "custom", "Server name", "zh_cn", k -> false);
        check(fallback.value().equals("Server name"), "Missing translation uses server name");

        check("1:30".equals(EffectStatusLayout.formatDuration(1800, 20.0f)), "Duration mm:ss");
        check("1:00:05".equals(EffectStatusLayout.formatDuration(72100, 20.0f)), "Duration h:mm:ss");
        check(EffectStatusLayout.parseDurationTicks("1:30") == 1800, "Parse duration");
        check(EffectStatusLayout.computeBlinkAlpha(300) == 1.0f, "No blink above 10s");
        check(EffectStatusLayout.computeBlinkAlpha(60) <= 1.0f && EffectStatusLayout.computeBlinkAlpha(60) >= 0.0f, "Blink alpha clamped");

        var fb = EffectStatusLayout.parseFallbackMarker("ict_kaleidoscope:status_effect/v1/example:custom/1", " 2 0:09");
        check(fb != null && "example".equals(fb.namespace()) && "custom".equals(fb.path())
                && fb.amplifier() == 1 && fb.remainingTicks() == 180, "Fallback bossbar marker parse");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Contract failed: " + message);
        }
    }
}
