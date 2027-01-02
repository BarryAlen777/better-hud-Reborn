package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;
import static cn.blockforge.generated.hudhttpsgithubcommcc.ClientHud.decimal;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.*;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class HudTarget {
    private static final EquipmentSlot[] PLAYER_SLOTS = { EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND };
    private static final String[] POINTS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};
    private static net.minecraft.client.multiplayer.ClientLevel nameLevel;
    private static net.minecraft.core.BlockPos requestedName;
    private static long nameRequestedAt;
    private static Component receivedName;

    static void receiveName(net.minecraft.network.Connection source, HudContainerNetwork.Name name) {
        var mc = Minecraft.getInstance();
        if (mc.getConnection() != null && mc.getConnection().getConnection() == source
                && nameLevel == mc.level && name.pos().equals(requestedName))
            receivedName = name.value().getString().isEmpty() ? null : name.value();
    }

    private static Component containerName(Minecraft mc,net.minecraft.core.BlockPos pos) {
        if (mc.level != nameLevel || !pos.equals(requestedName)) {
            nameLevel = mc.level;
            requestedName = pos.immutable();
            nameRequestedAt = 0;
            receivedName = null;
        }
        var connection = mc.getConnection();
        if (connection != null && connection.hasChannel(HudContainerNetwork.Query.TYPE)) {
            long now = net.minecraft.Util.getMillis();
            if (nameRequestedAt == 0 || now - nameRequestedAt >= 2500) {
                nameRequestedAt = now;
                PacketDistributor.sendToServer(new HudContainerNetwork.Query(pos));
            }
        }
        return receivedName;
    }

    static void render(HudCanvas hud) {
        var mc = hud.mc;
        boolean editing = mc.screen instanceof HudLayoutScreen;
        boolean preferJade = !editing && HudJadeCompatibility.enabled();
        if (COMPASS.on() && COMPASS_REQUIRE.get().matches(mc.player,Items.COMPASS)) compass(hud);
        boolean showBlock = BLOCK.on() && !HudJadeCompatibility.hides(BLOCK,preferJade);
        boolean showDistance = DISTANCE.on() && !HudJadeCompatibility.hides(DISTANCE,preferJade);
        boolean showSign = SIGN.on();
        if (showBlock || showDistance || showSign) block(hud,showBlock,showDistance,showSign);
        boolean world = TARGET_DISPLAY.get() == TargetDisplay.WORLD && !editing;
        boolean mobEnabled = MOB.on() && !HudJadeCompatibility.hides(MOB,preferJade);
        LivingEntity target = !world && (mobEnabled || PLAYER.on() || HORSE.on()) ? focused(mc) : null;
        if (target != null) {
            if (mobEnabled && mobTypeEnabled(target)) health(hud,target);
            if (PLAYER.on() && target instanceof Player player) equipment(hud,player,preferJade);
        }
        if (HORSE.on()) {
            if (target instanceof AbstractHorse horse && !jadeShowsHorseStats(horse,preferJade)) horse(hud,horse);
            else if (mc.player.getVehicle() instanceof AbstractHorse mount) horse(hud,mount);
        }
    }

    private static boolean jadeShowsHorseStats(AbstractHorse horse,boolean preferJade) {
        // Jade displays llama strength instead of speed/jump, and skips camels.
        return preferJade && !(horse instanceof Camel) && !(horse instanceof Llama);
    }

    private static boolean mobTypeEnabled(LivingEntity entity) {
        return entity instanceof Player ? MOB_PLAYERS.get() : MOB_MOBS.get();
    }

    // Name tags, distance and the HUD share the same sight line, including misses.
    // Never keep a pick across frames: the view can turn between two client ticks.
    private static SightLine frameSight;

    @SubscribeEvent public static void renderTick(RenderFrameEvent.Pre event) {
        frameSight = null;
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == nameLevel) {
            nameLevel = null;
            requestedName = null;
            receivedName = null;
        }
    }

    private static final class SightLine {
        final Entity camera;
        final float partial;
        final double range;
        final Vec3 eye;
        final HitResult block;
        private boolean searched;
        private EntityHitResult entity;

        SightLine(Entity camera, float partial, double range) {
            this.camera = camera;
            this.partial = partial;
            this.range = range;
            eye = camera.getEyePosition(partial);
            block = camera.pick(range,partial,false);
        }

        EntityHitResult entity(Minecraft mc) {
            if (!searched) {
                Vec3 vector = camera.getViewVector(partial).scale(range);
                double reach = block.getType() == HitResult.Type.MISS ? range * range : eye.distanceToSqr(block.getLocation());
                entity = ProjectileUtil.getEntityHitResult(camera,eye,eye.add(vector),camera.getBoundingBox().expandTowards(vector).inflate(1),
                        e -> e instanceof LivingEntity living && living.isAlive() && e.isPickable() && !e.isSpectator() && !e.isInvisibleTo(mc.player),reach);
                searched = true;
            }
            return entity;
        }
    }

    private static SightLine sight(Minecraft mc) {
        var camera = mc.getCameraEntity();
        if (camera == null) return null;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
        int range = RAY_DISTANCE.get();
        if (frameSight == null || frameSight.camera != camera || frameSight.partial != partial || frameSight.range != range)
            frameSight = new SightLine(camera,partial,range);
        return frameSight;
    }

    private static LivingEntity focused(Minecraft mc) {
        var line = sight(mc);
        var hit = line == null ? null : line.entity(mc);
        return hit == null ? null : (LivingEntity)hit.getEntity();
    }

    @SubscribeEvent public static void worldLabel(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof LivingEntity living) || TARGET_DISPLAY.get() != TargetDisplay.WORLD) return;
        Minecraft mc = Minecraft.getInstance();
        if (!ClientHud.active() || mc.player == null || mc.options.hideGui || mc.screen instanceof HudLayoutScreen
                || (HIDE_DEBUG.get() && ClientHud.debugVisible(mc))) return;
        boolean preferJade = HudJadeCompatibility.enabled();
        boolean mob = MOB.on() && !HudJadeCompatibility.hides(MOB,preferJade) && mobTypeEnabled(living);
        boolean player = PLAYER.on() && living instanceof Player;
        boolean horse = HORSE.on() && living instanceof AbstractHorse mount && living != mc.player.getVehicle()
                && !jadeShowsHorseStats(mount,preferJade);
        if ((!mob && !player && !horse) || focused(mc) != living) return;
        var lines = new ArrayList<Component>();
        if (mob) lines.add(Component.translatable("betterhud.target_health",living.getDisplayName(),decimal(living.getHealth()),decimal(living.getMaxHealth())));
        if (horse) {
            String stats = horseText((AbstractHorse)living);
            if (!stats.isEmpty()) lines.add(Component.literal(stats));
        }
        if (player) {
            if (!preferJade && living.getArmorValue() > 0) lines.add(Component.translatable("betterhud.target_armor",living.getArmorValue()));
            for (EquipmentSlot slot : PLAYER_SLOTS) {
                var stack = living.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                lines.add(stack.getHoverName());
                if (slot == EquipmentSlot.MAINHAND) addEnchantments(stack, lines);
            }
        }
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            pose.translate(0,living.getBbHeight() + .75,0);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            float scale = .025F * WORLD_SCALE.get() / 100F;
            pose.scale(-scale,-scale,scale);
            for (int i = 0; i < lines.size(); i++) {
                var line = lines.get(i);
                int tint = color(mob && i == 0 ? MOB : horse ? HORSE : PLAYER,0xF5FFE9);
                mc.font.drawInBatch(line,-mc.font.width(line) / 2F,(i - lines.size() + 1) * 10F,0xFF000000 | tint,false,
                        pose.last().pose(),event.getMultiBufferSource(),Font.DisplayMode.NORMAL,0x80000000,event.getPackedLight());
            }
        } finally { pose.popPose(); }
    }

    // These marks belong to the bezel, not to world headings. Never translate them with yaw.
    private static final int[] NOTCH_OFFSETS = {5,11,17,23,30,36,44,53,64};
    private static final String[] CARDINALS = {"S", "W", "N", "E"};

    private static void compass(HudCanvas hud) {
        float yaw = Mth.wrapDegrees(hud.mc.gameRenderer.getMainCamera().getYRot());
        int accent = color(COMPASS,0x90E9FF);
        if (COMPASS_MODE.get() == Mode.TEXT) {
            int point = Math.floorMod(Math.round(yaw / 45F),8);
            hud.badge(COMPASS,HudCanvas.text("facing",HudCanvas.text("direction." + POINTS[point]),Math.floorMod(Math.round(yaw),360)),accent);
            return;
        }
        boolean classic = CLASSIC.get();
        int width = classic ? 180 : Math.min(156,hud.width / 2);
        hud.row(COMPASS,width,17,box -> {
            int left = box.x(), right = left + box.width() - 1, center = left + box.width() / 2, y = box.y();
            var g = hud.g;
            if (classic && BACKGROUND.on()) {
                g.fill(left,y,right + 1,y + box.height(),0xAA000000);
                int inner = box.width() * 2 / 9;
                g.fill(center - inner,y,center + inner,y + box.height(),0x55555555);
            } else if (!classic) hud.panel(box,accent);
            if (NOTCHES.get()) for (int offset : NOTCH_OFFSETS) {
                int dx = Math.round(offset * box.width() / 180F);
                g.fill(center - dx,y - 2,center - dx + 1,y + 3,0xDD000000 | accent);
                g.fill(center + dx,y - 2,center + dx + 1,y + 3,0xDD000000 | accent);
            }
            g.fill(left,y - 3,left + 1,y + 4,0xFFFF3535);
            g.fill(right,y - 3,right + 1,y + 4,0xFFFF3535);
            g.fill(center,y - 3,center + 1,y + 4,0xFFFF3535);

            // Project just the four letters. Keep fractional positions through the GUI transform;
            // sin/cos are continuous at the north seam, even when the camera wraps by 360 degrees.
            double angle = Math.toRadians(yaw);
            double sin = Math.sin(angle), cos = Math.cos(angle);
            float perspective = PERSPECTIVE.get() * .01F;
            for (int i = 0; i < 4; i++) {
                double forward = cos, side = -sin;
                sin = -cos;
                cos = -side;
                if (forward <= -.5) continue;
                float fade = Mth.clamp((float)forward + .5F,0F,1F);
                int alpha = Math.round(255 * fade * fade * (3 - 2 * fade));
                if (alpha < 5) continue; // Very low alpha is treated as opaque by the font renderer.
                int tint = i == 2 ? 0xFF4545 : i == 0 ? 0x5599FF : accent;
                float scale = 1F + perspective * (float)Math.max(0,forward) * .65F;
                String label = classic ? CARDINALS[i] : HudCanvas.text("direction." + POINTS[i * 2]);
                g.pose().pushPose();
                try {
                    g.pose().translate(center + side * (box.width() / 2.0 - 5),y + 5,0);
                    g.pose().scale(scale,scale,1);
                    g.drawCenteredString(hud.font,label,0,0,(alpha << 24) | tint);
                } finally { g.pose().popPose(); }
            }
        });
    }

    private static void block(HudCanvas hud,boolean showBlock,boolean showDistance,boolean showSign) {
        Minecraft mc = hud.mc;
        var ray = sight(mc);
        if (ray == null) return;
        var picked = ray.block;
        if (showDistance) {
            HitResult distanceHit = ray.entity(mc);
            if (distanceHit == null) distanceHit = picked;
            if (distanceHit.getType() != HitResult.Type.MISS) {
                String meters = decimal(ray.eye.distanceTo(distanceHit.getLocation()));
                hud.badge(DISTANCE,HudCanvas.text(DISTANCE_MODE.get() == Mode.VISUAL ? "distance_compact" : "distance_text",meters),color(DISTANCE,0xFFD479));
            }
        }
        if ((!showBlock && !showSign) || !(picked instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !mc.level.hasChunkAt(hit.getBlockPos())) return;
        var pos = hit.getBlockPos();
        if (showBlock) {
            var state = mc.level.getBlockState(pos);
            String name = state.getBlock().getName().getString();
            if (BLOCK_NAMES.get() && mc.level.getBlockEntity(pos) instanceof Nameable named) {
                Component custom = named.hasCustomName() ? named.getDisplayName() : ray.eye.distanceToSqr(hit.getLocation()) <= 36
                        ? containerName(mc,pos) : null;
                if (custom != null) name = custom.getString();
            }
            if (BLOCK_IDS.get()) name += " · " + BuiltInRegistries.BLOCK.getKey(state.getBlock());
            int accent = color(BLOCK,0x90E9FF);
            ItemStack stack = BLOCK_ITEM.get() ? state.getBlock().getCloneItemStack(mc.level,pos,state) : ItemStack.EMPTY;
            if (stack.isEmpty()) hud.badge(BLOCK,name,accent); else hud.item(BLOCK,stack,name,accent);
        }
        if (!showSign || (!EXTENDED_SIGN.on() && ray.eye.distanceToSqr(hit.getLocation()) > 36)) return;
        if (mc.level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            boolean front = sign.isFacingFrontText(mc.player);
            boolean filtered = mc.isTextFilteringEnabled();
            Component[] lines = sign.getText(front).getMessages(filtered);
            if (blank(lines)) lines = sign.getText(!front).getMessages(filtered);
            if (blank(lines)) return;
            int width = 55;
            for (Component line : lines) width = Math.max(width, hud.font.width(line));
            Component[] shown = lines;
            hud.row(SIGN, Math.min(hud.width / 2, width + 12), shown.length * (hud.font.lineHeight + 1) + 6, box -> {
                hud.panel(box, color(SIGN,0xFFD479));
                for (int i = 0; i < shown.length; i++) {
                    String line = hud.fit(shown[i].getString(), box.width() - 10);
                    hud.g.drawCenteredString(hud.font, line, box.x() + box.width() / 2, box.y() + 3 + i * (hud.font.lineHeight + 1), color(SIGN,0xFFF7DD));
                }
            });
        }
    }

    private static boolean blank(Component[] lines) {
        for (Component line : lines) if (!line.getString().isBlank()) return false;
        return true;
    }

    private static void health(HudCanvas hud, LivingEntity target) {
        if (!target.isAlive()) return;
        float current = target.getHealth(), max = target.getMaxHealth();
        String hp = decimal(current) + "/" + decimal(max);
        float absorption = target.getAbsorptionAmount();
        String value = absorption > 0 ? hp + " +" + decimal(absorption) : hp;
        hud.row(MOB, Math.min(170, hud.width / 2), 20, box -> {
            int x = box.x(), y = box.y(), w = box.width();
            int color = current <= max * .25F ? 0xFF6969 : color(MOB,0xA6F596);
            hud.panel(box, color);
            String name = hud.fit(target.getDisplayName().getString(), Math.max(10, w - 14 - hud.font.width(value)));
            hud.g.drawString(hud.font, name, x + 4, y + 3, 0xFFFFFF);
            hud.g.drawString(hud.font, value, x + w - 4 - hud.font.width(value), y + 3, color);
            int threshold = MOB_COMPRESS.get();
            int hearts = Mth.ceil(max / 2F);
            if (hearts <= Math.min((w - 8) / 8,20) && (threshold == 0 || max <= threshold)) {
                for (int i = 0; i < hearts; i++) {
                    int hx = x + 4 + i * 8;
                    HudVanilla.drawSprite(hud.g, "heart/container", hx, y + 11, 9, 9);
                    if (current > i * 2) HudVanilla.drawSprite(hud.g, current >= i * 2 + 2 ? "heart/full" : "heart/half", hx, y + 11, 9, 9);
                }
            } else {
                hud.g.fill(x + 4,y + 14,x + w - 4,y + 17,1,0xFF353638);
                int bar = Math.round((w - 8) * Mth.clamp(current / Math.max(1F,max),0F,1F));
                if (bar > 0) hud.g.fill(x + 4,y + 14,x + 4 + bar,y + 17,2,0xFF000000 | color);
            }
        });
    }

    private static void equipment(HudCanvas hud,Player player,boolean preferJade) {
        List<ItemStack> icons = new ArrayList<>();
        for (var slot : PLAYER_SLOTS) {
            var stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) icons.add(stack);
        }
        if (icons.isEmpty()) return;
        String name = hud.fit(player.getName().getString(), Math.max(28, hud.width / 2 - 12));
        var tooltip = new ArrayList<Component>();
        if (!preferJade && player.getArmorValue() > 0) tooltip.add(Component.translatable("betterhud.target_armor",player.getArmorValue()));
        var main = player.getMainHandItem();
        if (!main.isEmpty() && PLAYER_LINES.get() != 0) {
            tooltip.add(main.getHoverName());
            addEnchantments(main,tooltip);
        }
        int w = Math.max(icons.size() * 18 + 6,hud.font.width(name) + 10);
        for (Component line : tooltip) w = Math.max(w,Math.min(hud.width / 2,hud.font.width(line) + 8));
        hud.row(PLAYER, w, 31 + tooltip.size() * 10, box -> {
            int accent = color(PLAYER,0x90E9FF);
            hud.panel(box,accent);
            hud.g.drawCenteredString(hud.font,name,box.x() + box.width() / 2,box.y() + 2,accent);
            int x = box.x() + (box.width() - icons.size() * 18) / 2;
            for (ItemStack stack : icons) {
                hud.g.renderItem(stack, x, box.y() + 13);
                hud.g.renderItemDecorations(hud.font, stack, x, box.y() + 13);
                x += 18;
            }
            for (int i = 0; i < tooltip.size(); i++)
                hud.g.drawCenteredString(hud.font,hud.fit(tooltip.get(i).getString(),box.width() - 6),box.x() + box.width() / 2,box.y() + 31 + i * 10,0xFFFFFF);
        });
    }

    private static void addEnchantments(ItemStack stack,List<Component> lines) {
        int count = 0, limit = PLAYER_LINES.get();
        for (var entry : net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            if (limit >= 0 && count++ >= limit) break;
            lines.add(net.minecraft.world.item.enchantment.Enchantment.getFullname(entry.getKey(), entry.getIntValue()));
        }
    }

    private static void horse(HudCanvas hud, AbstractHorse horse) {
        String stats = horseText(horse);
        if (!stats.isEmpty()) hud.badge(HORSE,stats,color(HORSE,0xFFD479));
    }

    private static String horseText(AbstractHorse horse) {
        double speed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16;
        double jump = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
        double height = 0;
        // Integrate vertical motion in a flat, unobstructed world, without external boosts.
        for (int tick = 0; tick < 60 && jump > 0; tick++) {
            height += jump;
            jump = (jump - .08) * .98;
        }
        if (HORSE_SPEED.get() && HORSE_JUMP.get()) return HudCanvas.text("horse_stats",decimal(speed),decimal(height));
        if (HORSE_SPEED.get()) return HudCanvas.text("horse_speed",decimal(speed));
        return HORSE_JUMP.get() ? HudCanvas.text("horse_jump",decimal(height)) : "";
    }
}
