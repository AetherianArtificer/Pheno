package com.aetherianartificer.pheno.client.wheel;

import com.aetherianartificer.pheno.client.ClientSettings;
import com.aetherianartificer.pheno.client.ui.Palette;
import com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload;
import com.aetherianartificer.pheno.ability.AbilityViewRequestC2SPayload;
import com.aetherianartificer.pheno.ability.ActivateAbilityC2SPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The ability wheel: eight slots, with two more sets behind the layer keys. */
public final class AbilityWheelScreen extends Screen {

    /** Positions on the dial. */
    private static final int SLOTS = 8;
    private static final int LAYERS = 3;

    private static final int R_OUT = 84;
    private static final int R_RIM = 83;
    private static final int R_ARC_OUT = 82;
    private static final int R_ARC_IN = 77;
    private static final int R_FACE = 26;
    private static final int R_SLOT = 56;
    private static final int FRAME = 26;
    /** Inside this radius nothing is selected, so releasing cancels. */
    private static final int DEAD_ZONE = R_FACE;

    private int hovered = -1;
    /** Which eight the dial is showing: 0 normally, 1 on shift, 2 on control. */
    private int layer;

    public AbilityWheelScreen() {
        super(Component.translatable("pheno.ability.wheel.title"));
    }

    @Override
    protected void init() {
        ClientAbilityLoadout.refreshLocal();
        AbilityViewRequestC2SPayload request = new AbilityViewRequestC2SPayload();
        //? if neoforge {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(request);
        //?} else {
        /*com.aetherianartificer.pheno.PhenoNetwork.sendToServer(request);
        *///?}
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    //? if >=1.21 {
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        drawVignette(g);
    }
    //?} else {
    /*@Override
    public void renderBackground(GuiGraphics g) {
        drawVignette(g);
    }
    *///?}

    private void drawVignette(GuiGraphics g) {
        int cx = width / 2;
        int cy = wheelCentreY();
        int reach = R_OUT + 74;
        for (int i = 0; i < 13; i++) {
            WheelArt.disc(g, cx, cy, reach - (reach - R_FACE) * i / 13, 0x11000000);
        }
    }

    private int wheelCentreY() {
        return height / 2 - 12;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        //? if >=1.21 {
        super.render(g, mouseX, mouseY, partialTick);
        //?} else {
        /*renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        *///?}
        int cx = width / 2;
        int cy = wheelCentreY();
        hovered = wedgeAt(mouseX - cx, mouseY - cy);
        layer = com.aetherianartificer.pheno.client.PhenoKeys.isHeld(minecraft,
                com.aetherianartificer.pheno.client.PhenoKeys.LAYER_THIRD) ? 2
                : com.aetherianartificer.pheno.client.PhenoKeys.isHeld(minecraft,
                        com.aetherianartificer.pheno.client.PhenoKeys.LAYER_SECOND) ? 1 : 0;
        long now = minecraft == null || minecraft.level == null ? 0L : minecraft.level.getGameTime();

        drawDial(g, cx, cy, now);
        for (int i = 0; i < SLOTS; i++) drawSlot(g, cx, cy, i, now);
        drawHub(g, cx, cy);
        drawPlate(g, cx, cy);
    }

    private void drawDial(GuiGraphics g, int cx, int cy, long now) {
        float[] fill = new float[SLOTS];
        boolean[] steady = new boolean[SLOTS];
        boolean[] tracked = new boolean[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            AbilityLoadoutS2CPayload.Entry entry = ClientAbilityLoadout.slot(slotFor(i));
            tracked[i] = entry != null
                    && (entry.toggle() || entry.cooldownTicks() > 0 || entry.costAmount() > 0 || !entry.usable());
            if (entry == null) continue;
            steady[i] = entry.toggle() && !(entry.toggledOn() && entry.activeTicks() > 0);
            fill[i] = entry.toggle() ? (entry.toggledOn() ? activeFraction(entry, now) : 0f) : readyFraction(entry, now);
            if (!affordable(entry) || (!entry.usable() && !entry.toggledOn())) fill[i] = 0f;
        }

        WheelArt.disc(g, cx, cy, R_OUT + 1, Palette.DESK_EDGE);
        WheelArt.paintRing(g, cx, cy, R_OUT, R_FACE, SLOTS, (sector, within, dx, dy) -> {
            int offset = Math.abs(dx);
            boolean aimed = sector == hovered;
            int face = switch (layer) {
                case 1 -> aimed ? 0xFF31404E : 0xFF1B1E24;
                case 2 -> aimed ? 0xFF2F3D27 : 0xFF1C2119;
                default -> aimed ? 0xFF4A3618 : 0xFF221A0F;
            };

            int innerHalf = WheelArt.halfAt(R_ARC_IN, dy);
            if (offset <= WheelArt.halfAt(R_ARC_OUT, dy)
                    && (innerHalf == 0 || offset > innerHalf)) {
                if (!tracked[sector]) return face;
                if (within > fill[sector]) return 0xFF332818;
                return fill[sector] < 1f && !steady[sector] ? Palette.BRASS_DEEP : Palette.BRASS;
            }

            double edge = 0.55 / Math.max(1d, Math.sqrt(dx * dx + dy * dy)) / (2 * Math.PI / SLOTS);
            if (within < edge || within > 1 - edge) return Palette.DESK_EDGE;
            return face;
        });
        WheelArt.rim(g, cx, cy, R_OUT, R_RIM - 1);
    }

