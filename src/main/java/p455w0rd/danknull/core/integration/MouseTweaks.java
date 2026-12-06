package p455w0rd.danknull.core.integration;

import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;
import p455w0rd.danknull.client.gui.GuiDankNullReplica;
import p455w0rd.danknull.inventory.slot.SlotDankNullReplica;
import p455w0rd.danknull.network.PacketDankActionReplica;
import p455w0rd.danknull.network.PacketHandler;
import yalter.mousetweaks.Config;
import yalter.mousetweaks.Main;
import yalter.mousetweaks.ScrollHandling;
import yalter.mousetweaks.WheelSearchOrder;
import yalter.mousetweaks.forge.ForgeMouseState;

public final class MouseTweaks {
    private final ForgeMouseState wheel = new ForgeMouseState();

    private MouseTweaks() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new MouseTweaks());
    }

    @SubscribeEvent
    public void onGuiOpen(final GuiOpenEvent event) {
        if (event.getGui() instanceof GuiDankNullReplica) {
            this.wheel.clear();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMouseInput(final GuiScreenEvent.MouseInputEvent.Post event) {
        if (!(event.getGui() instanceof GuiDankNullReplica) || Mouse.getEventDWheel() == 0) {
            return;
        }

        final Config config = Main.config;
        final GuiDankNullReplica gui = (GuiDankNullReplica) event.getGui();
        if (config == null || !config.wheelTweak || gui.isReordering()) {
            return;
        }

        this.wheel.simpleScrolling = config.scrollHandling == ScrollHandling.SIMPLE;
        this.wheel.update();
        final int amount = this.wheel.consumeScrollAmount();
        final Slot slot = gui.getWheelSlot();
        if (amount == 0 || slot == null) {
            return;
        }

        final boolean overDankSlot = slot instanceof SlotDankNullReplica;
        // In position-aware mode, the other inventory is above the player's slots.
        final boolean reverse = config.wheelScrollDirection.isInverted()
                ^ (config.wheelScrollDirection.isPositionAware() && !overDankSlot);
        gui.updateWheelAutoSortPause(overDankSlot);
        PacketHandler.sendToServer(PacketDankActionReplica.scrollTransfer(gui.inventorySlots.windowId,
                slot.slotNumber, reverse ? -amount : amount, config.wheelSearchOrder == WheelSearchOrder.FIRST_TO_LAST));
        event.setCanceled(true);
    }
}
