package p455w0rd.danknull.core.integration;

import com.cleanroommc.bogosorter.ClientEventHandler;
import com.cleanroommc.modularui.keybind.KeyBindAPI;
import com.kbp.client.api.IPatchedKeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Optional;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import p455w0rd.danknull.client.KeyBindingsReplica;
import p455w0rd.danknull.client.gui.GuiDankNull;
import p455w0rd.danknull.client.gui.GuiDankNullReplica;
import p455w0rd.danknull.init.ModKeyBindings;
import p455w0rd.danknull.init.ModNetworking;
import p455w0rd.danknull.inventory.slot.SlotDankNull;
import p455w0rd.danknull.inventory.slot.SlotDankNullReplica;
import p455w0rd.danknull.network.PacketInventoryMove;
import p455w0rd.danknull.network.PacketInventoryMove.Action;

public final class BogoSorter {
    private final Shortcut[] shortcuts;
    private Shortcut mouseShortcut;
    private Shortcut sortingShortcut;
    private Action lastAction;
    private int lastSlot = -1;
    private int consumedMouseButton = -1;

    private BogoSorter() {
        shortcuts = new Shortcut[] {
                new Shortcut(ClientEventHandler.moveAllSame, Action.MOVE_SIMILAR),
                new Shortcut(ClientEventHandler.moveAll, Action.MOVE_ALL),
                new Shortcut(ClientEventHandler.moveSingle, Action.MOVE_SINGLE)
        };
        disableNativeShortcut(ClientEventHandler.moveSingleEmpty.getKeyBinding());
    }

    @Optional.Method(modid = "bogosorter")
    public static void init() {
        KeyBindAPI.setCompatible(
                ModKeyBindings.getSortKeyBind(),
                ClientEventHandler.sortKey);
        KeyBindAPI.setCompatible(KeyBindingsReplica.SORT, ClientEventHandler.sortKey);

        MinecraftForge.EVENT_BUS.register(new BogoSorter());
    }

    private static IKeyConflictContext disableNativeShortcut(final KeyBinding binding) {
        final IKeyConflictContext originalContext = binding.getKeyConflictContext();
        // BOGO's ordinary-slot writes must not bypass the dank's transfer rules.
        binding.setKeyConflictContext(new IKeyConflictContext() {
            @Override
            public boolean isActive() {
                return !isDankScreen(Minecraft.getMinecraft().currentScreen)
                        && originalContext.isActive();
            }

            @Override
            public boolean conflicts(final IKeyConflictContext other) {
                return originalContext.conflicts(other);
            }
        });
        return originalContext;
    }

    @SubscribeEvent(receiveCanceled = true)
    public void onMouseInput(final GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!isDankScreen(event.getGui())) {
            return;
        }
        final GuiContainer gui = (GuiContainer) event.getGui();
        this.updateSortingPause(gui);
        final int button = Mouse.getEventButton();
        if (button >= 0 && !Mouse.getEventButtonState()) {
            if (button == consumedMouseButton) {
                mouseShortcut = null;
                lastAction = null;
                lastSlot = -1;
                consumedMouseButton = -1;
                event.setCanceled(true);
            }
            return;
        }

        if (button < 0 && mouseShortcut == null) {
            return;
        }
        final Minecraft mc = Minecraft.getMinecraft();
        final int mouseX = Mouse.getEventX() * gui.width / mc.displayWidth;
        final int mouseY = gui.height - Mouse.getEventY() * gui.height / mc.displayHeight - 1;
        final Slot slot = getSlot(gui, mouseX, mouseY);
        if (button >= 0) {
            // Only an unconsumed press can start a move gesture. A press used to
            // select an item or change its mode must never become a move on drag.
            mouseShortcut = null;
            if (!event.isCanceled()) {
                final Shortcut shortcut = activeShortcut();
                if (shortcut != null && shortcut.binding.getKeyBinding().getKeyCode() < 0
                        && button == shortcut.mouseButton() && canUseShortcut(gui, slot, shortcut)) {
                    mouseShortcut = shortcut;
                    consumedMouseButton = button;
                }
            }
        }
        if (event.isCanceled()) {
            return;
        }

