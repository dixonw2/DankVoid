package p455w0rd.danknull.core.integration;

import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.client.gui.GuiDankNull;
import p455w0rd.danknull.inventory.slot.SlotDankNull;
import p455w0rd.danknull.network.PacketDankAction;
import p455w0rd.danknull.network.PacketHandler;
import yalter.mousetweaks.Config;
import yalter.mousetweaks.Main;
import yalter.mousetweaks.MTConfig;
import yalter.mousetweaks.MTConfig.ScrollHandling;
import yalter.mousetweaks.MTConfig.WheelSearchOrder;
import yalter.mousetweaks.MouseState;
import yalter.mousetweaks.forge.ForgeMouseState;

public final class MouseTweaks {
    private final Wheel wheel;

    private MouseTweaks(final Wheel wheel) {
        this.wheel = wheel;
    }

    public static void init() {
        if (hasClass("yalter.mousetweaks.MTConfig") && hasClass("yalter.mousetweaks.MouseState")) {
            MinecraftForge.EVENT_BUS.register(new MouseTweaks(new UnofficialWheel()));
        } else if (hasClass("yalter.mousetweaks.forge.ForgeMouseState")) {
            MinecraftForge.EVENT_BUS.register(new MouseTweaks(new OriginalWheel()));
        } else {
            DankNull.log.info("Unsupported Mouse Tweaks wheel API");
        }
    }

    private static boolean hasClass(final String name) {
        try {
            Class.forName(name, false, MouseTweaks.class.getClassLoader());
            return true;
        } catch (final ClassNotFoundException e) {
            return false;
        }
    }

    @SubscribeEvent
    public void onGuiOpen(final GuiOpenEvent event) {
        if (event.getGui() instanceof GuiDankNull) {
            this.wheel.clear();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMouseInput(final GuiScreenEvent.MouseInputEvent.Post event) {
        if (!(event.getGui() instanceof GuiDankNull) || Mouse.getEventDWheel() == 0) {
            return;
        }

        final GuiDankNull gui = (GuiDankNull) event.getGui();
        if (gui.isReordering()) {
            return;
        }

        final Slot slot = gui.getWheelSlot();
        final boolean overDankSlot = slot instanceof SlotDankNull;
        final Scroll scroll = this.wheel.readScroll(overDankSlot);
        if (scroll == null || scroll.amount == 0 || slot == null) {
            return;
        }

        gui.updateWheelAutoSortPause(overDankSlot);
        PacketHandler.sendToServer(PacketDankAction.scrollTransfer(gui.inventorySlots.windowId,
                slot.slotNumber, scroll.amount, scroll.firstToLast));
        event.setCanceled(true);
    }

    private interface Wheel {
        void clear();

        Scroll readScroll(boolean overDankSlot);
    }

    private static final class Scroll {
        private final int amount;
        private final boolean firstToLast;

        private Scroll(final int amount, final boolean inverted, final boolean positionAware,
                final boolean overDankSlot, final boolean firstToLast) {
            // In position-aware mode, the other inventory is above the player's slots.
            this.amount = inverted ^ (positionAware && !overDankSlot) ? -amount : amount;
            this.firstToLast = firstToLast;
        }
    }

    private static final class OriginalWheel implements Wheel {
        private final ForgeMouseState state = new ForgeMouseState();

        @Override
        public void clear() {
            this.state.clear();
        }

        @Override
        public Scroll readScroll(final boolean overDankSlot) {
            final Config config = Main.config;
            if (config == null || !config.wheelTweak) {
                return null;
            }
            this.state.simpleScrolling = config.scrollHandling == yalter.mousetweaks.ScrollHandling.SIMPLE;
            this.state.update();
            return new Scroll(this.state.consumeScrollAmount(), config.wheelScrollDirection.isInverted(),
                    config.wheelScrollDirection.isPositionAware(), overDankSlot,
                    config.wheelSearchOrder == yalter.mousetweaks.WheelSearchOrder.FIRST_TO_LAST);
        }
    }

    private static final class UnofficialWheel implements Wheel {
        private final MouseState state = new MouseState();

        @Override
        public void clear() {
            this.state.clear();
        }

        @Override
        public Scroll readScroll(final boolean overDankSlot) {
            if (!MTConfig.wheelTweak) {
                return null;
            }
            this.state.simpleScrolling = MTConfig.scrollHandling == ScrollHandling.SIMPLE;
            this.state.update();
            return new Scroll(this.state.consumeScrollAmount(), MTConfig.wheelScrollDirection.isInverted(),
                    MTConfig.wheelScrollDirection.isPositionAware(), overDankSlot,
                    MTConfig.wheelSearchOrder == WheelSearchOrder.FIRST_TO_LAST);
        }
    }
}