    private void drawSlot(GuiGraphics g, int cx, int cy, int index, long now) {
        AbilityLoadoutS2CPayload.Entry entry = ClientAbilityLoadout.slot(slotFor(index));
        double angle = wedgeCentre(index);
        int sx = cx + (int) Math.round(Math.cos(angle) * R_SLOT);
        int sy = cy + (int) Math.round(Math.sin(angle) * R_SLOT);
        boolean aimed = index == hovered;
        if (aimed) sy -= 1;

        int numeral = slotFor(index);
        if (entry == null) {
            WheelArt.socket(g, sx, sy, FRAME);
            WheelArt.number(g, sx + FRAME / 2 - 2, sy + FRAME / 2 - 7, numeral, 0xFF4A4034);
            return;
        }

        float ready = entry.toggle() && entry.toggledOn() ? 1f : readyFraction(entry, now);
        boolean cooling = ready < 1f || !affordable(entry) || !entry.usable();
        int rim;
        int inner;
        int edge;
        if (aimed) {
            rim = Palette.BRASS_HOT;
            inner = 0xFF3D2C10;
            edge = 0xFFFFF8E0;
        } else if (cooling) {
            rim = Palette.BRASS_DEEP;
            inner = 0xFF241A0E;
            edge = 0xFF5E5142;
        } else {
            rim = Palette.BRASS;
            inner = 0xFF33260F;
            edge = Palette.BRASS_HOT;
        }
        int x = sx - FRAME / 2;
        int y = sy - FRAME / 2;
        g.fill(x + 1, y + (aimed ? 3 : 2), x + FRAME + 1, y + FRAME + (aimed ? 3 : 2), 0x73000000);
        g.fill(x, y, x + FRAME, y + FRAME, Palette.DESK_EDGE);
        g.fill(x + 1, y + 1, x + FRAME - 1, y + FRAME - 1, rim);
        g.fill(x + 2, y + 2, x + FRAME - 2, y + FRAME - 2, inner);
        g.fill(x + 1, y + 1, x + FRAME - 1, y + 2, edge);

        if (!com.aetherianartificer.pheno.client.ui.IconArt
                .drawCentred(g, entry.icon(), sx, sy, 1f)) {
            String mark = com.aetherianartificer.pheno.ability.AbilityNames
                    .initialsOf(entry.name());
            g.drawString(font, mark, sx - font.width(mark) / 2, sy - 4,
                    aimed ? Palette.BRASS_HOT : 0xFFC0A46E, false);
        }

        g.flush();
        if (cooling) g.fill(x + 2, y + 2, x + FRAME - 2, y + FRAME - 2, 0x99140F08);
        if (entry.toggle()) {
            WheelArt.switchMark(g, x + 3, y + 3, entry.toggledOn());
        } else {
            WheelArt.sparkMark(g, x + 3, y + 3, cooling ? 0xFF6E5A38 : Palette.BRASS_DEEP);
        }
        WheelArt.number(g, x + FRAME - 2, y + FRAME - 7, numeral,
                aimed ? Palette.BRASS_HOT : 0xFF8A7048);
        if (cooling && entry.cooldownTicks() > 0) {
            int seconds = (int) Math.ceil((ClientAbilityLoadout.readyAt(entry) - now) / 20d);
            if (seconds > 0) WheelArt.number(g, x + 6, y + FRAME - 7, seconds, Palette.BRASS_HOT);
        } else if (entry.toggle() && entry.toggledOn() && entry.activeTicks() > 0 && entry.activeUntil() != Long.MAX_VALUE) {
            int seconds = (int) Math.ceil((entry.activeUntil() - now) / 20d);
            if (seconds > 0) WheelArt.number(g, x + 6, y + FRAME - 7, seconds, Palette.BRASS_HOT);
        }
    }

