package softpulse;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import java.nio.file.Files;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import java.nio.file.Path;

public class SoftPulse implements ClientModInitializer {
    static final String[] NAMES = {"FPS", "Координаты", "Броня", "Клавиши", "Частицы удара", "Трейл", "Звук удара", "Звук еды", "Меч в руке", "Часы", "Пинг", "Кнопки мыши", "Прицел", "Скорость", "Тема", "Цвет трейла", "Плащ", "Друзья", "Цвет неба", "Нимб", "Инфо о цели", "Красный прицел", "Место инфо", "Буст FPS", "Тихий фон", "Эффекты зелий", "Круг прыжка"};
    static final String[] COLOR = {"мята", "бирюза", "небо", "синий", "лаванда", "фиолет", "розовый", "красный", "персик", "золото", "лайм", "белый"};
    static final String[] OFF_COLOR = java.util.stream.Stream.concat(java.util.stream.Stream.of("выкл"), java.util.Arrays.stream(COLOR)).toArray(String[]::new);
    static final int[] PALETTE = {0xFF6EC8C8, 0xFF2FB5A8, 0xFF8CC3F0, 0xFF5A6ED2, 0xFFAFA0E6, 0xFF9650C8, 0xFFE6A0C3, 0xFFDC4650, 0xFFF0B496, 0xFFF0CD69, 0xFFA0D66E, 0xFFFFFFFF};
    static final String[] TOGGLE = {"выкл", "вкл"}, SOUNDS = {"выкл", "колокол", "аметист", "опыт", "дзынь"};
    static final String[][] OPTIONS = {TOGGLE, TOGGLE, TOGGLE, TOGGLE, TOGGLE,
            {"выкл", "звёзды", "огонь", "души", "сердца"}, SOUNDS, SOUNDS,
            {"обычный", "низкий", "к центру", "маленький", "вперёд"},
            TOGGLE, TOGGLE, TOGGLE, {"выкл", "точка", "крест", "квадрат"}, TOGGLE, COLOR,
            OFF_COLOR, {"выкл", "мята", "лаванда", "розовый", "мечи"}, TOGGLE, OFF_COLOR, OFF_COLOR, TOGGLE, TOGGLE, {"справа", "слева", "над прицелом", "под прицелом", "вверху"}, {"не трогать", "мягкий", "средний", "максимум"}, TOGGLE, TOGGLE, TOGGLE};
    static int savedLimit = -1;
    static boolean wasOnGround = true;
    static final int[] V = {1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    static final Path FRIENDS = FabricLoader.getInstance().getConfigDir().resolve("hunterx-friends.txt");
    static final java.util.Set<String> friends = new java.util.TreeSet<>();
    public static int cape() { return V[16]; }
    static int accent() { return PALETTE[V[14]]; }
    static int ticks;
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("softpulse.txt");
    static final int BG = 0x90181424, TEAL = 0xFF6EC8C8, PINK = 0xFFE6A0C3, WHITE = 0xFFECEEF4;

    @Override
    public void onInitializeClient() {
        load();
        try { friends.addAll(Files.readAllLines(FRIENDS)); } catch (Exception ignored) { }
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
            ClientCommandManager.literal("hxfriend")
                .then(ClientCommandManager.literal("add").then(ClientCommandManager.argument("name", StringArgumentType.word())
                    .executes(c -> friend(c.getSource(), StringArgumentType.getString(c, "name"), true))))
                .then(ClientCommandManager.literal("remove").then(ClientCommandManager.argument("name", StringArgumentType.word())
                    .executes(c -> friend(c.getSource(), StringArgumentType.getString(c, "name"), false))))));
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("softpulse", "main"));
        var key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.softpulse.menu",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) if (mc.screen == null) mc.setScreen(new Menu());
            tick(mc);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("softpulse", "hud"), (g, delta) -> hud(g));
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (level.isClientSide()) {
                play(V[6]);
                if (V[4] == 1)
                for (int i = 0; i < 6; i++)
                    level.addParticle(ParticleTypes.END_ROD, target.getX(), target.getY() + 1, target.getZ(),
                            (Math.random() - .5) * .2, Math.random() * .15, (Math.random() - .5) * .2);
            }
            return InteractionResult.PASS;
        });
    }

    static int friend(FabricClientCommandSource source, String name, boolean add) {
        if (add) friends.add(name.toLowerCase()); else friends.remove(name.toLowerCase());
        try { Files.write(FRIENDS, friends); } catch (Exception ignored) { }
        source.sendFeedback(Component.literal((add ? "Добавлен: " : "Удалён: ") + name));
        return 1;
    }

    static void box(GuiGraphics g, String text, int x, int y, int accent) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + font.width(text) + 10, y + 14, BG);
        g.fill(x, y, x + 2, y + 14, accent);
        g.drawString(font, text, x + 6, y + 3, WHITE, true);
    }

    static void hud(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        int top = 36;
        if (V[9] == 1) { box(g, java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")), 4, top, accent()); top += 16; }
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        if (V[10] == 1 && info != null) { box(g, info.getLatency() + " ms", 4, top, accent()); top += 16; }
        if (V[13] == 1) box(g, String.format("%.1f б/с", p.getDeltaMovement().horizontalDistance() * 20), 4, top, accent());
        if (V[11] == 1) {
            cap(g, "L", 4, g.guiHeight() - 74, mc.options.keyAttack);
            cap(g, "R", 22, g.guiHeight() - 74, mc.options.keyUse);
        }
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (V[12] == 1) g.fill(cx - 1, cy - 1, cx + 1, cy + 1, accent());
        if (V[12] == 2) { g.fill(cx - 5, cy, cx + 5, cy + 1, accent()); g.fill(cx, cy - 5, cx + 1, cy + 5, accent()); }
        if (V[12] == 3) g.renderOutline(cx - 4, cy - 4, 8, 8, accent());
        if (V[17] == 1 && mc.getConnection() != null) {
            int fy = 4;
            for (var online : mc.getConnection().getOnlinePlayers()) {
                String name = online.getProfile().name();
                if (!friends.contains(name.toLowerCase())) continue;
                box(g, "★ " + name, g.guiWidth() - mc.font.width("★ " + name) - 14, fy, accent());
                fy += 16;
            }
        }
        // only players in hit range, never invisible ones
        if (mc.crosshairPickEntity instanceof Player t && !t.isInvisible()) {
            if (V[21] == 1) {
                g.fill(cx - 4, cy, cx + 5, cy + 1, 0xFFFF4040);
                g.fill(cx, cy - 4, cx + 1, cy + 5, 0xFFFF4040);
            }
            if (V[20] == 1) {
                double dist = Math.sqrt(t.getBoundingBox().distanceToSqr(p.getEyePosition()));
                String[] lines = {t.getName().getString(),
                        "HP " + (int) Math.ceil(t.getHealth()) + "  броня " + t.getArmorValue(),
                        String.format("%.1f из %.1f м", dist, p.entityInteractionRange())};
                int w = 0;
                for (String line : lines) w = Math.max(w, mc.font.width(line) + 10);
                int x = switch (V[22]) { case 0 -> cx + 12; case 1 -> cx - 12 - w; default -> cx - w / 2; };
                int y = switch (V[22]) { case 2 -> cy - 58; case 3 -> cy + 14; case 4 -> 24; default -> cy + 6; };
                for (int i = 0; i < lines.length; i++) box(g, lines[i], x, y + i * 16, accent());
            }
        }
        if (V[25] == 1) {
            int ey = 24;
            for (var effect : p.getActiveEffects()) {
                String text = effect.getEffect().value().getDisplayName().getString() + " "
                        + (effect.isInfiniteDuration() ? "∞" : effect.getDuration() / 20 + " с");
                box(g, text, g.guiWidth() - mc.font.width(text) - 14, ey + 40, accent());
                ey += 16;
            }
        }
        if (V[0] == 1) box(g, mc.getFps() + " FPS", 4, 4, accent());
        if (V[1] == 1) box(g, (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " "
                + (int) Math.floor(p.getZ()) + "  " + p.getDirection().getName(), 4, 20, accent());
        if (V[2] == 1 && !FabricLoader.getInstance().isModLoaded("inventoryhud")) {
            int y = g.guiHeight() / 2 - 36;
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = p.getItemBySlot(slot);
                if (s.isEmpty()) continue;
                g.renderItem(s, 4, y);
                if (s.isDamageableItem())
                    g.drawString(mc.font, String.valueOf(s.getMaxDamage() - s.getDamageValue()), 23, y + 5, WHITE, true);
                y += 18;
            }
        }
        if (V[3] == 1) {
            var o = mc.options;
            int x = 4, y = g.guiHeight() - 56;
            cap(g, "W", x + 18, y, o.keyUp);
            cap(g, "A", x, y + 18, o.keyLeft);
            cap(g, "S", x + 18, y + 18, o.keyDown);
            cap(g, "D", x + 36, y + 18, o.keyRight);
        }
    }

    static void cap(GuiGraphics g, String t, int x, int y, KeyMapping k) {
        g.fill(x, y, x + 16, y + 16, k.isDown() ? accent() : BG);
        g.drawString(Minecraft.getInstance().font, t, x + 5, y + 4, WHITE, true);
    }

    static void boost() {
        if (V[23] == 0) return;
        var o = Minecraft.getInstance().options;
        int i = V[23] - 1;
        o.framerateLimit().set(60);
        o.renderDistance().set(new int[]{12, 8, 6}[i]);
        o.simulationDistance().set(new int[]{8, 5, 5}[i]);
        o.entityDistanceScaling().set(new double[]{1.0, 0.75, 0.5}[i]);
        o.biomeBlendRadius().set(new int[]{2, 1, 0}[i]);
        o.entityShadows().set(i == 0);
        if (i > 0) o.cloudStatus().set(CloudStatus.OFF);
        o.save();
    }

    static void tick(Minecraft mc) {
        boolean away = V[24] == 1 && !mc.isWindowActive();
        if (away && savedLimit < 0) {
            savedLimit = mc.options.framerateLimit().get();
            mc.options.framerateLimit().set(10);
        } else if (!away && savedLimit >= 0) {
            mc.options.framerateLimit().set(savedLimit);
            savedLimit = -1;
        }
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        ticks++;
        if (V[26] == 1 && wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0)
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                mc.level.addParticle(new DustParticleOptions(accent() & 0xFFFFFF, 0.8f),
                        p.getX() + Math.cos(a) * .7, p.getY() + .05, p.getZ() + Math.sin(a) * .7, 0, 0, 0);
            }
        wasOnGround = p.onGround();
        if (V[19] > 0 && ticks % 4 == 0)
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                mc.level.addParticle(new DustParticleOptions(PALETTE[V[19] - 1] & 0xFFFFFF, 0.5f),
                        p.getX() + Math.cos(a) * .35, p.getY() + p.getBbHeight() + .35, p.getZ() + Math.sin(a) * .35, 0, 0, 0);
            }
        if (V[5] > 0 && ticks % 2 == 0 && p.getDeltaMovement().horizontalDistanceSqr() > 0.003) {
            var type = switch (V[5]) {
                case 2 -> ParticleTypes.FLAME;
                case 3 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 4 -> ParticleTypes.HEART;
                default -> ParticleTypes.END_ROD;
            };
            var look = p.getForward();
            mc.level.addParticle(V[15] > 0 ? new DustParticleOptions(PALETTE[V[15] - 1] & 0xFFFFFF, 1.0f) : type, p.getX() - look.x * .6, p.getY() + .15, p.getZ() - look.z * .6, 0, 0.01, 0);
        }
        if (ticks % 6 == 0 && p.isUsingItem() && p.getUseItem().has(DataComponents.FOOD)) play(V[7]);
    }

    public static int sky() { return V[18] == 0 ? 0 : PALETTE[V[18] - 1]; }

    static void play(int choice) {
        if (choice == 0) return;
        var sound = switch (choice) {
            case 1 -> SoundEvents.NOTE_BLOCK_BELL.value();
            case 2 -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case 3 -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            default -> SoundEvents.ARROW_HIT_PLAYER;
        };
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.2f, 0.5f));
    }

    public static int swordStyle() { return V[8]; }

    static void load() {
        try {
            var parts = Files.readString(FILE).trim().split(",");
            for (int i = 0; i < V.length && i < parts.length; i++)
                V[i] = Math.floorMod(Integer.parseInt(parts[i]), OPTIONS[i].length);
        } catch (Exception ignored) { }
    }

    static void save() {
        var s = new StringBuilder();
        for (int v : V) s.append(v).append(',');
        try { Files.writeString(FILE, s); } catch (Exception ignored) { }
    }
}
