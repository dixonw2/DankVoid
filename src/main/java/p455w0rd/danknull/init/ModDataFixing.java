package p455w0rd.danknull.init;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.datafix.FixTypes;
import net.minecraft.util.datafix.IFixableData;
import net.minecraft.util.datafix.walkers.ItemStackDataLists;
import net.minecraftforge.common.util.CompoundDataFixer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ModFixs;
import net.minecraftforge.fml.common.FMLCommonHandler;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.tiles.TileDankNullDock;
import p455w0rd.danknull.util.Tags;
import p455w0rd.danknull.items.ItemBlockDankNullDock;

/**
 * @author p455w0rd
 */
public class ModDataFixing {

    private static final int DANKNULL_FIXES_VERSION = 101;

    public static void registerWalkers() {
        FMLCommonHandler.instance().getDataFixer().registerVanillaWalker(FixTypes.BLOCK_ENTITY,
                new ItemStackDataLists(TileDankNullDock.class, Tags.DANK_NULL_INVENTORY));
    }

    public static void registerFixes() {
        final CompoundDataFixer vanillaFixer = FMLCommonHandler.instance().getDataFixer();
        final ModFixs fixs = vanillaFixer.init(DankNull.MOD_ID, DANKNULL_FIXES_VERSION);
        fixs.registerFix(FixTypes.ITEM_INSTANCE, new DankNullFixer(FixTypes.ITEM_INSTANCE));
        fixs.registerFix(FixTypes.BLOCK_ENTITY, new DankNullFixer(FixTypes.BLOCK_ENTITY));
        fixs.registerFix(FixTypes.CHUNK, new DankNullFixer(FixTypes.CHUNK));
        fixs.registerFix(FixTypes.ENTITY, new DankNullFixer(FixTypes.ENTITY));
        fixs.registerFix(FixTypes.PLAYER, new DankNullFixer(FixTypes.PLAYER));
    }

    public static class DankNullFixer implements IFixableData {

        private static final ResourceLocation oldDankNull = new ResourceLocation(DankNull.MOD_ID, "dank_null");
        private static final ResourceLocation oldDankNullPanel = new ResourceLocation(DankNull.MOD_ID,
                "dank_null_panel");

        final FixTypes fixType;

        public DankNullFixer(final FixTypes fixType) {
            this.fixType = fixType;
        }

        private static void setDockedDankNull(final ItemStack dankNullDock, final ItemStack newDankNull) {
            if (!dankNullDock.hasTagCompound()) {
                dankNullDock.setTagCompound(new NBTTagCompound());
            }
            if (dankNullDock.getTagCompound().hasKey(Tags.BLOCK_ENTITY_TAG, Constants.NBT.TAG_COMPOUND)) {
                final NBTTagCompound nbt = dankNullDock.getTagCompound().getCompoundTag(Tags.BLOCK_ENTITY_TAG);
                nbt.setTag(Tags.DOCKED_STACK, newDankNull.serializeNBT());
            } else {
                final NBTTagCompound nbt = new NBTTagCompound();
                nbt.setTag(Tags.DOCKED_STACK, newDankNull.serializeNBT());
                dankNullDock.getTagCompound().setTag(Tags.BLOCK_ENTITY_TAG, nbt);
            }
        }

        @Override
        public int getFixVersion() {
            return 101;
        }