    private void drawHub(GuiGraphics g, int cx, int cy) {
        boolean armed = hovered < 0;
        WheelArt.hub(g, cx, cy, R_FACE, armed);
        if (armed) WheelArt.cancelMark(g, cx, cy, 0xFF6E5A38);
        for (int i = 0; i < LAYERS; i++) {
            int px = cx - 6 + i * 5;
            int py = cy + 13;
            g.fill(px, py, px + 3, py + 3, i == layer ? layerAccent() : 0xFF493A22);
        }
    }

    private int layerAccent() {
        return switch (layer) {
            case 1 -> 0xFF8FB4D6;
            case 2 -> 0xFF9CC77E;
            default -> Palette.BRASS_HOT;
        };
    }

    private record Label(String name, String tag, String kind, String cost, int costColor,
                         float costFill, boolean short_) {
        static final Label EMPTY = new Label("", "", "", "", 0, -1f, false);
    }

    private Label labelFor(AbilityLoadoutS2CPayload.Entry entry) {
        if (entry == null) return Label.EMPTY;
        String cost = "";
        int costColor = 0xFFB79A6C;
        float fill = -1f;
        boolean lacking = false;
        if (entry.costAmount() > 0 && !entry.costLabel().isEmpty()) {
            cost = Component.translatable("pheno.ability.wheel.cost",
                    entry.costAmount(), entry.costLabel()).getString();
            costColor = entry.costColor() == 0 ? 0xFFB79A6C : 0xFF000000 | entry.costColor();
            fill = Mth.clamp(entry.costHave() / (float) entry.costAmount(), 0f, 1f);
            lacking = !affordable(entry);
        }
        return new Label(entry.name(), entry.source(),
                kindWord(entry.toggle(), entry.toggledOn(), entry.kind()),
                cost, costColor, fill, lacking);
    }

    private static final float META = 0.75f;
    private static final int GAUGE_W = 26;

    private int metaWidth(Label label) {
        if (label.kind().isEmpty()) return 0;
        int width = font.width(label.kind());
        if (!label.tag().isEmpty()) width += font.width(label.tag()) + 8 + 5;
        if (!label.cost().isEmpty()) width += font.width("  ·  ") + font.width(label.cost());
        if (label.costFill() >= 0f) width += 5 + GAUGE_W;
        return Math.round(width * META);
    }

    private void drawPlate(GuiGraphics g, int cx, int cy) {
        AbilityLoadoutS2CPayload.Entry entry =
                hovered < 0 ? null : ClientAbilityLoadout.slot(slotFor(hovered));
        Label label = labelFor(entry);
        String name = label.name();
        if (entry == null) {
            name = Component.translatable(ClientAbilityLoadout.isEmpty()
                    ? "pheno.ability.wheel.nothing_prepared"
                    : hovered < 0 ? "pheno.ability.wheel.cancel"
                            : "pheno.ability.wheel.empty_slot").getString();
        }

        int widest = font.width(name);
        for (int i = 0; i < SLOTS; i++) {
            Label other = labelFor(ClientAbilityLoadout.slot(slotFor(i)));
            widest = Math.max(widest, Math.max(font.width(other.name()), metaWidth(other)));
        }
        int metaW = metaWidth(label);
        int plateW = Math.max(140, widest + 20);
        int plateH = label.kind().isEmpty() ? 16 : 26;
        int left = cx - plateW / 2;
        int top = cy + R_OUT + 12;
        g.fill(left - 1, top - 1, left + plateW + 1, top + plateH + 1, 0xFF0F0A05);
        g.fill(left, top, left + plateW, top + plateH, 0xFF2A2013);
        g.fill(left, top, left + plateW, top + 1, Palette.DESK_LIP);
        g.drawString(font, name, cx - font.width(name) / 2, top + 4,
                entry == null ? 0xFFB79A6C : Palette.BRASS_HOT, false);
        String description = entry == null ? "" : AbilityText.description(entry.description());
        if (!description.isEmpty()) {
            int y = top + plateH + 5;
            for (var line : font.split(Component.literal(description), plateW - 8)) {
                g.drawString(font, line, cx - font.width(line) / 2, y, 0xFFB79A6C, true);
                y += 10;
            }
        }
        if (label.kind().isEmpty()) return;

        g.pose().pushPose();
        g.pose().translate(cx - metaW / 2f, top + 15, 0);
        g.pose().scale(META, META, 1f);
        int x = 0;
        if (!label.tag().isEmpty()) {
            int tagW = font.width(label.tag()) + 8;
            g.fill(x, -2, x + tagW, 9, 0xFF1C1509);
            g.fill(x, -2, x + tagW, -1, 0xFF3A2E1E);
            g.fill(x, 8, x + tagW, 9, 0xFF120D07);
            g.drawString(font, label.tag(), x + 4, 0, 0xFFC9AD7C, false);
            x += tagW + 5;
        }
        String join = label.cost().isEmpty() ? "" : "  ·  ";
        g.drawString(font, label.kind() + join, x, 0, 0xFFB79A6C, false);
        x += font.width(label.kind() + join);
        if (!label.cost().isEmpty()) {
            g.drawString(font, label.cost(), x, 0, label.costColor(), false);
            x += font.width(label.cost());
        }
        if (label.costFill() >= 0f) {
            x += 5;
            int filled = Math.round(GAUGE_W * label.costFill());
            g.fill(x, 0, x + GAUGE_W, 7, 0xFF120D07);
            g.fill(x + 1, 1, x + GAUGE_W - 1, 6, 0xFF1A1309);
            if (filled > 2) {
                g.fill(x + 1, 1, x + Math.max(2, filled - 1), 6,
                        label.short_() ? 0xFFC96A4A : label.costColor());
            }
        }
        g.pose().popPose();
    }

