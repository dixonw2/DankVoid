package p455w0rd.danknull.core.integration;

import mcjty.theoneprobe.TheOneProbe;
import mcjty.theoneprobe.Tools;
import mcjty.theoneprobe.api.*;
import mcjty.theoneprobe.api.IProbeConfig.ConfigMode;
import mcjty.theoneprobe.apiimpl.providers.DefaultProbeInfoProvider;
import mcjty.theoneprobe.apiimpl.styles.ItemStyle;
import mcjty.theoneprobe.apiimpl.styles.LayoutStyle;
import mcjty.theoneprobe.config.Config;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.items.ItemDankNull;
import p455w0rd.danknull.inventory.DankNullHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static mcjty.theoneprobe.api.TextStyleClass.*;

/**
 * @author p455w0rd
 */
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

        static final IProbeInfoProvider DEFAULT_PROVIDER = new DefaultProbeInfoProvider();

        @Override
        public String getID() {
            return TheOneProbe.MODID + ":default";
        }

        @Override
        public void addProbeInfo(final ProbeMode mode, final IProbeInfo probeInfo, final EntityPlayer player,
                final World world, final IBlockState blockState, final IProbeHitData data) {
            DEFAULT_PROVIDER.addProbeInfo(mode, probeInfo, player, world, blockState, data);
            final BlockPos pos = data.getPos();
            final TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileDankNullDock) {
                final ItemStack dank = ((TileDankNullDock) tile).getDank();
                final DankNullHandler handler = ItemDankNull.getHandler(dank);
                if (handler != null) {
                    probeInfo.text(handler.tier.getColor() + dank.getDisplayName() + TextFormatting.WHITE + " "
                            + IProbeInfo.STARTLOC + "dankVoid.integration.top.docked" + IProbeInfo.ENDLOC);
                    final List<ItemStack> stacks = new ArrayList<>();
                    for (int slot = 0; slot < handler.getSlots(); slot++) {
                        final ItemStack stack = handler.getStackInSlot(slot);
                        if (!stack.isEmpty()) {
                            stacks.add(stack);
                        }
                    }
                    if (!stacks.isEmpty()) {
                        showDockContents(handler, probeInfo, stacks, Tools.show(mode, ConfigMode.EXTENDED));
                    }
                }
            }
        }

    }

    private static void showDockContents(final DankNullHandler handler, final IProbeInfo probeInfo,
            final List<ItemStack> stacks, final boolean detailed) {
        final IProbeInfo vertical = probeInfo
                .vertical(probeInfo.defaultLayoutStyle().borderColor(Config.chestContentsBorderColor).spacing(0));
        if (detailed) {
            for (final ItemStack stack : stacks) {
                final int extractable = Math.max(0, stack.getCount() - handler.getExtractionMode(stack).getKeepCount());
                vertical.horizontal(new LayoutStyle().spacing(10).alignment(ElementAlignment.ALIGN_CENTER))
                        .item(stack, new ItemStyle().width(16).height(16))
                        .text(INFO + stack.getDisplayName() + " (" + extractable + " extractable)");
            }
            return;
        }

        IProbeInfo horizontal = vertical;
        for (int index = 0; index < stacks.size(); index++) {
            if (index % 10 == 0) {
                horizontal = vertical.horizontal(new LayoutStyle().spacing(0));
            }
            horizontal.item(stacks.get(index));
        }
    }
}