        @Override
        public NBTTagCompound fixTagCompound(NBTTagCompound nbt) {
            if (fixType == FixTypes.BLOCK_ENTITY || fixType == FixTypes.CHUNK) {
                if (nbt.hasKey("Level")) {
                    final NBTTagCompound lvlNBT = nbt.getCompoundTag("Level");
                    if (lvlNBT.hasKey("Entities", Constants.NBT.TAG_LIST)) {
                        final NBTTagList entityList = lvlNBT.getTagList("Entities", 0);
                        if (!entityList.isEmpty()) {
                            System.out.println(entityList);
                        }
                    }
                }
                if (nbt.hasKey(Tags.DOCKED_STACK, Constants.NBT.TAG_COMPOUND)) {
                    nbt.setTag(Tags.DOCKED_STACK, getNewDankNull(nbt.getCompoundTag(Tags.DOCKED_STACK)));
                }
            }
            if (nbt.hasKey(Tags.ID, Constants.NBT.TAG_STRING)) {
                if (isDankNullDock(nbt)) {
                    if (!ItemBlockDankNullDock.getDockedDankNull(new ItemStack(nbt)).isEmpty()) {
                        nbt = getNewDankDock(nbt);
                    }
                } else if (isDankNullItem(nbt)) {
                    nbt = getNewDankNull(nbt);
                }
            } else {
                if (nbt.hasKey("Inventory", Constants.NBT.TAG_LIST)) {
                    final NBTTagList nbttaglist = nbt.getTagList("Inventory", 10);

                    for (int i = 0; i < nbttaglist.tagCount(); ++i) {
                        NBTTagCompound currentNBT = nbttaglist.getCompoundTagAt(i);
                        if (isDankNullDock(currentNBT)) {
                            if (!ItemBlockDankNullDock.getDockedDankNull(new ItemStack(currentNBT)).isEmpty()) {
                                currentNBT = getNewDankDock(currentNBT);
                            }
                        } else if (isDankNullItem(currentNBT)) {
                            currentNBT = getNewDankNull(currentNBT);
                        }
                        nbttaglist.set(i, currentNBT);
                    }
                    nbt.setTag("Inventory", nbttaglist);
                } else if (nbt.hasKey(Tags.DOCKED_STACK, Constants.NBT.TAG_COMPOUND)) {
                    nbt.setTag(Tags.DOCKED_STACK, getNewDankNull(nbt.getCompoundTag(Tags.DOCKED_STACK)));
                }
            }
            return nbt;
        }

        private NBTTagCompound getNewDankDock(final NBTTagCompound dockNBT) {
            final ItemStack dankDock = new ItemStack(dockNBT);
            final ItemStack dankNull = ItemBlockDankNullDock.getDockedDankNull(new ItemStack(dockNBT));
            if (!dankNull.isEmpty()) {
                setDockedDankNull(dankDock, new ItemStack(getNewDankNull(dankNull.serializeNBT())));
            }
            return dankDock.serializeNBT();
        }

        private NBTTagCompound getNewDankNull(final NBTTagCompound dankNullNBT) {
            if (!isDankNullItem(dankNullNBT)) {
                return dankNullNBT;
            }
            final ResourceLocation regName = new ResourceLocation(dankNullNBT.getString(Tags.ID));
            final int dmg = dankNullNBT.getShort(Tags.DAMAGE);
            final String newName = regName.equals(oldDankNull) ? getNewDNRegName(dmg) : getNewPanelRegName(dmg);
            dankNullNBT.setString(Tags.ID, newName);
            dankNullNBT.setShort(Tags.DAMAGE, (short) 0);
            DankNull.log.debug(
                    String.format("Item with id {}:{} found. Updated to {}:0", regName.toString(), dmg, newName));
            return dankNullNBT;
        }

        private boolean isDankNullDock(final NBTTagCompound nbt) {
            final ResourceLocation regName = new ResourceLocation(nbt.getString(Tags.ID));
            return regName.equals(new ResourceLocation(DankNull.MOD_ID, "danknull_dock"));
        }

        private boolean isDankNullItem(final NBTTagCompound nbt) {
            final ResourceLocation regName = new ResourceLocation(nbt.getString(Tags.ID));
            return regName.equals(oldDankNull) || regName.equals(oldDankNullPanel);
        }

        private String getNewDNRegName(final int oldMeta) {
            return DankNull.MOD_ID + ":dank_null_" + oldMeta;
        }

        private String getNewPanelRegName(final int oldMeta) {
            return DankNull.MOD_ID + ":dank_null_panel_" + oldMeta;
        }

    }

}
