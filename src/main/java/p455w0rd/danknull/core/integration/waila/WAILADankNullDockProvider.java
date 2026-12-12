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
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.items.DankNullTier;
import p455w0rd.danknull.items.ItemDankNull;
import p455w0rd.danknull.util.Tags;

import java.util.List;

/**
 * @author p455w0rd
 */
public class WAILADankNullDockProvider implements IWailaDataProvider {

    @Override
    public ItemStack getWailaStack(final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(final ItemStack itemStack, final List<String> currenttip,
            final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaBody(final ItemStack itemStack, final List<String> currenttip,
            final IWailaDataAccessor accessor, final IWailaConfigHandler config) {
        final ItemStack dank = new ItemStack(accessor.getNBTData().getCompoundTag(Tags.DOCKED_STACK));
        if (ItemDankNull.isItemDankNull(dank)) {
            final DankNullTier tier = ((ItemDankNull) dank.getItem()).tier;
            currenttip.add(tier.getColor() + dank.getDisplayName() + TextFormatting.GRAY + " "
                    + I18n.format("dankVoid.integration.top.docked"));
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
        if (te instanceof TileDankNullDock) {
            final ItemStack dank = ((TileDankNullDock) te).getDank();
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
