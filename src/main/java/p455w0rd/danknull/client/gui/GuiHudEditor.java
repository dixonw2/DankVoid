package p455w0rd.danknull.client.gui;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import p455w0rd.danknull.client.render.HUDRendererReplica;
import p455w0rd.danknull.client.render.HudLayout;
import p455w0rd.danknull.client.render.HudLayout.Bounds;
import p455w0rd.danknull.client.render.HudLayout.Position;
import p455w0rd.danknull.client.render.HudLayout.RelativePosition;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.DankItems;
import p455w0rd.danknull.items.ItemDankNullReplica;

public final class GuiHudEditor extends GuiScreen {
    private final GuiScreen parent;
    private final ItemStack previewDank = new ItemStack(DankItems.EMERALD_REPLICA);
    private final DankNullReplicaHandler previewHandler = ItemDankNullReplica.getHandler(this.previewDank);
    private RelativePosition position;
    private boolean dragging;
    private int dragOffsetX;
    private int dragOffsetY;

    public GuiHudEditor(final GuiScreen parent) {
        this.parent = parent;
        this.previewHandler.setStackInSlot(0, new ItemStack(Blocks.COBBLESTONE, 64000));
        this.previewHandler.setStackInSlot(1, new ItemStack(Blocks.ORANGE_GLAZED_TERRACOTTA, 1250000));
        this.previewHandler.setStackInSlot(2, new ItemStack(Blocks.DIRT, 999));
        this.previewHandler.setSelected(1);
    }

    @Override
    public void initGui() {
        finishDrag();
        position = HUDRendererReplica.getPosition(Config.Legacy.hud);
        buttonList.clear();
        buttonList.add(new GuiButton(0, width / 2 - 152, 36, 100, 20,
                getLayoutLabel()));
        buttonList.add(new GuiButton(1, width / 2 - 50, 36, 100, 20,
                I18n.format("config.dankVoid.hud.editor.reset")));
        buttonList.add(new GuiButton(2, width / 2 + 52, 36, 100, 20,
                I18n.format("gui.done")));
    }

    private Bounds bounds() {
        return HUDRendererReplica.getBounds(Config.Legacy.hud);
    }

    private String getLayoutLabel() {
        final String layout = I18n.format(Config.Legacy.hud
                ? "config.dankVoid.hud.editor.layout.legacy"
                : "config.dankVoid.hud.editor.layout.new");
        return I18n.format("config.dankVoid.hud.editor.layout", layout);
    }

    private Position anchor(final Bounds bounds) {
        return HudLayout.resolve(position, width, height, bounds);
    }

    @Override
    public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
        drawDefaultBackground();
        final Bounds bounds = bounds();
        if (dragging) {
            moveTo(mouseX, mouseY, bounds);
        }
        final Position anchor = anchor(bounds);
        HUDRendererReplica.render(mc, new ScaledResolution(mc), previewDank, previewHandler, Config.Legacy.hud, anchor);

        drawCenteredString(fontRenderer, I18n.format("config.dankVoid.hud.editor.title"), width / 2, 8, 0xFFFFFF);
        drawCenteredString(fontRenderer, I18n.format("config.dankVoid.hud.editor.help"), width / 2, 22, 0xCCCCCC);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws IOException {
        for (final GuiButton control : buttonList) {
            if (button == 0 && control.mousePressed(mc, mouseX, mouseY)) {
                super.mouseClicked(mouseX, mouseY, button);
                return;
            }
        }
        if (button == 0) {
            final Bounds bounds = bounds();
            final Position anchor = anchor(bounds);
            if (bounds.contains(mouseX, mouseY, anchor)) {
                dragging = true;
                dragOffsetX = mouseX - anchor.x;
                dragOffsetY = mouseY - anchor.y;
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private void moveTo(final int mouseX, final int mouseY, final Bounds bounds) {
        final Position anchor = HudLayout.clamp(mouseX - dragOffsetX, mouseY - dragOffsetY,
                width, height, bounds);
        position = HudLayout.relative(anchor, width, height, bounds, position);
    }

    @Override
    protected void mouseReleased(final int mouseX, final int mouseY, final int button) {
        if (dragging && button == 0) {
            moveTo(mouseX, mouseY, bounds());
            finishDrag();
        }
        super.mouseReleased(mouseX, mouseY, button);
    }

    private void finishDrag() {
        if (dragging) {
            Config.Hud.setPosition(Config.Legacy.hud, position.x, position.y);
            dragging = false;
        }
    }

    @Override
    protected void actionPerformed(final GuiButton button) {
        finishDrag();
        if (button.id == 0) {
            final boolean legacy = !Config.Legacy.hud;
            Config.Legacy.setHud(legacy);
            position = HUDRendererReplica.getPosition(legacy);
            button.displayString = getLayoutLabel();
        } else if (button.id == 1) {
            final boolean legacy = Config.Legacy.hud;
            position = new RelativePosition(legacy ? 1D : Config.Hud.DEFAULT_MODERN_X, 1D);
            Config.Hud.setPosition(legacy, position.x, position.y);
        } else if (button.id == 2) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(final char character, final int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            finishDrag();
            mc.displayGuiScreen(parent);
        } else {
            super.keyTyped(character, keyCode);
        }
    }

    @Override
    public void onGuiClosed() {
        finishDrag();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