    public static String kindWord(boolean toggle, boolean toggledOn, int kind) {
        if (kind == com.aetherianartificer.pheno.assign.Assignable.Kind.KEYBIND.ordinal()) {
            return Component.translatable("pheno.ability.wheel.kind.trigger").getString();
        }
        return Component.translatable(toggle
                ? (toggledOn ? "pheno.ability.wheel.kind.toggle_on"
                        : "pheno.ability.wheel.kind.toggle_off")
                : "pheno.ability.wheel.kind.cast").getString();
    }

    private int slotFor(int wedge) {
        return layer * SLOTS + wedge + 1;
    }

    static boolean affordable(AbilityLoadoutS2CPayload.Entry entry) {
        return entry == null || entry.costAmount() <= 0 || entry.costHave() >= entry.costAmount();
    }

    private static float activeFraction(AbilityLoadoutS2CPayload.Entry entry, long now) {
        if (entry.activeTicks() <= 0 || entry.activeUntil() == Long.MAX_VALUE) return 1f;
        return Mth.clamp((entry.activeUntil() - now) / (float) entry.activeTicks(), 0f, 1f);
    }

    private static float readyFraction(AbilityLoadoutS2CPayload.Entry entry, long now) {
        long ready = ClientAbilityLoadout.readyAt(entry);
        if (entry == null || entry.cooldownTicks() <= 0 || ready <= now) return 1f;
        long left = ready - now;
        return Mth.clamp(1f - left / (float) entry.cooldownTicks(), 0f, 1f);
    }

    private static double wedgeCentre(int index) {
        return -Math.PI / 2 + index * (2 * Math.PI / SLOTS);
    }

    private static int wedgeAt(int dx, int dy) {
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) return -1;
        double angle = Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / SLOTS;
        while (angle < 0) angle += 2 * Math.PI;
        return (int) (angle / (2 * Math.PI / SLOTS)) % SLOTS;
    }

    public void select() {
        if (hovered < 0 || ClientAbilityLoadout.slot(slotFor(hovered)) == null) return;
        fire(slotFor(hovered));
    }

    public static void fire(int slot) {
        ClientAbilityLoadout.rememberUsed(slot);
        dispatch(slot);
        AbilityLoadoutS2CPayload.Entry entry = ClientAbilityLoadout.slot(slot);
        if (entry != null && entry.hold()) com.aetherianartificer.pheno.client.PhenoKeys.stream(slot);
        Minecraft mc = Minecraft.getInstance();
        if (!ClientSettings.isReduceMotion() && mc.player != null) {
            mc.player.playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.4f);
        }
    }

    public static void dispatch(int slot) {
        AbilityLoadoutS2CPayload.Entry entry = ClientAbilityLoadout.slot(slot);
        if (entry != null
                && entry.kind() == com.aetherianartificer.pheno.assign.Assignable.Kind.KEYBIND.ordinal()) {
            if (!ClientAbilityLoadout.isReady(entry)) return;
            if (com.aetherianartificer.pheno.client.input.SyntheticKey.press(entry.clientValue())) {
                ClientAbilityLoadout.startLocalCooldown(entry.id(), entry.cooldownTicks());
            }
            return;
        }
        ActivateAbilityC2SPayload payload = new ActivateAbilityC2SPayload(slot);
        //? if neoforge {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
        //?} else {
        /*com.aetherianartificer.pheno.PhenoNetwork.sendToServer(payload);
        *///?}
    }

    public boolean aimingAtNothing() {
        return hovered < 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (hovered >= 0 && button == 1) {
            if (minecraft != null) {
                minecraft.setScreen(new AbilityCatalogueScreen(slotFor(hovered), null));
            }
            return true;
        }
        if (button == 0) {
            select();
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        Minecraft mc = minecraft == null ? Minecraft.getInstance() : minecraft;
        mc.setScreen(null);
    }
}
