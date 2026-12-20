package p455w0rd.danknull.core.integration;

import mcjty.theoneprobe.api.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.items.ItemDankNull;
import p455w0rd.danknull.inventory.DankNullHandler;

import javax.annotation.Nullable;

public class TOP {

    private static boolean registered;

    public static void init() {
        if (registered) {
            return;
        }
        DankNull.log.info("The One Probe integration: Enabled");
        registered = true;
        FMLInterModComms.sendFunctionMessage("theoneprobe", "getTheOneProbe",
                GetTheOneProbe.class.getName());
    }

    public static class GetTheOneProbe implements com.google.common.base.Function<ITheOneProbe, Void> {

        @Nullable
        @Override
        public Void apply(final ITheOneProbe theOneProbe) {
            theOneProbe.registerProvider(new DankNullProbeInfoProvider());
            return null;
        }
    }

    public static class DankNullProbeInfoProvider implements IProbeInfoProvider {

        @Override
        public String getID() {
            return DankNull.MOD_ID + ":dock";
        }

        @Override
        public void addProbeInfo(final ProbeMode mode, final IProbeInfo probeInfo, final EntityPlayer player,
                final World world, final IBlockState blockState, final IProbeHitData data) {
            final BlockPos pos = data.getPos();
            final TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileDankNullDock) {
                final ItemStack dank = ((TileDankNullDock) tile).getDank();
                final DankNullHandler handler = ItemDankNull.getHandler(dank);
                if (handler != null) {
                    probeInfo.text(handler.tier.getColor() + dank.getDisplayName());
                }
            }
        }
    }
}
