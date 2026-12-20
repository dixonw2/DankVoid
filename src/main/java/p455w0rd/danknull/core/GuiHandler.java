package p455w0rd.danknull.core;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.BlockDankNullDock;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.client.gui.GuiDankNull;
import p455w0rd.danknull.container.ContainerDankNull;
import p455w0rd.danknull.items.ItemDankNull;

public class GuiHandler implements IGuiHandler {

    public static void init() {
        DankNull.log.info("Registering GUI Handler");
        NetworkRegistry.INSTANCE.registerGuiHandler(
                DankNull.instance, new GuiHandler());
    }

    @Override
    public Object getServerGuiElement(final int id, final EntityPlayer player,
            final World world, final int x, final int y, final int z) {
        return getDankContainer(id, player, world, x, y, z);
    }

    @Override
    public Object getClientGuiElement(final int id, final EntityPlayer player,
            final World world, final int x, final int y, final int z) {
        final ContainerDankNull container = getDankContainer(id, player, world, x, y, z);
        return container == null ? null : new GuiDankNull(container, container.getHandler().tier);
    }

    private static ContainerDankNull getDankContainer(final int id, final EntityPlayer player,
            final World world, final int x, final int y, final int z) {
        if (id == GUIType.DANKNULL.ordinal()) {
            return ItemDankNull.isDankInventorySlot(player, x)
                    && ItemDankNull.getHandler(player.inventory.getStackInSlot(x)) != null
                            ? new ContainerDankNull(player, x) : null;
        }
        if (id != GUIType.DANKNULL_DOCK.ordinal()) {
            return null;
        }

        final BlockPos pos = new BlockPos(x, y, z);
        if (!world.isBlockLoaded(pos) || player.getDistanceSqToCenter(pos) > 64D) {
            return null;
        }
        final TileDankNullDock dock = BlockDankNullDock.getDock(world, pos);
        return dock != null && dock.canAccessDank() ? new ContainerDankNull(player, dock) : null;
    }

    public static void launchGui(final GUIType type, final EntityPlayer player,
            final World world, final BlockPos pos) {
        if (!world.isRemote) {
            player.openGui(DankNull.instance, type.ordinal(), world,
                    pos.getX(), pos.getY(), pos.getZ());
        }
    }

    public enum GUIType {
        DANKNULL,
        DANKNULL_DOCK
    }
}
