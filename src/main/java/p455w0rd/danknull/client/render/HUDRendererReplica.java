package p455w0rd.danknull.client.render;

import org.lwjgl.input.Keyboard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.client.KeyBindingsReplica;
import p455w0rd.danknull.client.gui.DankNullReplicaToolTip;
import p455w0rd.danknull.client.render.HudLayout.Bounds;
import p455w0rd.danknull.client.render.HudLayout.Position;
import p455w0rd.danknull.client.render.HudLayout.RelativePosition;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.ItemDankNullReplica;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public final class HUDRendererReplica {

    private static final ResourceLocation HOTBAR_TEXTURE = new ResourceLocation("minecraft",
            "textures/gui/widgets.png");
    private static final ResourceLocation LEGACY_TEXTURE = new ResourceLocation(DankNull.MOD_ID,
            "textures/gui/danknullscreen0.png");
    private static final int HOTBAR_SLOT_SPACING = 20;
    private static final int HOTBAR_HEIGHT = 22;
    private static final int LEGACY_WIDTH = 106;
    private static final int LEGACY_HEIGHT = 45;
    private static final int LEGACY_TOP_PADDING = 3;

    @SubscribeEvent
    public static void onPostRenderOverlay(final RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !Config.Hud.show) {
            return;
        }

        final Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null || mc.gameSettings.hideGUI || mc.player.isSpectator()) {
            return;
        }

        ItemStack dank = mc.player.getHeldItemMainhand();
        if (!(dank.getItem() instanceof ItemDankNullReplica)) {
            dank = mc.player.getHeldItemOffhand();
        }
        if (!(dank.getItem() instanceof ItemDankNullReplica)) {
            return;
        }

        final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(dank);
        if (handler == null) {
            return;
        }
        final int selected = handler.getSelected();
        if (selected < 0 || selected >= handler.getSlots() || handler.getSlotItem(selected).isEmpty()) {
            return;
        }

        final ScaledResolution resolution = event.getResolution();
        final boolean legacy = Config.Legacy.hud;
        final Position position = HudLayout.resolve(getPosition(legacy),
                resolution.getScaledWidth(), resolution.getScaledHeight(), getBounds(legacy));
        render(mc, resolution, dank, handler, legacy, position);
    }

    public static RelativePosition getPosition(final boolean legacy) {
        return new RelativePosition(Config.Hud.getX(legacy), Config.Hud.getY(legacy));
    }

    public static Bounds getBounds(final boolean legacy) {
        if (legacy) {
            return new Bounds(0, LEGACY_TOP_PADDING, LEGACY_WIDTH, LEGACY_HEIGHT);
        }

        final int halfWidth = HOTBAR_SLOT_SPACING + 11;
        return new Bounds(-halfWidth, -1, halfWidth, HOTBAR_HEIGHT);
    }

    public static void render(final Minecraft mc, final ScaledResolution resolution, final ItemStack dank,
            final DankNullReplicaHandler handler, final boolean legacy, final Position position) {
        final int selected = handler.getSelected();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        try {
            if (legacy) {
                drawLegacyHud(mc, dank, handler, selected, position.x, position.y);
            } else {
                drawHud(mc, resolution, (ItemDankNullReplica) dank.getItem(), handler, selected,
                        position.x, position.y);
            }
        } finally {
            RenderHelper.disableStandardItemLighting();
            GlStateManager.enableAlpha();
            GlStateManager.enableDepth();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void drawHud(final Minecraft mc, final ScaledResolution resolution, final ItemDankNullReplica dank,
            final DankNullReplicaHandler handler, final int selected, final int centerX, final int y) {
        final int previous = handler.getNextSelectedSlot(false, Config.Legacy.onlyCycleBlocks);
        final int next = handler.getNextSelectedSlot(true, Config.Legacy.onlyCycleBlocks);
        final boolean hasNeighbors = previous != selected;
        final int middleWidth = hasNeighbors ? HOTBAR_SLOT_SPACING * 2 : 0;
        final int x = centerX - 11 - middleWidth / 2;

        mc.getTextureManager().bindTexture(HOTBAR_TEXTURE);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 11 + middleWidth, HOTBAR_HEIGHT, 256, 256);
        Gui.drawModalRectWithCustomSizedTexture(x + 11 + middleWidth, y, 171, 0, 11, HOTBAR_HEIGHT, 256, 256);
        Gui.drawModalRectWithCustomSizedTexture(centerX - 12, y - 1, 0, 22, 24, HOTBAR_HEIGHT, 256, 256);

        if (hasNeighbors) {
            drawHudSlot(mc, dank, handler, previous, centerX - HOTBAR_SLOT_SPACING - 8, y + 3);
            drawHudSlot(mc, dank, handler, next, centerX + HOTBAR_SLOT_SPACING - 8, y + 3);
        }
        drawHudSlot(mc, dank, handler, selected, centerX - 8, y + 3);

        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        final FontRenderer font = mc.fontRenderer;
        final int availableWidth = resolution.getScaledWidth() - 4;
        final String name = fitText(font, handler.getSlotItem(selected).getDisplayName(), availableWidth);
        final int nameWidth = font.getStringWidth(name);
        final int nameX = Math.max(2, Math.min(centerX - nameWidth / 2, availableWidth + 2 - nameWidth));
        final int aboveY = y - font.FONT_HEIGHT - 4;
        final int nameY = aboveY >= 2 ? aboveY : y + HOTBAR_HEIGHT + 4;
        font.drawStringWithShadow(name, nameX, nameY, 0xFFFFFF);
    }

    private static void drawHudSlot(final Minecraft mc, final ItemDankNullReplica dank,
            final DankNullReplicaHandler handler, final int slot, final int x, final int y) {
        final ItemStack stack = handler.getSlotItem(slot);
        final int count = handler.getStackInSlot(slot).getCount();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        final boolean infinite = dank.tier.isCreative() && count > 0;
        mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, stack, x, y,
                infinite ? I18n.format("tooltip.dankVoid.value.infinite") : "");
        if (!infinite) {
            StackCountRenderer.drawStackCount(mc.fontRenderer, count, x, y);
        }
    }

    private static void drawLegacyHud(final Minecraft mc, final ItemStack dank,
            final DankNullReplicaHandler handler, final int slot, final int x, final int y) {
        final ItemDankNullReplica item = (ItemDankNullReplica) dank.getItem();
        final ItemStack selected = handler.getSlotItem(slot);
        final int count = handler.getStackInSlot(slot).getCount();

        mc.getTextureManager().bindTexture(LEGACY_TEXTURE);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 210, LEGACY_WIDTH, LEGACY_HEIGHT, 256, 256);

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y, 0.0F);
            GlStateManager.scale(0.5F, 0.5F, 1.0F);
            final FontRenderer font = mc.fontRenderer;
            drawLegacyText(font, dank.getDisplayName(), 55, 7, item.tier.getHexColor(true));
            drawLegacyText(font, I18n.format("hud.dankVoid.legacy.selectedItem", selected.getDisplayName()), 45, 18,
                    0xFFFFFF);
            final String quantity = item.tier.isCreative() && count > 0
                    ? I18n.format("hud.dankVoid.legacy.infinite")
                    : Integer.toString(count);
            drawLegacyText(font, I18n.format("hud.dankVoid.legacy.count", quantity), 45, 29, 0xFFFFFF);
            if (DankNullReplicaHandler.supportsPlacement(selected)) {
                drawLegacyText(font, DankNullReplicaToolTip.getLegacyModeText("hud.dankVoid.legacy.placement",
                        handler.getPlacementMode(selected)), 45, 40, 0xFFFFFF);
            }
            drawLegacyText(font, DankNullReplicaToolTip.getLegacyModeText("hud.dankVoid.legacy.extraction",
                    handler.getExtractionMode(selected)), 45, 50, 0xFFFFFF);
            final KeyBinding openDank = KeyBindingsReplica.OPEN_DANK;
            final String openHint = openDank.getKeyCode() == Keyboard.KEY_NONE
                    ? I18n.format("hud.dankVoid.legacy.openUnbound")
                    : I18n.format("hud.dankVoid.legacy.open", openDank.getDisplayName());
            drawLegacyText(font, openHint, 45, 61, 0xFFFFFF);
            final String oreDict = Config.Client.getOreDict().getNames(selected).isEmpty()
                    ? I18n.format("hud.dankVoid.legacy.oreDictUnavailable")
                    : I18n.format(handler.isOreDictEnabled(selected)
                            ? "hud.dankVoid.legacy.oreDictEnabled" : "hud.dankVoid.legacy.oreDictDisabled");
            drawLegacyText(font, oreDict, 45, 72, 0xFFFFFF);
        } finally {
            GlStateManager.popMatrix();
        }

        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getRenderItem().renderItemAndEffectIntoGUI(dank, x + 5, y + 25);
    }

    private static void drawLegacyText(final FontRenderer font, final String text, final int x, final int y,
            final int color) {
        font.drawStringWithShadow(fitText(font, text, LEGACY_WIDTH * 2 - x - 4), x, y, color);
    }

    private static String fitText(final FontRenderer font, final String text, final int width) {
        return font.getStringWidth(text) <= width ? text
                : font.trimStringToWidth(text, Math.max(0, width - font.getStringWidth("..."))) + "...";
    }
}