        if (mouseShortcut != null && mouseShortcut.isDown()) {
            request(gui, slot, mouseShortcut, button >= 0);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onKeyboardInput(final GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!isDankScreen(event.getGui())) {
            return;
        }
        final GuiContainer gui = (GuiContainer) event.getGui();
        this.updateSortingPause(gui);
        if (!Keyboard.getEventKeyState()) {
            return;
        }

        final Shortcut shortcut = activeShortcut();
        final int key = Keyboard.getEventKey();
        if (shortcut != null && shortcut.binding.getKeyBinding().getKeyCode() == key) {
            final Minecraft mc = Minecraft.getMinecraft();
            final Slot slot = getSlot(gui, Mouse.getX() * gui.width / mc.displayWidth,
                    gui.height - Mouse.getY() * gui.height / mc.displayHeight - 1);
            if (!canUseShortcut(gui, slot, shortcut)) {
                return;
            }
            if (!Keyboard.isRepeatEvent()) {
                request(gui, slot, shortcut, true);
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onGuiOpen(final GuiOpenEvent event) {
        final GuiScreen current = Minecraft.getMinecraft().currentScreen;
        if (sortingShortcut != null && current instanceof GuiDankNullReplica) {
            ((GuiDankNullReplica) current).setInventoryMoveHeld(false);
        }
        sortingShortcut = null;
        mouseShortcut = null;
        lastAction = null;
        lastSlot = -1;
        consumedMouseButton = -1;
    }

    private static boolean isDankScreen(final GuiScreen screen) {
        return screen instanceof GuiDankNull || screen instanceof GuiDankNullReplica;
    }

    private static Slot getSlot(final GuiContainer gui, final int mouseX, final int mouseY) {
        return gui instanceof GuiDankNull ? ((GuiDankNull) gui).getSlotAtPos(mouseX, mouseY)
                : ((GuiDankNullReplica) gui).getSlotAtPosition(mouseX, mouseY);
    }

    private static boolean canUseShortcut(final GuiContainer gui, final Slot slot, final Shortcut shortcut) {
        return !(gui instanceof GuiDankNullReplica) || ((GuiDankNullReplica) gui)
                .canUseInventoryMove(slot, shortcut.binding.getKeyBinding().getKeyCode());
    }

    private void updateSortingPause(final GuiContainer gui) {
        if (gui instanceof GuiDankNullReplica && sortingShortcut != null && !sortingShortcut.keepsSortingPaused()) {
            sortingShortcut = null;
            ((GuiDankNullReplica) gui).setInventoryMoveHeld(false);
        }
    }

    private Shortcut activeShortcut() {
        Shortcut active = null;
        for (final Shortcut shortcut : shortcuts) {
            if (shortcut.isDown() && (active == null
                    || shortcut.binding.getCmbKeys().size() > active.binding.getCmbKeys().size())) {
                active = shortcut;
            }
        }
        return active;
    }

    private void request(final GuiContainer gui, final Slot slot, final Shortcut shortcut, final boolean newPress) {
        final boolean fromDank = slot instanceof SlotDankNull || slot instanceof SlotDankNullReplica;
        if (!Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty()
                || slot == null || !slot.getHasStack()
                || (shortcut.action == Action.MOVE_ALL && fromDank) || !canUseShortcut(gui, slot, shortcut)) {
            return;
        }
        if (newPress || lastAction != shortcut.action || lastSlot != slot.slotNumber) {
            if (fromDank && gui instanceof GuiDankNullReplica) {
                sortingShortcut = shortcut;
                ((GuiDankNullReplica) gui).setInventoryMoveHeld(true);
            }
            ModNetworking.getInstance().sendToServer(new PacketInventoryMove(
                    gui.inventorySlots.windowId, slot.slotNumber, shortcut.action));
            lastAction = shortcut.action;
            lastSlot = slot.slotNumber;
        }
    }

    private static boolean isInputDown(final int code) {
        if (code < 0) {
            final int button = code + 100;
            return button >= 0 && button < Mouse.getButtonCount() && Mouse.isButtonDown(button);
        }
        return code > 0 && code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    private static final class Shortcut {
        private final IPatchedKeyBinding binding;
        private final Action action;
        private final IKeyConflictContext originalContext;

        private Shortcut(final IPatchedKeyBinding binding, final Action action) {
            this.binding = binding;
            this.action = action;
            originalContext = disableNativeShortcut(binding.getKeyBinding());
        }

        private int mouseButton() {
            return binding.getKeyBinding().getKeyCode() + 100;
        }

        private boolean isDown() {
            return originalContext.isActive() && isInputDown(binding.getKeyBinding().getKeyCode())
                    && this.areModifiersDown();
        }

        private boolean keepsSortingPaused() {
            return this.binding.getCmbKeys().isEmpty() ? this.isDown() : this.areModifiersDown();
        }

        private boolean areModifiersDown() {
            for (final int key : this.binding.getCmbKeys()) {
                if (!isInputDown(key)) {
                    return false;
                }
            }
            return true;
        }
    }
}
