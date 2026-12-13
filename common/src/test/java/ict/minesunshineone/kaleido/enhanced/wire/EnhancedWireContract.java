package ict.minesunshineone.kaleido.enhanced.wire;

import java.nio.ByteBuffer;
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
        testSessionAndSelfEffect();
        testMultiJump();
        testAlternateSkewerClock();
        testOilPressMotion();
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
        EnhancedWire.Tracked off = new EnhancedWire.Tracked(42, uuid, false);
        byte[] encoded = src.encode();
        check(encoded.length == 21, "Tracked must be 21 bytes");
        EnhancedWire.Tracked decoded = EnhancedWire.Tracked.read(encoded);
        check(src.equals(decoded) && off.equals(EnhancedWire.Tracked.read(off.encode())),
                "Tracked round-trip mismatch for enabled and disabled transitions");
        byte[] invalid = encoded.clone();
        invalid[20] = 2;
        check(EnhancedWire.Tracked.read(invalid) == null, "Invalid enabled byte must reject");
        check(EnhancedWire.Tracked.read(null) == null, "Null tracked must reject");
        check(EnhancedWire.Tracked.read(new byte[0]) == null, "Empty tracked must reject");
        check(EnhancedWire.Tracked.read(new byte[20]) == null, "Truncated tracked must reject");
        check(EnhancedWire.Tracked.read(new byte[22]) == null, "Oversized tracked must reject");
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
        check(Integer.valueOf(2).equals(EnhancedWire.readAmplifier(new byte[]{0, 0, 0, 2})), "Amp 2 big-endian");
        check(Integer.valueOf(255).equals(EnhancedWire.readAmplifier(new byte[]{0, 0, 0, -1})), "Amp 255 upper bound");
        check(Integer.valueOf(-1).equals(EnhancedWire.readAmplifier(new byte[]{-1, -1, -1, -1})), "Amp -1 raw bytes");
        check(EnhancedWire.readAmplifier(EnhancedWire.encodeAmplifier(-2)) == null, "Amp -2 reject");
        check(EnhancedWire.readAmplifier(new byte[]{-1, -1, -1, -2}) == null, "Amp -2 raw reject");
        check(EnhancedWire.readAmplifier(EnhancedWire.encodeAmplifier(256)) == null, "Amp 256 reject");
        check(EnhancedWire.readAmplifier(new byte[]{0, 0, 1, 0}) == null, "Amp 256 raw reject");
        check(EnhancedWire.readAmplifier(null) == null, "Amp null reject");
        check(EnhancedWire.readAmplifier(new byte[3]) == null, "Amp truncated reject");
        check(EnhancedWire.glasswareCarrier(new byte[]{1}) == 1, "Glassware 1");
        check(EnhancedWire.glasswareCarrier(new byte[]{2}) == 2, "Glassware 2");
        check(EnhancedWire.glasswareCarrier(new byte[]{0}) == 0, "Glassware 0 -> disabled");
        check(EnhancedWire.glasswareCarrier(new byte[]{3}) == 0, "Glassware 3 -> fail-closed 0");
        check(EnhancedWire.glasswareCarrier(new byte[]{9}) == 0, "Glassware invalid -> 0");
        check(EnhancedWire.glasswareCarrier(new byte[]{2, 1}) == 0, "Glassware oversized -> 0");
        check(EnhancedWire.glasswareCarrier(null) == 0, "Glassware null -> 0");
    }

    private static void testMathAndStateMachines() {
        check(EnhancedWire.tundraSpeed(0.60f) == 1.3f
                && EnhancedWire.tundraSpeed(0.98f) == 1.11f
                && EnhancedWire.tundraSpeed(0.989f) == 1.1055f, "Tundra speed exact Java-float source coefficients");
        check(Math.abs(EnhancedWire.tropicalSpeed(0.60f, 0.5f) - 1.04f) < 1e-6
                && Math.abs(EnhancedWire.tropicalSpeed(0.989f, 0.5f) - 1.0011f) < 1e-6
                && EnhancedWire.tropicalSpeed(0.60f, 1.0f) == 1.0f,
                "Tropical speed single interpolation at living layer");
        check(EnhancedWire.tipsyRoll(0.0) == 0.3f
                && EnhancedWire.tipsyRoll(30.5) > 0
                && EnhancedWire.tipsyRoll(95.5) < 0
                && Math.abs(EnhancedWire.tipsyRoll(100.25)) <= 1.0f,
                "Tipsy camera roll retains source waves and fractional tick");
        check(Math.abs(EnhancedMath.tipsyRoll(0.0, 2.0f) - 0.6f) < 1e-5f, "Scaled tipsy roll");
        check(EnhancedMath.tipsyVignetteAlpha(1.0f, 1.0f, 0.0) > 0.1f, "Tipsy vignette alpha");

        double theta = EnhancedWire.numbAngle(1234567890L);
        check(theta == 1234567890L * 0.0000000022D
                && EnhancedWire.numbX(0) == 24f
                && EnhancedWire.numbY(0) == 0f
                && EnhancedWire.numbY(Math.PI / 2) == 24f
                && Math.abs(Math.hypot(EnhancedWire.numbX(theta), EnhancedWire.numbY(theta)) - 24.0) < 2e-6,
                "Numb crosshair moves in original GUI-pixel circle and phase");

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
    }

    private static void testSessionAndSelfEffect() {
        Object first = new Object();
        Object other = new Object();
        EnhancedWire.Session gate = new EnhancedWire.Session();
        check(!gate.enabled(first), "No handshake by default");
        gate.accept(first, first, true, List.of(159), null, 159);
        check(gate.enabled(first) && !gate.enabled(other), "Only signalling listener may project");
        gate.accept(first, first, false, null, null, 159);
        check(gate.enabled(first), "Unrelated registries do not invalidate prediction");
        gate.accept(other, first, true, List.of(), null, 159);
        check(gate.enabled(first), "Retired gameplay listener does not disable current listener");
        gate.accept(first, other, true, List.of(159), null, 159);
        check(!gate.enabled(other), "Queued foreign snapshot cannot enable new connection");
        gate.accept(other, other, true, List.of(159), null, 159);
        check(gate.enabled(other) && !gate.enabled(first), "Second connection needs its own authoritative state");
        gate.accept(other, other, true, List.of(), null, 159);
        check(!gate.enabled(other), "Explicit restore clears");
        gate.accept(other, other, true, List.of(159, 159), List.of(159), 159);
        check(!gate.enabled(other), "Reject malformed marker");
        gate.accept(other, other, true, List.of(159), null, 159);
        gate.accept(other, other, true, null, null, 159);
        check(!gate.enabled(other) && !gate.enabled(null), "Missing marker in authoritative entity snapshot clears");
        gate.accept(first, first, true, List.of(159), List.of(159), 159);
        check(gate.syntheticSnow(first) && !gate.syntheticSnow(other), "Synthetic tag suppression only on active listener");
        gate.accept(first, first, true, List.of(159), List.of(), 159);
        check(gate.enabled(first) && !gate.syntheticSnow(first), "Active state without synthetic membership preserves datapack tags");
        gate.accept(first, first, true, List.of(159), List.of(159, 159), 159);
        check(gate.enabled(first) && !gate.syntheticSnow(first), "Reject malformed synthetic tag without disabling active prediction");
        gate.accept(first, first, true, List.of(), List.of(159), 159);
        check(!gate.syntheticSnow(first), "No masking from synthetic marker alone");
        gate.accept(first, first, true, List.of(1), List.of(1), 1);
        check(gate.enabled(first) && gate.syntheticSnow(first), "Session enabled");
        gate.clear();
        check(!gate.enabled(first) && !gate.syntheticSnow(first), "Session cleared");

        UUID uuid = UUID.fromString("12345678-abcd-ef00-1234-000000000abc");
        EnhancedWire.Tracked on = new EnhancedWire.Tracked(644, uuid, true);
        EnhancedWire.Tracked off = new EnhancedWire.Tracked(644, uuid, false);
        byte[] bad = on.encode();
        bad[bad.length - 1] = 2;
        EnhancedWire.SelfEffect self = new EnhancedWire.SelfEffect();
        Object local = new Object();
        Object replacement = new Object();
        self.accept(other, first, local, 644, uuid, on.encode());
        self.accept(first, first, local, 645, uuid, on.encode());
        self.accept(first, first, local, 644, UUID.randomUUID(), on.encode());
        self.accept(first, first, local, 644, uuid, bad);
        check(!self.enabled(first, local), "SelfEffect ignores old connection, foreign entity and malformed payloads");
        self.accept(first, first, local, 644, uuid, on.encode());
        check(self.enabled(first, local) && !self.enabled(first, replacement) && !self.enabled(other, local),
                "SelfEffect bound to both current connection and local entity instance");
        self.accept(other, first, local, 644, uuid, new byte[0]);
        check(self.enabled(first, local), "Stale reset cannot turn off current view");
        self.accept(first, first, local, 644, uuid, off.encode());
        check(!self.enabled(first, local), "Off transition clears SelfEffect");
        self.accept(first, first, replacement, 644, uuid, on.encode());
        check(self.enabled(first, replacement), "Same connection can rebind after player replacement");
        self.accept(first, first, replacement, 644, uuid, new byte[0]);
        check(!self.enabled(first, replacement), "Server shutdown empty payload clears SelfEffect");
        self.accept(first, first, local, 644, uuid, on.encode());
        self.clear();
        check(!self.enabled(first, local), "SelfEffect cleared");
    }

    private static void testMultiJump() {
        EnhancedWire.MultiJump jump = new EnhancedWire.MultiJump();
        check(!jump.step(0, true, false, true, true, true), "Ground jumps refill but do not consume an air hop");
        check(!jump.step(0, false, false, true, true, true), "Held ground jump does not trigger another hop");
        check(!jump.step(0, false, false, true, true, false), "Release jump");
        check(jump.step(0, false, false, true, true, true), "One source air jump at amplifier zero");
        jump.step(0, false, false, true, true, false);
        check(!jump.step(0, false, false, true, true, true), "Exhaustion until contact");
        jump.step(1, false, true, true, false, false);
        check(!jump.step(1, false, false, false, true, true), "Exclusions do not spend a hop");
        jump.step(1, false, false, true, true, false);
        check(jump.step(1, false, false, true, true, true), "Climbing refills the air-jump budget");
        jump.step(-1, false, false, true, true, false);
        check(!jump.step(1, false, false, true, true, true), "Effect removal clears stale budget");

        EnhancedWire.MultiJump gate = new EnhancedWire.MultiJump();
        check(!gate.candidate(false, false, true) && gate.candidate(false, true, true),
                "Climbable can refill and allow a press on the same tick");
        check(gate.step(1, false, true, true, true, true), "First jump from climbable support");
        check(!gate.candidate(false, false, true), "Holding a press needs no movement or equipment queries");
        gate.step(1, false, false, false, false, false);
        check(!gate.step(1, false, false, true, false, true) && !gate.candidate(false, false, true),
                "Ascending press cannot fire later simply by holding into descent");
        gate.step(1, false, false, false, false, false);
        check(gate.candidate(false, false, true) && gate.step(1, false, false, true, true, true),
                "Rejected edge preserves the last jump for a new press");
        gate.step(1, false, false, false, false, false);
        check(!gate.candidate(false, false, true), "Exhausted budget skips all expensive checks");

        gate.step(1, true, false, false, false, true);
        gate.reset();
        check(!gate.candidate(false, false, true) && gate.candidate(false, true, true),
                "Reset discards both old budget and held edge without changing effect level");
    }

    private static void testAlternateSkewerClock() {
        AlternateSkewerClock skewer = new AlternateSkewerClock();
        check(skewer.reconcile(null, 100, 100) == 100 && !skewer.adjusted(), "No speculative branch");
        check(skewer.reconcile("alt-first", 100, 96) == 86 && skewer.adjusted(), "Same elapsed offset");
        check(skewer.reconcile("alt-first", 100, 81) == 81, "No double correction");
        check(skewer.reconcile(null, 100, 70) == 80 && !skewer.adjusted(), "Stack refresh removing marker restores baseline");
        check(skewer.reconcile("alt-first", 100, 97) == 97, "Retired marker cannot restart correction");
        check(skewer.reconcile("alt-second", 100, 8) == 8 && !skewer.adjusted(), "Too late cannot skip native end");
        check(skewer.reconcile("alt-third", 90, 89) == 89 && !skewer.adjusted(), "Do not override an already correct component");
        check(skewer.reconcile("alt-fourth", 100, 95) == 85 && skewer.adjusted(), "Fresh token can correct a new use");
        skewer.stopped();
        check(skewer.reconcile("alt-fourth", 100, 100) == 100 && !skewer.adjusted(), "Stop cannot reuse a stale marker");
    }

    private static void testOilPressMotion() {
        UUID uuid = UUID.fromString("12345678-abcd-ef00-1234-000000000abc");
        byte[] cue = ByteBuffer.allocate(OilPressMotion.WIRE_BYTES)
                .putInt(210)
                .putLong(uuid.getMostSignificantBits())
                .putLong(uuid.getLeastSignificantBits())
                .putInt(140)
                .putInt(402)
                .array();
        check(new OilPressMotion.Strike(210, uuid, 140, 402).equals(OilPressMotion.Strike.read(cue)),
                "Strike handshake and actor identity");
        ByteBuffer.wrap(cue).putInt(cue.length - Integer.BYTES, -2);
        check(OilPressMotion.Strike.read(cue) == null
                && OilPressMotion.Strike.read(new byte[29]) == null
                && OilPressMotion.Strike.read(null) == null,
                "Invalid strike body ignored");

        OilPressMotion.Clock clock = new OilPressMotion.Clock();
        check(clock.fraction(50, 0) < 0 && clock.accept(140, 50), "New actor has no speculative strike");
        check(!clock.accept(140, 51) && !clock.accept(139, 52) && clock.fraction(50, 0) == 0,
                "Stale or duplicate cue cannot restart animation");
        check(clock.fraction(55, 0.5F) == 5.5F / 9F
                && clock.fraction(56, 0) == 6F / 9F
                && clock.fraction(59, 0) < 0,
                "Six-tick impact, fractional recovery and tick-nine expiry");

        OilPressMotion.ToolPose strike = OilPressMotion.firstPerson(clock.fraction(56, 0));
        check(close(strike.x(), 0) && close(strike.y(), -0.26F) && close(strike.z(), -0.96F)
                && close(strike.xRot(), 36F) && close(strike.scale(), 1.35F),
                "First-person original impact pose");
        OilPressMotion.ToolPose third = OilPressMotion.thirdPerson(clock.fraction(56, 0), true);
        check(close(third.y(), 0.46F) && close(third.z(), -0.54F) && close(third.xRot(), 90F)
                && close(OilPressMotion.arm(6F / 9F, 0.5F), -0.72F),
                "Original third-person strike pose");
        check(close(OilPressMotion.thirdPerson(1, true).x(), -0.34F)
                && close(OilPressMotion.thirdPerson(1, false).x(), 0.34F)
                && close(OilPressMotion.firstPerson(1).xRot(), 0)
                && close(OilPressMotion.arm(1, 0.5F), 0.5F),
                "Handed recovery and return to unmodified pose");
    }

    private static boolean close(float a, float b) {
        return Math.abs(a - b) < 1E-5F;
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
