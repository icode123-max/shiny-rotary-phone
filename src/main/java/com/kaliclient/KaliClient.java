package com.kaliclient;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.*;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

public class KaliClient implements ClientModInitializer {
    public enum Mod { ESP, FULLBRIGHT, STORAGE_FINDER, ORE_FINDER, TRIGGERBOT, KILLAURA, FIGHT_BOT, REACH, AUTO_TOTEM, XRAY, FREECAM, FREELOOK;
        public boolean on; }

    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("kaliclient.properties");
    private static final List<String> found = new ArrayList<>();
    private static int ticks;
    private static boolean botMoving, gaveVision;

    /** Everything is locked to your own singleplayer world (not opened to LAN). */
    public static boolean allowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.isIntegratedServerRunning() && mc.getServer() != null && !mc.getServer().isRemote();
    }

    public static boolean active(Mod m) { return m.on && allowed(); }

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kaliclient.menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new KaliScreen());
            tick(mc);
        });
        HudElementRegistry.addLast(Identifier.of("kaliclient", "hud"), (ctx, counter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            int y = 6;
            ctx.drawTextWithShadow(mc.textRenderer, allowed() ? "KALI" : "KALI (singleplayer only)", 6, y, 0xFFFF2400);
            if (!allowed()) return;
            for (Mod m : Mod.values()) if (m.on) ctx.drawTextWithShadow(mc.textRenderer, m.name(), 6, y += 10, 0xFFFFFFFF);
            for (String s : found) ctx.drawTextWithShadow(mc.textRenderer, s, 6, y += 10, 0xFFFFD36B);
        });
    }

    private static void tick(MinecraftClient mc) {
        var p = mc.player;
        CameraState.tick(mc);
        if (p == null || mc.world == null || mc.interactionManager == null) return;
        ticks++;

        // Reach: always reset to vanilla (3.0) when off
        if (allowed()) {
            double range = Mod.REACH.on ? 6.0 : 3.0;
            var server = mc.getServer();
            var id = p.getUuid();
            server.execute(() -> {
                var sp = server.getPlayerManager().getPlayer(id);
                if (sp == null) return;
                var attr = sp.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
                if (attr != null && attr.getBaseValue() != range) attr.setBaseValue(range);
            });
        }

        if (active(Mod.FULLBRIGHT)) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
            gaveVision = true;
        } else if (gaveVision) {
            p.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveVision = false;
        }

        if (active(Mod.AUTO_TOTEM) && mc.currentScreen == null && !p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            for (int i = 0; i < 36; i++) {
                if (!p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
                int slot = i < 9 ? i + 36 : i;
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                break;
            }
        }

        boolean ready = p.getAttackCooldownProgress(0.5f) >= 1f && mc.currentScreen == null;
        if (active(Mod.TRIGGERBOT) && ready && mc.targetedEntity instanceof LivingEntity t && t.isAlive()) attack(mc, t);

        LivingEntity near = null;
        if (active(Mod.KILLAURA) || active(Mod.FIGHT_BOT)) {
            double best = 32 * 32;
            for (var e : mc.world.getEntities()) {
                if (e == p || !(e instanceof LivingEntity l) || !l.isAlive()) continue;
                double d = p.squaredDistanceTo(e);
                if (d < best) { best = d; near = l; }
            }
        }
        boolean fight = active(Mod.FIGHT_BOT) && near != null && mc.currentScreen == null;
        if (fight) {
            p.lookAt(EntityAnchor.EYES, near.getEyePos());
            mc.options.forwardKey.setPressed(p.squaredDistanceTo(near) > 6);
            p.setSprinting(true);
            if (p.horizontalCollision && p.isOnGround()) p.jump();
            botMoving = true;
        } else if (botMoving) {
            mc.options.forwardKey.setPressed(false);
            botMoving = false;
        }
        double reach = p.getEntityInteractionRange();
        if (near != null && ready && (fight || active(Mod.KILLAURA))
                && p.squaredDistanceTo(near) <= reach * reach && p.canSee(near)) attack(mc, near);

        if (ticks % 40 == 0) scan(mc);
    }

    private static void attack(MinecraftClient mc, LivingEntity target) {
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private static void scan(MinecraftClient mc) {
        found.clear();
        BlockPos me = mc.player.getBlockPos();
        if (active(Mod.STORAGE_FINDER)) {
            List<BlockPos> hits = new ArrayList<>();
            var c = mc.player.getChunkPos();
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                var chunk = mc.world.getChunkManager().getWorldChunk(c.x + x, c.z + z);
                if (chunk == null) continue;
                chunk.getBlockEntities().forEach((pos, be) -> {
                    if (be instanceof net.minecraft.inventory.Inventory) hits.add(pos);
                });
            }
            hits.sort(Comparator.comparingDouble(me::getSquaredDistance));
            if (hits.size() >= 10) found.add("Possible base: " + hits.size() + " containers nearby");
            hits.stream().limit(6).forEach(b -> found.add("Storage " + b.toShortString()));
        }
        if (active(Mod.ORE_FINDER)) {
            List<BlockPos> ores = new ArrayList<>();
            for (BlockPos b : BlockPos.iterateOutwards(me, 16, 16, 16)) {
                var s = mc.world.getBlockState(b);
                if (s.isIn(BlockTags.DIAMOND_ORES) || s.isOf(Blocks.ANCIENT_DEBRIS)) ores.add(b.toImmutable());
                if (ores.size() == 6) break;
            }
            ores.forEach(b -> found.add("Ore " + b.toShortString()));
        }
    }

    public static void toggle(Mod m) {
        m.on = !m.on;
        found.clear();
        Properties props = new Properties();
        for (Mod x : Mod.values()) props.setProperty(x.name(), String.valueOf(x.on));
        try (Writer w = Files.newBufferedWriter(CONFIG)) { props.store(w, "KALI"); }
        catch (IOException ignored) { }
    }

    private static void load() {
        Properties props = new Properties();
        try (Reader r = Files.newBufferedReader(CONFIG)) { props.load(r); }
        catch (IOException ignored) { }
        for (Mod m : Mod.values()) m.on = Boolean.parseBoolean(props.getProperty(m.name()));
    }
}
