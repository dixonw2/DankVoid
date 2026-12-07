package p455w0rd.danknull.client.gui;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import p455w0rd.danknull.client.KeyBindingsReplica;
import p455w0rd.danknull.client.render.StackCountRenderer;
import p455w0rd.danknull.container.ContainerDankNullReplica;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.core.integration.ChiselReplica;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.inventory.DankNullReplicaHandler.ItemMode;
import p455w0rd.danknull.inventory.DankNullReplicaHandler.SortMode;
import p455w0rd.danknull.inventory.slot.SlotDankNullReplica;
import p455w0rd.danknull.items.DankNullTier;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.network.PacketDankActionReplica;
import p455w0rd.danknull.network.PacketDankActionReplica.Action;
import p455w0rd.danknull.network.PacketHandler;
import yalter.mousetweaks.api.IMTModGuiContainer2;

@SideOnly(Side.CLIENT)
public class GuiDankNullReplica extends GuiContainer
        implements IMTModGuiContainer2 {

    private static final int ITEM_SIZE = 16;
    private static final float GHOST_GRAY = 139.0F / 255.0F;
    private static final FloatBuffer GHOST_BLEND = BufferUtils.createFloatBuffer(4);

    static {
        GHOST_BLEND.put(GHOST_GRAY).put(GHOST_GRAY).put(GHOST_GRAY).put(0.65F);
        GHOST_BLEND.flip();
    }

    private final DankNullTier tier;
    private final Set<Integer> consumedMouseButtons = new HashSet<>();
    private ItemStack dankTooltipStack = ItemStack.EMPTY;
    private Framebuffer ghostIcon;
    private int ghostIconSize;
    private boolean autoSortPaused;
    private boolean inventoryMoveHeld;
    private long wheelAutoSortResumeTime;
    private int reorderSource = -1;
    private int reorderPreviewSlot = -1;
    private Slot reorderDestination;

    // pulled from ContainerDankNullReplica; see about where to put these to reduce
    // duplication
    private static final int MOUSE_LEFT_CLICK = 0;
    private static final int MOUSE_RIGHT_CLICK = 1;

    @Nullable
    private EnumHand openingHand;

    public GuiDankNullReplica(final ContainerDankNullReplica container,
            final DankNullTier tier) {
        super(container);
        this.tier = tier;
        this.xSize = 210;
        this.ySize = tier.getGuiHeight();
        final Minecraft mc = Minecraft.getMinecraft();
        final int slot = container.getInventorySlot();
        if (mc.currentScreen == null) {
            if (slot == ItemDankNullReplica.OFFHAND_SLOT) {
                this.openingHand = EnumHand.OFF_HAND;
            } else if (mc.player != null && slot == mc.player.inventory.currentItem) {
                this.openingHand = EnumHand.MAIN_HAND;
            }
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        this.ghostIconSize = ITEM_SIZE * new ScaledResolution(this.mc).getScaleFactor();
        if (this.openingHand != null) {
            this.mc.getItemRenderer().resetEquippedProgress(this.openingHand);
            this.openingHand = null;
        }
    }

    @Override
    public void updateScreen() {
        if (this.inventorySlots.canInteractWith(this.mc.player)) {
            this.updateAutoSortPause();
            super.updateScreen();
        } else {
            this.mc.player.closeScreen();
        }
    }

    @Override
    public void onGuiClosed() {
        if (this.ghostIcon != null) {
            final int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
            this.ghostIcon.deleteFramebuffer();
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previousFramebuffer);
            this.ghostIcon = null;
        }
        super.onGuiClosed();
    }

    @Override
    protected void drawGuiContainerForegroundLayer(final int mouseX, final int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableBlend();

        final int rows = this.tier.getNumRows();
        final int inventoryLabelY = rows * 20 + 18 + rows - 1;
        final String title = Config.Legacy.formatDisplayName(I18n.format("gui.dankVoid.title"));
        final String invTitle = I18n.format("container.inventory");

        this.mc.fontRenderer.drawString(title, 7, 6, this.tier.getHexColor(true), true);
        this.mc.fontRenderer.drawString(invTitle, 7, inventoryLabelY, 0xFFFFFF);
        this.drawSelectedSlotBorder();

        GlStateManager.enableBlend();
        GlStateManager.enableLighting();
    }

    private void drawSelectedSlotBorder() {
        final ContainerDankNullReplica container = (ContainerDankNullReplica) this.inventorySlots;
        final DankNullReplicaHandler handler = container.getHandler();
        final int selected = handler.getSelected();
        if (selected < 0 || selected >= handler.getSlots() || selected == this.reorderSource) {
            return;
        }

        if (handler.getSlotItem(selected).isEmpty()) {
            return;
        }

        final Slot slot = container
                .getSlot(getReorderedSlotIndex(selected, this.reorderSource, this.reorderPreviewSlot));
        final int color = this.tier == DankNullTier.REDSTONE || this.tier == DankNullTier.EMERALD
                ? 0xFFFFFF00
                : 0xBBFF0000;
        this.drawSlotBorder(slot.xPos, slot.yPos, color);
    }

    private void drawSlotBorder(final int x, final int y, final int color) {
        this.drawHorizontalLine(x - 1, x + 16, y - 1, color);
        this.drawHorizontalLine(x - 1, x + 16, y + 16, color);
        this.drawVerticalLine(x - 1, y - 1, y + 16, color);
        this.drawVerticalLine(x + 16, y - 1, y + 16, color);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(
            final float partialTicks, final int mouseX, final int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(this.tier.getGuiBackground());
        this.drawTexturedModalRect(
                this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
    }

    @Override
    public void drawScreen(final int mouseX, final int mouseY,
            final float partialTicks) {
        this.drawDefaultBackground();
        final int previewSlot = this.getReorderPreviewSlot(mouseX, mouseY);
        this.reorderPreviewSlot = previewSlot;
        try {
            super.drawScreen(mouseX, mouseY, partialTicks);
        } finally {
            this.reorderPreviewSlot = -1;
        }
        if (previewSlot >= 0) {
            this.drawReorderPreview(mouseX, mouseY, previewSlot);
        } else {
            this.renderHoveredToolTip(mouseX, mouseY);
        }
    }

    @Override
    public boolean isMouseOverSlot(final Slot slot, final int mouseX, final int mouseY) {
        if (this.reorderPreviewSlot >= 0) {
            return slot.slotNumber == this.reorderPreviewSlot;
        }
        return super.isMouseOverSlot(slot, mouseX, mouseY);
    }

    private int getReorderPreviewSlot(final int mouseX, final int mouseY) {
        if (this.reorderSource < 0) {
            return -1;
        }
        final Slot destination = this.reorderDestination == null
                ? this.getReorderSlotAtPosition(mouseX, mouseY)
                : this.reorderDestination;
        if (destination == null) {
            return this.reorderSource;
        }

        final DankNullReplicaHandler handler = ((SlotDankNullReplica) destination).getItemHandler();
        int target = destination.getSlotIndex();
        while (target > this.reorderSource && handler.getSlotItem(target).isEmpty()) {
            target--;
        }
        return target;
    }

    private void drawReorderPreview(final int mouseX, final int mouseY, final int previewSlot) {
        final SlotDankNullReplica source = (SlotDankNullReplica) this.inventorySlots.getSlot(this.reorderSource);
        final DankNullReplicaHandler handler = source.getItemHandler();
        final ItemStack stack = handler.getSlotItem(this.reorderSource);
        if (stack.isEmpty()) {
            return;
        }

        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        final Slot destination = this.inventorySlots.getSlot(previewSlot);
        final int x = this.guiLeft + destination.xPos;
        final int y = this.guiTop + destination.yPos;
        this.drawSlotBorder(x, y, previewSlot == this.reorderSource ? 0x809398A0 : 0xFFFFDA75);

        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.drawDankStack(stack, source.getStack().isEmpty(), mouseX - ITEM_SIZE / 2, mouseY - ITEM_SIZE / 2,
                200.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableAlpha();
    }

    private static int getReorderedSlotIndex(final int slot, final int source, final int destination) {
        if (source < 0 || destination < 0) {
            return slot;
        }
        if (slot == source) {
            return destination;
        }
        if (slot > source && slot <= destination) {
            return slot - 1;
        }
        if (slot < source && slot >= destination) {
            return slot + 1;
        }
        return slot;
    }

    @Override
    public void drawSlot(final Slot slot) {
        if (!(slot instanceof SlotDankNullReplica)) {
            super.drawSlot(slot);
            return;
        }
        // Reverse the mapping to find which stack to draw at this position.
        final int stackIndex = getReorderedSlotIndex(slot.getSlotIndex(), this.reorderPreviewSlot, this.reorderSource);
        if (stackIndex == this.reorderSource) {
            return;
        }

        final DankNullReplicaHandler handler = ((SlotDankNullReplica) slot).getItemHandler();
        ItemStack stack = handler.getStackInSlot(stackIndex);
        if (slot == this.clickedSlot && !this.draggedStack.isEmpty()) {
            if (!this.isRightMouseClick) {
                return;
            }
            stack = stack.copy();
            stack.setCount(stack.getCount() / 2);
        }

        final boolean ghost = stack.isEmpty();
        if (ghost) {
            stack = handler.getGhostStack(stackIndex);
            if (stack.isEmpty()) {
                return;
            }
        }

        this.drawDankStack(stack, ghost, slot.xPos, slot.yPos, 100.0F);
    }

    private void drawDankStack(final ItemStack stack, final boolean ghost, final int x, final int y,
            final float zLevel) {
        this.itemRender.zLevel = zLevel;
        GlStateManager.enableDepth();
        if (ghost) {
            this.drawGhostIcon(stack, x, y);
        } else {
            this.itemRender.renderItemAndEffectIntoGUI(this.mc.player, stack, x, y);
            // prevent vanilla quantity rendering
            this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, stack, x, y, "");
            StackCountRenderer.drawStackCount(this.fontRenderer, stack.getCount(), x, y);
        }
        this.itemRender.zLevel = 0.0F;
    }

    private void drawGhostIcon(final ItemStack stack, final int x, final int y) {
        if (!OpenGlHelper.isFramebufferEnabled()) {
            this.itemRender.renderItemAndEffectIntoGUI(this.mc.player, stack, x, y);
            StackCountRenderer.drawStackCount(this.fontRenderer, 0, x, y);
            return;
        }

        final int previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        GL11.glPushAttrib(GL11.GL_VIEWPORT_BIT | GL11.GL_SCISSOR_BIT);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        try {
            if (this.ghostIcon == null) {
                this.ghostIcon = new Framebuffer(this.ghostIconSize, this.ghostIconSize, true);
                this.ghostIcon.setFramebufferColor(0.0F, 0.0F, 0.0F, 0.0F);
            } else if (this.ghostIcon.framebufferWidth != this.ghostIconSize) {
                this.ghostIcon.createBindFramebuffer(this.ghostIconSize, this.ghostIconSize);
            }

            this.ghostIcon.framebufferClear();
            this.ghostIcon.bindFramebuffer(false);

            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            GlStateManager.ortho(0, ITEM_SIZE, ITEM_SIZE, 0, -1000, 1000);
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.pushMatrix();
            GlStateManager.loadIdentity();
            try {
                this.itemRender.renderItemAndEffectIntoGUI(this.mc.player, stack, 0, 0);
            } finally {
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(GL11.GL_PROJECTION);
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            }
        } finally {
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previousFramebuffer);
            GL11.glPopAttrib();
        }

        this.drawGhostTexture(x, y);
    }

    private void drawGhostTexture(final int x, final int y) {
        final int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        this.ghostIcon.bindFramebufferTexture();
        GlStateManager.enableAlpha();
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
        try {
            // Blend the icon's RGB toward gray while preserving its texture alpha.
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
            GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, GHOST_BLEND);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL13.GL_INTERPOLATE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL11.GL_TEXTURE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_RGB, GL13.GL_CONSTANT);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE2_RGB, GL13.GL_CONSTANT);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND1_RGB, GL11.GL_SRC_COLOR);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND2_RGB, GL11.GL_SRC_ALPHA);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_RGB_SCALE, 1);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_ALPHA, GL11.GL_REPLACE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL11.GL_TEXTURE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_ALPHA_SCALE, 1);

            final float z = this.itemRender.zLevel + 150.0F;
            final Tessellator tessellator = Tessellator.getInstance();
            final BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buffer.pos(x, y + ITEM_SIZE, z).tex(0, 0).endVertex();
            buffer.pos(x + ITEM_SIZE, y + ITEM_SIZE, z).tex(1, 0).endVertex();
            buffer.pos(x + ITEM_SIZE, y, z).tex(1, 1).endVertex();
            buffer.pos(x, y, z).tex(0, 1).endVertex();
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
            GlStateManager.bindTexture(previousTexture);
            GlStateManager.disableAlpha();
        }
    }

    @Override
    protected void renderHoveredToolTip(final int mouseX, final int mouseY) {
        final Slot slot = this.getSlotUnderMouse();
        if (slot instanceof SlotDankNullReplica && this.mc.player.inventory.getItemStack().isEmpty()) {
            final ItemStack ghost = ((SlotDankNullReplica) slot).getItemHandler().getGhostStack(slot.getSlotIndex());
            if (!ghost.isEmpty()) {
                this.renderToolTip(ghost, mouseX, mouseY);
                return;
            }
        }

        super.renderHoveredToolTip(mouseX, mouseY);
    }

    // default click to slot 0 if the cursor is in the dank inventory
    // used for clicking to insert an item but the cursor is between slots
    @Override
    public Slot getSlotAtPosition(final int mouseX, final int mouseY) {
        final Slot slot = super.getSlotAtPosition(mouseX, mouseY);
        if (slot != null || this.mc.player.inventory.getItemStack().isEmpty()) {
            return slot;
        }

        return this.isInDankArea(mouseX, mouseY) ? this.inventorySlots.getSlot(0) : null;
    }

    public boolean isMouseInDankArea() {
        final int mouseX = Mouse.getX() * this.width / this.mc.displayWidth;
        final int mouseY = this.height - Mouse.getY() * this.height / this.mc.displayHeight - 1;
        return this.isInDankArea(mouseX, mouseY);
    }

    private boolean isInDankArea(final int mouseX, final int mouseY) {
        final Slot first = this.inventorySlots.getSlot(0);
        final Slot last = this.inventorySlots.getSlot(this.tier.getNumSlots() - 1);
        return this.isPointInRegion(first.xPos, first.yPos, last.xPos - first.xPos + ITEM_SIZE,
                last.yPos - first.yPos + ITEM_SIZE, mouseX, mouseY);
    }

    @Nullable
    private Slot getReorderSlotAtPosition(final int mouseX, final int mouseY) {
        final Slot hovered = super.getSlotAtPosition(mouseX, mouseY);
        if (hovered != null) {
            return hovered instanceof SlotDankNullReplica ? hovered : null;
        }

        if (!this.isInDankArea(mouseX, mouseY)) {
            return null;
        }

        final Slot first = this.inventorySlots.getSlot(0);
        final Slot last = this.inventorySlots.getSlot(this.tier.getNumSlots() - 1);
        final int spacing = this.inventorySlots.getSlot(1).xPos - first.xPos;
        final int columns = (last.xPos - first.xPos) / spacing + 1;
        final int x = mouseX - this.guiLeft - first.xPos;
        final int y = mouseY - this.guiTop - first.yPos;
        final int column = x / spacing;
        int row = y / spacing;

        // In a gap, use the adjacent slot on the source side of the gap.
        if (y % spacing >= ITEM_SIZE && row < this.reorderSource / columns) {
            row++;
        }
        final int slot = row * columns + column;
        final boolean betweenColumns = x % spacing >= ITEM_SIZE && column < columns - 1;
        return this.inventorySlots.getSlot(betweenColumns && slot < this.reorderSource ? slot + 1 : slot);
    }

    private void sendDankAction(final PacketDankActionReplica packet) {
        PacketHandler.sendToServer(packet);
        this.mc.getSoundHandler().playSound(
                PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private boolean handleSortShortcut(final int keyCode, final boolean repeated) {
        if (!KeyBindingsReplica.SORT.isActiveAndMatches(keyCode)
                || !this.mc.player.inventory.getItemStack().isEmpty()) {
            return false;
        }

        if (!repeated && !KeyBindingsReplica.isSelectionHeld() && !KeyBindingsReplica.isExtractionHeld()
                && !KeyBindingsReplica.isPlacementHeld() && !KeyBindingsReplica.isOreDictHeld()) {
            final Action action = KeyBindingsReplica.isSorttActionHeld() ? Action.TOGGLE_AUTO_SORT : Action.SORT;
            this.sendDankAction(new PacketDankActionReplica(this.inventorySlots.windowId, action));
        }
        return true;
    }

    private void updateAutoSortPause() {
        final boolean paused = isShiftKeyDown() || this.inventoryMoveHeld
                || Minecraft.getSystemTime() < this.wheelAutoSortResumeTime;
        if (this.autoSortPaused != paused) {
            this.autoSortPaused = paused;
            PacketHandler.sendToServer(PacketDankActionReplica.setAutoSortPaused(this.inventorySlots.windowId, paused));
        }
    }

    public void setInventoryMoveHeld(final boolean held) {
        this.inventoryMoveHeld = held;
        this.updateAutoSortPause();
    }

    public boolean canUseInventoryMove(final Slot slot, final int keyCode) {
        if (this.isReordering()
                || !this.mc.player.inventory.getItemStack().isEmpty()
                || KeyBindingsReplica.SORT.isActiveAndMatches(keyCode)) {
            return false;
        }

        return keyCode >= 0 || !this.handleDankActionClick(slot, keyCode + 100, true);
    }

    public boolean isReordering() {
        return this.reorderSource >= 0 || this.reorderDestination != null;
    }

    @Override
    public void handleKeyboardInput() throws IOException {
        this.updateAutoSortPause();
        super.handleKeyboardInput();
    }

    @Override
    public void handleMouseInput() throws IOException {
        this.updateAutoSortPause();
        super.handleMouseInput();
    }

    @Nullable
    public Slot getWheelSlot() {
        final int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        final int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        return super.getSlotAtPosition(mouseX, mouseY);
    }

    public void updateWheelAutoSortPause(final boolean overDankSlot) {
        this.wheelAutoSortResumeTime = overDankSlot
                ? Minecraft.getSystemTime() + Config.Integration.MouseTweaks.mouseTweaksAutoSortDelayMillis
                : 0;
        this.updateAutoSortPause();
    }

    @Override
    protected void keyTyped(final char typedChar, final int keyCode) throws IOException {
        if (!this.handleSortShortcut(keyCode, Keyboard.isRepeatEvent())) {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    protected void mouseClicked(final int mouseX, final int mouseY, final int mouseButton) throws IOException {
        if (this.reorderDestination != null || (this.reorderSource >= 0 && mouseButton == MOUSE_RIGHT_CLICK)
                || this.handleSortShortcut(mouseButton - 100, false)
                || this.handleDankActionClick(super.getSlotAtPosition(mouseX, mouseY), mouseButton, false)) {
            this.consumedMouseButtons.add(mouseButton);
            this.doubleClick = false;
            return;
        }

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private boolean handleDankActionClick(final Slot slot, final int mouseButton, final boolean simulate) {
        final boolean leftClick = mouseButton == MOUSE_LEFT_CLICK;
        if (!(slot instanceof SlotDankNullReplica) || (!leftClick && mouseButton != MOUSE_RIGHT_CLICK)
                || !this.mc.player.inventory.getItemStack().isEmpty()) {
            return false;
        }

        final boolean sortMode = KeyBindingsReplica.isSorttActionHeld();
        final boolean selection = KeyBindingsReplica.isSelectionHeld();
        final boolean extraction = KeyBindingsReplica.isExtractionHeld();
        final boolean placement = KeyBindingsReplica.isPlacementHeld();
        final boolean oreDict = KeyBindingsReplica.isOreDictHeld();
        final DankNullReplicaHandler handler = ((SlotDankNullReplica) slot).getItemHandler();
        final boolean reorder = leftClick && handler.getSortMode() == SortMode.MANUAL
                && KeyBindingsReplica.isReorderHeld();
        final boolean deleteSlot = leftClick && handler.tier.isCreative() && KeyBindingsReplica.isDeleteSlotHeld();
        final int actions = (sortMode ? 1 : 0) + (selection ? 1 : 0) + (extraction ? 1 : 0)
                + (placement ? 1 : 0) + (oreDict ? 1 : 0) + (reorder ? 1 : 0) + (deleteSlot ? 1 : 0);
        if (actions != 1) {
            return actions > 1;
        }

        final int slotIndex = slot.getSlotIndex();
        final ItemStack slotItem = handler.getSlotItem(slotIndex);
        if (!sortMode && (slotItem.isEmpty() || selection && !leftClick
                || deleteSlot && handler.getStackInSlot(slotIndex).isEmpty())) {
            return false;
        }
        if (simulate) {
            return true;
        }
        if (reorder) {
            this.reorderSource = slotIndex;
            return true;
        }

        if ((selection && handler.getSelected() == slotIndex)
                || (placement && !DankNullReplicaHandler.supportsPlacement(slotItem))
                || (oreDict && (!leftClick || Config.Client.getOreDict().getNames(slotItem).isEmpty()))) {
            return true;
        }

        final Action action = sortMode ? Action.CYCLE_SORT_MODE
                : deleteSlot ? Action.DELETE_CREATIVE_SLOT
                        : selection ? Action.SELECT_SLOT
                                : extraction ? Action.CYCLE_EXTRACTION_MODE
                                        : oreDict ? Action.TOGGLE_ORE_DICT : Action.CYCLE_PLACEMENT_MODE;
        this.sendDankAction(new PacketDankActionReplica(this.inventorySlots.windowId, action, slotIndex, leftClick));
        return true;
    }

    @Override
    public void mouseReleased(final int mouseX, final int mouseY, final int mouseButton) {
        if (this.consumedMouseButtons.remove(mouseButton)
                || (this.reorderSource >= 0 && mouseButton == MOUSE_RIGHT_CLICK)) {
            if (mouseButton == MOUSE_LEFT_CLICK && this.reorderSource >= 0 && this.reorderDestination == null) {
                final Slot destination = this.getReorderSlotAtPosition(mouseX, mouseY);
                if (destination != null && destination.getSlotIndex() != this.reorderSource) {
                    this.reorderDestination = destination;
                    this.sendDankAction(PacketDankActionReplica.moveManualSlot(
                            this.inventorySlots.windowId, this.reorderSource, destination.getSlotIndex()));
                } else {
                    this.reorderSource = -1;
                }
            }
            return;
        }

        final Slot slot = this.getSlotUnderMouse();

        if (mouseButton == MOUSE_LEFT_CLICK && this.doubleClick && isShiftKeyDown()
                && !this.mc.player.inventory.getItemStack().isEmpty() && slot instanceof SlotDankNullReplica
                && slot.getHasStack()) {
            this.doubleClick = false;
            this.dragSplitting = false;
            this.dragSplittingSlots.clear();
            this.ignoreMouseUp = false;

            PacketHandler.sendToServer(new PacketDankActionReplica(
                    this.inventorySlots.windowId, Action.QUICK_MOVE_MATCHING, slot.getSlotIndex(), false));
            return;
        }

        super.mouseReleased(mouseX, mouseY, mouseButton);
    }

    public void finishManualMove() {
        if (this.reorderDestination != null) {
            this.reorderSource = -1;
            this.reorderDestination = null;
        }
    }

    // #region ToolTips
    private static final String UNBOUND_LOCALE_KEY = "tooltip.dankVoid.value.unbound";

    // TODO: Refactor this. Kinda weird, had that issue with tooltipIndex++ not
    // working with the selection stuff (or maybe sort?) etc
    @Override
    protected void renderToolTip(final ItemStack stack, final int mouseX, final int mouseY) {
        if (stack.isEmpty()) {
            return;
        }

        final Slot slot = this.getSlotUnderMouse();
        if (!(slot instanceof SlotDankNullReplica)) {
            super.renderToolTip(stack, mouseX, mouseY);
            return;
        }

        int tooltipIndex = 1;
        final List<String> tooltip = this.getItemToolTip(stack);
        final boolean legacy = Config.Legacy.toolTips;

        final TextFormatting tierColor = this.tier.getColor();
        final TextFormatting configuredHeaderColor = Config.ToolTips.Formatting.headerColor;
        final TextFormatting configuredHintColor = Config.ToolTips.Formatting.hintColor;
        final TextFormatting configuredValueColor = Config.ToolTips.Formatting.valueColor;
        final TextFormatting headerColor = configuredHeaderColor == null ? tierColor : configuredHeaderColor;
        final TextFormatting hintColor = configuredHintColor == null ? tierColor : configuredHintColor;
        final TextFormatting valColor = configuredValueColor == null ? tierColor : configuredValueColor;

        if (Loader.isModLoaded("chisel")) {
            final String variant = ChiselReplica.getVariantName(stack);
            for (int i = tooltipIndex; !variant.isEmpty() && i < tooltip.size(); i++) {
                if (variant.equals(TextFormatting.getTextWithoutFormattingCodes(tooltip.get(i)))) {
                    tooltip.remove(i);
                    if (legacy) {
                        tooltip.add(tooltipIndex++, I18n.format("tooltip.dankVoid.misc.chisel.variant",
                                TextFormatting.GRAY.toString() + TextFormatting.ITALIC + variant));
                    } else {
                        final String value = DankNullReplicaToolTip.formatHintValue(variant, valColor, hintColor);
                        tooltip.add(tooltipIndex++, DankNullReplicaToolTip.formatHintText(
                                I18n.format("tooltip.dankVoid.misc.chisel.variant", value), hintColor));
                    }
                    break;
                }
            }
        }

        final int count = stack.getCount();
        final boolean ghost = !slot.getHasStack();
        if (!ghost) {
            if (legacy && count >= 10000) {
                final String value = this.tier.isCreative()
                        ? I18n.format("tooltip.dankVoid.value.infinite")
                        : Integer.toString(count);
                tooltip.add(1, TextFormatting.GRAY.toString() + TextFormatting.ITALIC
                        + I18n.format("tooltip.dankVoid.misc.count", value));
                tooltipIndex++;
            } else if (!legacy && count >= Config.ToolTips.Visibility.Count.threshold
                    && DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Count.visibility)) {
                tooltip.add(tooltipIndex++, DankNullReplicaToolTip.formatCount(count, tierColor));
            }
        }

        if (ghost) {
            final TextFormatting nameColor = Config.ToolTips.Formatting.Ghost.nameColor;
            final String name = TextFormatting.getTextWithoutFormattingCodes(tooltip.get(0));
            tooltip.set(0, (nameColor == null ? tierColor : nameColor) + Config.ToolTips.Formatting.Ghost.nameStyle
                    + name);

            if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Ghost.delete)) {
                final TextFormatting color = Config.ToolTips.Formatting.Ghost.deleteColor;
                tooltip.add(tooltipIndex++, (color == null ? tierColor : color)
                        + Config.ToolTips.Formatting.Ghost.deleteStyle
                        + I18n.format("tooltip.dankVoid.misc.ghost.delete"));
            }
        } else if (this.tier.isCreative()
                && DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Misc.deleteCreativeSlot,
                        KeyBindingsReplica.isDeleteSlotHeld())) {
            final KeyBinding binding = KeyBindingsReplica.DELETE_SLOT;
            final String shortcut = isBound(binding)
                    ? I18n.format("tooltip.dankVoid.hint.changeMode.plusClick", binding.getDisplayName())
                    : I18n.format(UNBOUND_LOCALE_KEY);
            final String key = "tooltip.dankVoid.hint.deleteCreativeSlot";
            tooltip.add(tooltipIndex++, legacy ? getLegacyHint(key, shortcut)
                    : DankNullReplicaToolTip.formatHintText(I18n.format(key,
                            DankNullReplicaToolTip.formatHintValue(shortcut, valColor, hintColor)), hintColor));
        }

        final SlotDankNullReplica dankSlot = (SlotDankNullReplica) slot;
        final List<String> oreNames = Config.Client.getOreDict().getNames(stack);
        final List<String> oreDictTips = this.getOreDictToolTips(oreNames,
                dankSlot.getItemHandler().isOreDictEnabled(stack), headerColor, hintColor, valColor);
        final String oreDictKeybind = getOreDictKeybindToolTip(oreNames, hintColor, valColor);
        tooltip.addAll(tooltipIndex, legacy ? this.getLegacyToolTips(stack, dankSlot, oreDictTips, oreDictKeybind)
                : this.getDetailedToolTips(stack, dankSlot, headerColor, hintColor, valColor, oreDictTips,
                        oreDictKeybind));

        final FontRenderer font = stack.getItem().getFontRenderer(stack);
        this.dankTooltipStack = stack;
        try {
            GuiUtils.drawHoveringText(stack, tooltip, mouseX, mouseY, this.width, this.height, -1,
                    font == null ? this.fontRenderer : font);
        } finally {
            this.dankTooltipStack = ItemStack.EMPTY;
        }
    }

    void applyTierTooltipBorder(final RenderTooltipEvent.Color event) {
        if (!this.dankTooltipStack.isEmpty() && event.getStack() == this.dankTooltipStack) {
            event.setBorderStart(this.tier.getHexColor(true));
            event.setBorderEnd(this.tier.getHexColor(false));
        }
    }

    private List<String> getLegacyToolTips(final ItemStack stack, final SlotDankNullReplica slot,
            final List<String> oreDictTips, @Nullable final String oreDictKeybind) {
        final DankNullReplicaHandler handler = slot.getItemHandler();
        final boolean placeable = DankNullReplicaHandler.supportsPlacement(stack);
        final KeyBinding sortAction = KeyBindingsReplica.SORT_ACTION;
        final List<String> tips = new ArrayList<>();
        if (placeable) {
            tips.add(DankNullReplicaToolTip.getLegacyModeText("tooltip.dankVoid.legacy.placement",
                    handler.getPlacementMode(stack)));
        }
        tips.addAll(oreDictTips);
        tips.add(DankNullReplicaToolTip.getLegacyModeText("tooltip.dankVoid.legacy.extraction",
                handler.getExtractionMode(stack)));
        tips.add(I18n.format("tooltip.dankVoid.legacy.autoSort", getToggleState(handler.getAutoSort())));
        tips.add(I18n.format("tooltip.dankVoid.header.sortMode",
                I18n.format(handler.getSortMode().getTranslationKey())));
        if (oreDictKeybind != null) {
            tips.add(oreDictKeybind);
        }
        if (placeable) {
            tips.add(getLegacyHint("tooltip.dankVoid.legacy.hint.placement", KeyBindingsReplica.PLACEMENT));
        }
        if (handler.getSelected() != slot.getSlotIndex()) {
            tips.add(getLegacyHint("tooltip.dankVoid.legacy.hint.select", KeyBindingsReplica.SELECTION));
        }
        tips.add(getLegacyHint("tooltip.dankVoid.legacy.hint.extraction", KeyBindingsReplica.EXTRACTION));
        if (handler.getSortMode() == SortMode.MANUAL) {
            tips.add(getLegacyHint("tooltip.dankVoid.legacy.hint.reorder",
                    getReorderShortcut("tooltip.dankVoid.legacy.hint.plusKeys")));
        }
        tips.add(getLegacyHint("tooltip.dankVoid.legacy.hint.sortMode", sortAction));
        tips.add(getLegacyHint("tooltip.dankVoid.legacy.hint.autoSort",
                getAutoSortShortcut(sortAction, KeyBindingsReplica.SORT, "tooltip.dankVoid.legacy.hint.plusKeys")));
        return tips;
    }

    private static String getLegacyHint(final String key, final KeyBinding binding) {
        final String shortcut = isBound(binding)
                ? I18n.format("tooltip.dankVoid.legacy.hint.plusClick", binding.getDisplayName())
                : I18n.format(UNBOUND_LOCALE_KEY);
        return getLegacyHint(key, shortcut);
    }

    private static String getLegacyHint(final String key, final String shortcut) {
        return TextFormatting.GRAY.toString() + TextFormatting.ITALIC + "  " + I18n.format(key, shortcut);
    }

    private List<String> getDetailedToolTips(final ItemStack stack, final SlotDankNullReplica slot,
            final TextFormatting headerColor, final TextFormatting hintColor, final TextFormatting varColor,
            final List<String> oreDictTips, @Nullable final String oreDictKeybind) {
        final DankNullReplicaHandler handler = slot.getItemHandler();
        final List<String> tips = new ArrayList<>();
        tips.addAll(this.getSortToolTips(headerColor, hintColor, varColor));
        tips.addAll(this.getExtractionToolTips(handler.getExtractionMode(stack), headerColor, hintColor, varColor));
        if (DankNullReplicaHandler.supportsPlacement(stack)) {
            tips.addAll(this.getPlacementToolTips(handler.getPlacementMode(stack), headerColor, hintColor, varColor));
        }
        tips.addAll(oreDictTips);
        if (oreDictKeybind != null) {
            tips.add(oreDictKeybind);
        }
        tips.addAll(this.getSelectionToolTips(handler.getSelected() == slot.getSlotIndex(), headerColor, hintColor,
                varColor));
        return tips;
    }

    private static boolean isBound(final KeyBinding binding) {
        return binding.getKeyCode() != Keyboard.KEY_NONE;
    }

    private static String getClickShortcut(final KeyBinding binding) {
        return isBound(binding)
                ? I18n.format("tooltip.dankVoid.hint.changeMode.plusClick", binding.getDisplayName())
                : I18n.format(UNBOUND_LOCALE_KEY);
    }

    private static String getToggleState(final boolean enabled) {
        return I18n.format(enabled ? "tooltip.dankVoid.value.enabled" : "tooltip.dankVoid.value.disabled");
    }

    private static String getAutoSortShortcut(final KeyBinding sortAction, final KeyBinding sort,
            final String shortcutKey) {
        return isBound(sortAction) && isBound(sort)
                ? I18n.format(shortcutKey, sortAction.getDisplayName(), sort.getDisplayName())
                : I18n.format(UNBOUND_LOCALE_KEY);
    }

    private static String getReorderShortcut(final String shortcutKey) {
        final KeyBinding reorder = KeyBindingsReplica.REORDER;
        return isBound(reorder)
                ? I18n.format(shortcutKey, reorder.getDisplayName(), I18n.format("tooltip.dankVoid.value.drag"))
                : I18n.format(UNBOUND_LOCALE_KEY);
    }

    private List<String> getModeToolTips(final String headerKey, final String hintKey,
            final String headerVisibility, final String hintVisibility,
            final ItemMode mode, final KeyBinding binding, final boolean sectionKeyHeld,
            final TextFormatting headerColor, final TextFormatting hintColor, final TextFormatting varColor) {
        final List<String> tips = new ArrayList<>();
        if (DankNullReplicaToolTip.displayToolTip(headerVisibility, sectionKeyHeld)) {
            final String amountText;
            if (mode == ItemMode.ALL) {
                amountText = I18n.format("tooltip.dankVoid.mode.all");
            } else if (mode == ItemMode.NONE) {
                amountText = I18n.format("tooltip.dankVoid.mode.none");
            } else {
                amountText = I18n.format("tooltip.dankVoid.mode.partial", mode.getKeepCount());
            }
            tips.add(DankNullReplicaToolTip.formatHeader(I18n.format(headerKey, amountText), headerColor));
        }
        if (DankNullReplicaToolTip.displayToolTip(hintVisibility, sectionKeyHeld)) {
            final String action = DankNullReplicaToolTip.formatHintValue(
                    getClickShortcut(binding), varColor, hintColor);
            tips.add(DankNullReplicaToolTip.formatHint(
                    I18n.format(hintKey, action), hintColor));
        }
        return tips;
    }

    private List<String> getExtractionToolTips(final ItemMode mode, final TextFormatting headerColor,
            final TextFormatting hintColor, final TextFormatting varColor) {
        return this.getModeToolTips("tooltip.dankVoid.header.extract", "tooltip.dankVoid.hint.changeMode.extraction",
                Config.ToolTips.Visibility.Extraction.header, Config.ToolTips.Visibility.Extraction.changeMode,
                mode, KeyBindingsReplica.EXTRACTION, KeyBindingsReplica.isExtractionHeld(),
                headerColor, hintColor, varColor);
    }

    private List<String> getPlacementToolTips(final ItemMode mode, final TextFormatting headerColor,
            final TextFormatting hintColor, final TextFormatting varColor) {
        return this.getModeToolTips("tooltip.dankVoid.header.place", "tooltip.dankVoid.hint.changeMode.placement",
                Config.ToolTips.Visibility.Placement.header, Config.ToolTips.Visibility.Placement.changeMode,
                mode, KeyBindingsReplica.PLACEMENT, KeyBindingsReplica.isPlacementHeld(),
                headerColor, hintColor, varColor);
    }

    private List<String> getSortToolTips(final TextFormatting headerColor,
            final TextFormatting hintColor, final TextFormatting varColor) {

        final ContainerDankNullReplica container = (ContainerDankNullReplica) this.inventorySlots;
        final DankNullReplicaHandler handler = container.getHandler();

        final SortMode mode = handler.getSortMode();
        final String sortMode = I18n.format(mode.getTranslationKey());
        final boolean autoSort = handler.getAutoSort();
        final boolean sectionKeyHeld = KeyBindingsReplica.isSorttActionHeld()
                || (mode == SortMode.MANUAL && KeyBindingsReplica.isReorderHeld());
        final KeyBinding sort = KeyBindingsReplica.SORT;
        final KeyBinding sortAction = KeyBindingsReplica.SORT_ACTION;
        final boolean sortBound = isBound(sort);

        final List<String> tips = new ArrayList<>();
        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Sort.header, sectionKeyHeld)) {
            tips.add(DankNullReplicaToolTip.formatHeader(
                    I18n.format("tooltip.dankVoid.header.sortMode", sortMode),
                    headerColor));
        }

        if (mode == SortMode.MANUAL
                && DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Sort.reorder, sectionKeyHeld)) {
            final String shortcut = getReorderShortcut("tooltip.dankVoid.hint.changeMode.plusKeys");
            final String reorder = DankNullReplicaToolTip.formatHintValue(shortcut, varColor, hintColor);
            tips.add(DankNullReplicaToolTip.formatHint(I18n.format("tooltip.dankVoid.hint.sort.reorder", reorder),
                    hintColor));
        }

        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Sort.keybind, sectionKeyHeld)) {
            final String shortcut = sortBound ? sort.getDisplayName() : I18n.format(UNBOUND_LOCALE_KEY);
            final String sortKey = DankNullReplicaToolTip.formatHintValue(shortcut, varColor, hintColor);
            tips.add(DankNullReplicaToolTip.formatHint(
                    I18n.format("tooltip.dankVoid.hint.sort", sortKey),
                    hintColor));
        }

        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Sort.autoSort, sectionKeyHeld)) {
            final String autoSortState = DankNullReplicaToolTip.formatHintValue(
                    getToggleState(autoSort), varColor, hintColor);
            final String shortcut = getAutoSortShortcut(sortAction, sort, "tooltip.dankVoid.hint.changeMode.plusKeys");
            final String toggleAutoSort = DankNullReplicaToolTip.formatHintValue(shortcut, varColor, hintColor);
            tips.add(DankNullReplicaToolTip.formatHint(
                    I18n.format("tooltip.dankVoid.hint.autoSort", autoSortState, toggleAutoSort),
                    hintColor));
        }

        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Sort.changeMode, sectionKeyHeld)) {
            final String changeMode = DankNullReplicaToolTip.formatHintValue(
                    getClickShortcut(sortAction), varColor, hintColor);
            tips.add(DankNullReplicaToolTip.formatHint(
                    I18n.format("tooltip.dankVoid.hint.changeMode.sort", changeMode),
                    hintColor));
        }

        return tips;
    }

    private List<String> getSelectionToolTips(final boolean selected, final TextFormatting headerColor,
            final TextFormatting hintColor, final TextFormatting valColor) {
        final List<String> tips = new ArrayList<>();
        final boolean sectionKeyHeld = KeyBindingsReplica.isSelectionHeld();
        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Selection.header, sectionKeyHeld)) {
            final String selectedString = selected ? I18n.format("tooltip.dankVoid.header.selected")
                    : I18n.format("tooltip.dankVoid.header.notSelected");
            tips.add(DankNullReplicaToolTip.formatHeader(selectedString, headerColor));
        }

        if (!selected
                && DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.Selection.keybind,
                        sectionKeyHeld)) {
            final String action = DankNullReplicaToolTip.formatHintValue(
                    getClickShortcut(KeyBindingsReplica.SELECTION), valColor, hintColor);
            tips.add(DankNullReplicaToolTip.formatHint(
                    I18n.format("tooltip.dankVoid.hint.changeMode.select", action), hintColor));
        }
        return tips;
    }

    private List<String> getOreDictToolTips(final List<String> oreNames, final boolean enabled,
            final TextFormatting headerColor, final TextFormatting hintColor, final TextFormatting valColor) {
        if (oreNames.isEmpty()) {
            return Collections.emptyList();
        }

        final boolean sectionKeyHeld = KeyBindingsReplica.isOreDictHeld();
        final boolean legacy = Config.Legacy.toolTips;
        final List<String> tips = new ArrayList<>();
        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.OreDict.header, sectionKeyHeld)) {
            final String state = getToggleState(enabled);
            final String header = I18n.format("tooltip.dankVoid.header.oreDict", state);
            tips.add(legacy ? header : DankNullReplicaToolTip.formatHeader(header, headerColor));
        }
        if (DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.OreDict.conversions, sectionKeyHeld)) {
            final String conversions = I18n.format("tooltip.dankVoid.oreDict.conversions");
            tips.add(legacy ? TextFormatting.YELLOW.toString() + TextFormatting.UNDERLINE + TextFormatting.BOLD
                    + "  " + conversions : DankNullReplicaToolTip.formatHint(conversions, hintColor));
            for (final String name : oreNames) {
                tips.add(legacy ? getLegacyHint("tooltip.dankVoid.oreDict.entry", name)
                        : DankNullReplicaToolTip.formatHint(I18n.format("tooltip.dankVoid.oreDict.entry",
                                DankNullReplicaToolTip.formatHintValue(name, valColor, hintColor)), hintColor));
            }
        }
        return tips;
    }

    @Nullable
    private static String getOreDictKeybindToolTip(final List<String> oreNames, final TextFormatting hintColor,
            final TextFormatting valColor) {
        if (oreNames.isEmpty() || !DankNullReplicaToolTip.displayToolTip(Config.ToolTips.Visibility.OreDict.keybind,
                KeyBindingsReplica.isOreDictHeld())) {
            return null;
        }
        if (Config.Legacy.toolTips) {
            return getLegacyHint("tooltip.dankVoid.legacy.hint.oreDict", KeyBindingsReplica.ORE_DICT);
        }
        final String shortcut = DankNullReplicaToolTip.formatHintValue(
                getClickShortcut(KeyBindingsReplica.ORE_DICT), valColor, hintColor);
        return DankNullReplicaToolTip.formatHint(I18n.format("tooltip.dankVoid.hint.changeMode.oreDict", shortcut),
                hintColor);
    }

    // #endregion

    // #region MouseTweaks
    @Override
    public boolean MT_isMouseTweaksDisabled() {
        return false;
    }

    @Override
    public boolean MT_isWheelTweakDisabled() {
        return true;
    }

    @Override
    public Container MT_getContainer() {
        return this.inventorySlots;
    }

    @Override
    public Slot MT_getSlotUnderMouse() {
        return this.getSlotUnderMouse();
    }

    @Override
    public boolean MT_isCraftingOutput(final Slot slot) {
        return false;
    }

    @Override
    public boolean MT_isIgnored(final Slot slot) {
        return slot instanceof SlotDankNullReplica
                || (this.reorderSource >= 0 && Mouse.isButtonDown(MOUSE_RIGHT_CLICK));
    }

    @Override
    public boolean MT_disableRMBDraggingFunctionality() {
        // Leave ignored Dank slots to vanilla
        if (this.MT_isIgnored(this.MT_getSlotUnderMouse())) {
            return false;
        }

        // Prevent vanilla
        this.ignoreMouseUp = true;

        if (this.dragSplitting && this.dragSplittingButton == 1) {
            this.dragSplitting = false;
            return true;
        }

        return false;
    }

    // #endregion
}
