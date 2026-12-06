package p455w0rd.danknull.client;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.core.CommonProxyReplica;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullReplicaHandler;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.network.PacketHandler;
import p455w0rd.danknull.network.PacketHeldSelectionReplica;
import p455w0rd.danknull.network.PacketHeldSelectionReplica.Action;
import p455w0rd.danknull.network.PacketOpenGuiReplica;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public class ClientProxyReplica extends CommonProxyReplica {

    @SubscribeEvent
    public static void onMouseScroll(final MouseEvent event) {
        final Minecraft mc = Minecraft.getMinecraft();
        final EntityPlayerSP player = mc.player;
        final int wheel = event.getDwheel();
        if (wheel == 0 || mc.currentScreen != null || player == null || !player.isSneaking() || player.isSpectator()) {
            return;
        }

        if (cycleSelection(player, wheel < 0)) {
            event.setCanceled(true);
        }
    }

    private static boolean cycleSelection(final EntityPlayerSP player, final boolean forward) {
        final int slot = getHeldDankSlot(player);
        final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(player.inventory.getStackInSlot(slot));
        final boolean onlyCycleBlocks = Config.Legacy.onlyCycleBlocks;
        if (handler == null || handler.getNextSelectedSlot(forward, onlyCycleBlocks) < 0) {
            return false;
        }
        PacketHandler.sendToServer(new PacketHeldSelectionReplica(slot, forward ? Action.NEXT : Action.PREVIOUS,
                onlyCycleBlocks));
        return true;
    }

    @SubscribeEvent
    public static void onMouseInput(final InputEvent.MouseInputEvent event) {
        if (Mouse.getEventButton() >= 0 && Mouse.getEventButtonState()) {
            handleInput(Mouse.getEventButton() - 100);
        }
    }

    @SubscribeEvent
    public static void onKeyInput(final InputEvent.KeyInputEvent event) {
        if (Keyboard.getEventKeyState()) {
            final int key = Keyboard.getEventKey();
            handleInput(key == 0 ? Keyboard.getEventCharacter() + 256 : key);
        }
    }

    private static void handleInput(final int keyCode) {
        if (KeyBindingsReplica.TOGGLE_HUD.isActiveAndMatches(keyCode) && KeyBindingsReplica.TOGGLE_HUD.isPressed()) {
            Config.Hud.setShow(!Config.Hud.show);
            return;
        }

        final boolean next = KeyBindingsReplica.NEXT_ITEM.isActiveAndMatches(keyCode)
                && KeyBindingsReplica.NEXT_ITEM.isPressed();
        if (next || (KeyBindingsReplica.PREVIOUS_ITEM.isActiveAndMatches(keyCode)
                && KeyBindingsReplica.PREVIOUS_ITEM.isPressed())) {
            final EntityPlayerSP player = Minecraft.getMinecraft().player;
            if (player != null && !player.isSpectator()) {
                cycleSelection(player, next);
            }
            return;
        }

        if (KeyBindingsReplica.OPEN_DANK.isActiveAndMatches(keyCode) && KeyBindingsReplica.OPEN_DANK.isPressed()) {
            final Minecraft mc = Minecraft.getMinecraft();
            final EntityPlayerSP player = mc.player;
            if (player != null && mc.currentScreen == null && mc.inGameHasFocus) {
                final int slot = getOpenDankSlot(player);
                if (slot >= 0) {
                    PacketHandler.sendToServer(new PacketOpenGuiReplica(slot, player.inventoryContainer.windowId));
                }
            }
            return;
        }

        if (KeyBindingsReplica.TOGGLE_SNEAK_CLICK_OPENING.isActiveAndMatches(keyCode)
                && KeyBindingsReplica.TOGGLE_SNEAK_CLICK_OPENING.isPressed()) {
            final EntityPlayerSP player = Minecraft.getMinecraft().player;
            if (player != null) {
                final boolean enabled = !Config.Misc.sneakClickOpening;
                Config.Misc.setSneakClickOpening(enabled);
                player.sendStatusMessage(new TextComponentTranslation("message.dankVoid.sneakClickOpening",
                        new TextComponentTranslation(enabled ? "tooltip.dankVoid.value.enabled"
                                : "tooltip.dankVoid.value.disabled")), true);
            }
            return;
        }

        final Minecraft mc = Minecraft.getMinecraft();
        final KeyBinding vanillaPickBlock = mc.gameSettings.keyBindPickBlock;
        if (!vanillaPickBlock.isActiveAndMatches(keyCode)) {
            return;
        }

        final EntityPlayerSP player = mc.player;
        if (player == null || !mc.inGameHasFocus || player.isSpectator() || player.isHandActive()) {
            return;
        }

        final RayTraceResult target = mc.objectMouseOver;
        if (target != null && target.typeOfHit == RayTraceResult.Type.BLOCK && tryPickDankBlock(player, target)) {
            vanillaPickBlock.isPressed();
        }
    }

    private static boolean tryPickDankBlock(final EntityPlayerSP player, final RayTraceResult target) {
        final int heldSlot = getHeldDankSlot(player);
        final DankNullReplicaHandler handler = ItemDankNullReplica.getHandler(player.inventory.getStackInSlot(heldSlot));
        if (handler == null) {
            return false;
        }

        final BlockPos pos = target.getBlockPos();
        final IBlockState state = player.world.getBlockState(pos);
        final ItemStack stack = state.getBlock().getPickBlock(state, target, player.world, pos, player);
        final int slot = handler.findSlot(stack);
        if (slot < 0) {
            return false;
        }

        PacketHandler.sendToServer(new PacketHeldSelectionReplica(heldSlot, Action.PICK_BLOCK, slot));
        return true;
    }

    private static int getOpenDankSlot(final EntityPlayerSP player) {
        final int heldSlot = getHeldDankSlot(player);
        if (player.inventory.getStackInSlot(heldSlot).getItem() instanceof ItemDankNullReplica) {
            return heldSlot;
        }
        for (int slot = 0; slot < player.inventory.mainInventory.size(); slot++) {
            if (player.inventory.getStackInSlot(slot).getItem() instanceof ItemDankNullReplica) {
                return slot;
            }
        }
        return -1;
    }

    private static int getHeldDankSlot(final EntityPlayerSP player) {
        return player.getHeldItemMainhand().getItem() instanceof ItemDankNullReplica
                ? player.inventory.currentItem : ItemDankNullReplica.OFFHAND_SLOT;
    }

    @SubscribeEvent
    public static void onClientDisconnect(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> Config.Client.clearServerSettings(event.getManager()));
    }
}
