package p455w0rd.danknull.core.integration.waila;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.resources.I18n;
import net.minecraft.world.World;
import p455w0rd.danknull.api.IDankNullHandler;
import p455w0rd.danknull.blocks.DankBlocks;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.blocks.tiles.TileDankNullDockReplica;
import p455w0rd.danknull.core.integration.WAILA;
import p455w0rd.danknull.inventory.cap.CapabilityDankNull;
import p455w0rd.danknull.items.DankNullTier;
import p455w0rd.danknull.items.ItemDankNull;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.util.Tags;

import java.util.List;

/**
 * @author p455w0rd
 */
public class WAILADankNullDockProvider implements IWailaDataProvider {

    @Override
    public ItemStack getWailaStack(final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        final ItemStack stack = new ItemStack(DankBlocks.DANKNULL_DOCK);
        final TileEntity tile = accessor.getTileEntity();
        if (tile instanceof TileDankNullDock) {
            final TileDankNullDock te = (TileDankNullDock) tile;
            final NBTTagCompound nbttagcompound = new NBTTagCompound();
            te.writeToNBT(nbttagcompound);
            stack.setTagInfo("BlockEntityTag", nbttagcompound);
        }
        return stack;
    }

    @Override
    public List<String> getWailaHead(final ItemStack itemStack, final List<String> currenttip,
            final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaBody(final ItemStack itemStack, final List<String> currenttip,
            final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        if (accessor.getTileEntity() instanceof TileDankNullDockReplica) {
            final NBTTagCompound tag = accessor.getNBTData();
            final ItemStack dank = new ItemStack(tag.getCompoundTag(Tags.DOCKED_STACK));
            if (dank.getItem() instanceof ItemDankNullReplica) {
                final DankNullTier tier = ((ItemDankNullReplica) dank.getItem()).tier;
                currenttip.add(tier.getColor() + dank.getDisplayName() + TextFormatting.GRAY + " "
                        + I18n.format("dankVoid.integration.top.docked"));
            }
            return currenttip;
        }
        final TileDankNullDock dankDock = (TileDankNullDock) accessor.getTileEntity();
        if (!dankDock.getDankNull().isEmpty()) {
            final ItemStack dockedDankNull = dankDock.getDankNull();
            if (!dockedDankNull.isEmpty()) {
                final IDankNullHandler dankNullHandler = dockedDankNull
                        .getCapability(CapabilityDankNull.DANK_NULL_CAPABILITY, null);
                currenttip.add(WAILA.toolTipEnclose);
                currenttip.add(
                        ItemDankNull.getTier(dockedDankNull).getColor()
                                + dockedDankNull.getDisplayName()
                                + TextFormatting.GRAY + " Docked");
                if (dankNullHandler.getSelected() < 0) {
                    return currenttip;
                }
                final ItemStack selectedStack = dankNullHandler.getFullStackInSlot(dankNullHandler.getSelected());
                if (!selectedStack.isEmpty()) {
                    currenttip.add(selectedStack.getDisplayName() + " " + I18n.format("dn.selected.desc"));
                    currenttip.add(I18n.format("dn.count.desc") + ": "
                            + (ItemDankNull.getTier(dockedDankNull) == DankNullTier.CREATIVE
                                    ? I18n.format("dn.infinite.desc")
                                    : selectedStack.getCount()));
                    currenttip.add(I18n.format("dn.extract_mode.desc") + ": "
                            + dankNullHandler.getExtractionMode(selectedStack).getTooltip());
                }
                currenttip.add(WAILA.toolTipEnclose);
            }
        }
        return currenttip;
    }

    @Override
    public List<String> getWailaTail(final ItemStack itemStack, final List<String> currenttip,
            final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        return null;
    }

    @Override
    public NBTTagCompound getNBTData(final EntityPlayerMP player, final TileEntity te, final NBTTagCompound tag,
            final World world, final BlockPos pos) {
        if (te instanceof TileDankNullDockReplica) {
            final ItemStack dank = ((TileDankNullDockReplica) te).getDank();
            if (!dank.isEmpty()) {
                final ItemStack displayDank = new ItemStack(dank.getItem());
                if (dank.hasDisplayName()) {
                    displayDank.setStackDisplayName(dank.getDisplayName());
                }
                tag.setTag(Tags.DOCKED_STACK, displayDank.serializeNBT());
            }
        }
        return tag;
    }

}
