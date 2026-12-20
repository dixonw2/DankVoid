package p455w0rd.danknull.items;

import java.util.List;

import javax.annotation.Nullable;

import com.rwtema.extrautils2.items.ItemAngelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockCommandBlock;
import net.minecraft.block.BlockStructure;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.IRarity;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Optional;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.client.gui.DankNullToolTip;
import p455w0rd.danknull.core.CreativeTab;
import p455w0rd.danknull.core.GuiHandler.GUIType;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.inventory.DankNullHandler;
import p455w0rd.danknull.inventory.DankNullHandler.ItemMode;
import p455w0rd.danknull.inventory.cap.DankNullCapabilityProvider;
import p455w0rd.danknull.network.PacketHandler;
import p455w0rd.danknull.network.PacketOpenGui;

public class ItemDankNull extends Item {

    public static final int OFFHAND_SLOT = 40;

    public final DankNullTier tier;

    public ItemDankNull(DankNullTier tier) {
        this.tier = tier;
        this.setRegistryName(this.tier.getDankNullRegistryName());
        this.setCreativeTab(CreativeTab.INSTANCE);
        this.setTranslationKey(this.tier.getUnlocalizedNameForDankVoid());
        this.setMaxStackSize(1);
    }

    public static boolean isItemDankNull(final ItemStack stack) {
        return stack.getItem() instanceof ItemDankNull;
    }

    public static int getFrameColor(final ItemStack stack) {
        final NBTTagCompound display = stack.getSubCompound("display");
        return display != null && display.hasKey("color", Constants.NBT.TAG_INT) ? display.getInteger("color") : -1;
    }

    public static void setFrameColor(final ItemStack stack, final int color) {
        stack.getOrCreateSubCompound("display").setInteger("color", color);
    }

    @Nullable
    public static DankNullHandler getHandler(final ItemStack stack) {
        if (!(stack.getItem() instanceof ItemDankNull)) {
            return null;
        }
        final IItemHandler handler = stack.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        return handler instanceof DankNullHandler ? (DankNullHandler) handler : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(final ItemStack stack, @Nullable final World world,
            final List<String> tooltip, final ITooltipFlag advanced) {
        final TextFormatting tierColor = this.tier.getColor();
        final TextFormatting configuredHintColor = Config.ToolTips.Formatting.hintColor;
        final TextFormatting configuredValueColor = Config.ToolTips.Formatting.valueColor;
        final TextFormatting hintColor = configuredHintColor == null ? tierColor : configuredHintColor;
        final TextFormatting valueColor = configuredValueColor == null ? tierColor : configuredValueColor;

        if (this.tier.isCreative()) {
            tooltip.add(TextFormatting.DARK_PURPLE + I18n.format("tooltip.dankVoid.creative"));
        }

        if (DankNullToolTip.displayToolTip(Config.ToolTips.Visibility.Misc.numberOfSlots)) {
            final String slots = DankNullToolTip.formatHintValue(
                    Integer.toString(this.tier.getNumSlots()), valueColor, hintColor);
            tooltip.add(DankNullToolTip.formatHintText(
                    I18n.format("tooltip.dankVoid.numberOfSlots", slots), hintColor));
        }

        if (DankNullToolTip.displayToolTip(Config.ToolTips.Visibility.Misc.itemsPerSlot)) {
            final String maxQuantity = this.tier.isCreative()
                    ? I18n.format("tooltip.dankVoid.value.infinite")
                    : Integer.toString(Config.Client.getCapacity(this.tier));
            final String value = DankNullToolTip.formatHintValue(
                    maxQuantity, valueColor, hintColor);
            tooltip.add(DankNullToolTip.formatHintText(
                    I18n.format("tooltip.dankVoid.itemsPerSlot", value), hintColor));
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(
            final World world, final EntityPlayer player, final EnumHand hand) {
        final ItemStack dank = player.getHeldItem(hand);
        final DankNullHandler handler = getHandler(dank);
        if (handler != null && !player.isSpectator()) {
            final int slot = handler.getSelected();
            final ItemStack selected = getSelectedStack(handler, slot);
            final Item item = selected.getItem();
            final boolean emptyBucket = item == Items.BUCKET && !areBucketInteractionsDisabled(world);
            final boolean angelBlock = !player.isSneaking() && Loader.isModLoaded("extrautils2") && isAngelBlock(item);
            if ((emptyBucket || angelBlock) && this.canPlaceSelected(player, handler, slot, selected)) {
                final ItemStack offered = ItemHandlerHelper.copyStackWithSize(selected, 1);
                final ActionResult<ItemStack> result;
                final int heldSlot = getHeldSlot(player, hand);
                player.inventory.setInventorySlotContents(heldSlot, offered);
                try {
                    result = item.onItemRightClick(world, player, hand);
                } finally {
                    player.inventory.setInventorySlotContents(heldSlot, dank);
                }
                if (result.getType() == EnumActionResult.SUCCESS) {
                    if (angelBlock) {
                        if (!world.isRemote && !player.capabilities.isCreativeMode && !this.tier.isCreative()
                                && offered.isEmpty()) {
                            handler.consumePlacedItem(slot);
                        }
                    } else if (!result.getResult().isEmpty()
                            && !ItemHandlerHelper.canItemStacksStack(selected, result.getResult())) {
                        this.exchangeBucket(player, handler, slot, result.getResult());
                    }
                }
                if (result.getType() != EnumActionResult.PASS) {
                    return ActionResult.newResult(result.getType(), dank);
                }
            }
        }
        if (world.isRemote) {
            requestGuiOpen(player, hand);
        }
        return ActionResult.newResult(EnumActionResult.PASS, dank);
    }

    @Optional.Method(modid = "extrautils2")
    private static boolean isAngelBlock(final Item item) {
        return item instanceof ItemAngelBlock;
    }

    @SideOnly(Side.CLIENT)
    private static void requestGuiOpen(final EntityPlayer player, final EnumHand hand) {
        final Minecraft mc = Minecraft.getMinecraft();
        final int slot = getHeldSlot(player, hand);
        if (mc.currentScreen instanceof GuiContainer) {
            final GuiContainer screen = (GuiContainer) mc.currentScreen;
            PacketHandler.sendToServer(new PacketOpenGui(slot, screen.inventorySlots.windowId));
            return;
        }
        if (mc.currentScreen != null || !player.isSneaking() || !Config.Misc.sneakClickOpening) {
            return;
        }

        if (!player.capabilities.isFlying && !hasCollisionUnderPlayer(player)) {
            final boolean tryingToMove = mc.gameSettings.keyBindForward.isKeyDown()
                    || mc.gameSettings.keyBindBack.isKeyDown()
                    || mc.gameSettings.keyBindLeft.isKeyDown()
                    || mc.gameSettings.keyBindRight.isKeyDown();
            final boolean moving = player.motionX * player.motionX + player.motionZ * player.motionZ > 0.000001D;
            if (tryingToMove || moving) {
                return;
            }
        }
        PacketHandler.sendToServer(new PacketOpenGui(slot));
    }

    private static int getHeldSlot(final EntityPlayer player, final EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? player.inventory.currentItem : OFFHAND_SLOT;
    }

    private static boolean hasCollisionUnderPlayer(final EntityPlayer player) {
        final double feetY = player.getEntityBoundingBox().minY;
        final AxisAlignedBB below = new AxisAlignedBB(player.posX, feetY - player.stepHeight, player.posZ,
                player.posX, feetY, player.posZ).grow(0.001D, 0D, 0.001D);
        return !player.world.getCollisionBoxes(player, below).isEmpty();
    }

    public static boolean canOpenInWorld(final EntityPlayer player) {
        if (!player.isSneaking() || player.openContainer != player.inventoryContainer) {
            return false;
        }
        final double reach = Math.max(0D, player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue()
                - (player.capabilities.isCreativeMode ? 0D : 0.5D));
        final Vec3d eyes = player.getPositionEyes(1F);
        final RayTraceResult hit = player.world.rayTraceBlocks(eyes, eyes.add(player.getLook(1F).scale(reach)),
                false, false, true);
        return hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK;
    }

    public static boolean isDankInventorySlot(final EntityPlayer player, final int slot) {
        return (slot >= 0 && slot < player.inventory.mainInventory.size()) || slot == OFFHAND_SLOT;
    }

    public static void openDank(final EntityPlayer player, final int slot) {
        if (player.world.isRemote || player.isSpectator() || !player.isEntityAlive()
                || !player.inventory.getItemStack().isEmpty() || !player.openContainer.getCanCraft(player)
                || !isDankInventorySlot(player, slot)) {
            return;
        }
        final ItemStack dank = player.inventory.getStackInSlot(slot);
        if (getHandler(dank) == null || player.getCooldownTracker().hasCooldown(dank.getItem())) {
            return;
        }
        player.openGui(DankNull.instance, GUIType.DANKNULL.ordinal(), player.world, slot, 0, 0);
    }

    @Override
    public EnumActionResult onItemUseFirst(final EntityPlayer player, final World world, final BlockPos pos,
            final EnumFacing side, final float hitX, final float hitY, final float hitZ, final EnumHand hand) {
        final ItemStack dank = player.getHeldItem(hand);
        final IBlockState state = world.getBlockState(pos);
        if (player.isSpectator()) {
            return EnumActionResult.PASS;
        }

        if (state.getBlock() == Blocks.CAULDRON && getFrameColor(dank) != -1) {
            final int water = state.getValue(BlockCauldron.LEVEL);
            if (water > 0) {
                if (!world.isRemote) {
                    final NBTTagCompound display = dank.getSubCompound("display");
                    display.removeTag("color");
                    if (display.isEmpty()) {
                        dank.removeSubCompound("display");
                    }
                    Blocks.CAULDRON.setWaterLevel(world, pos, state, water - 1);
                }
                return EnumActionResult.SUCCESS;
            }
        }

        if (areBucketInteractionsDisabled(world)) {
            return EnumActionResult.PASS;
        }
        final TileEntity tile = world.getTileEntity(pos);
        final IFluidHandler tank = tile == null ? null
                : tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
        final DankNullHandler handler = getHandler(dank);
        if (tank == null || handler == null) {
            return EnumActionResult.PASS;
        }

        final int slot = handler.getSelected();
        final ItemStack selected = getSelectedStack(handler, slot);
        if (!this.canPlaceSelected(player, handler, slot, selected)
                || !world.isBlockModifiable(player, pos) || !player.canPlayerEdit(pos, side, selected)) {
            return EnumActionResult.PASS;
        }
        if (!this.transferBucket(player, handler, slot, selected, tank)) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            // Some tanks expose their storage without notifying the world when it changes
            tile.markDirty();
            world.markAndNotifyBlock(pos, world.getChunk(pos), state, world.getBlockState(pos), 3);
        }
        return EnumActionResult.SUCCESS;
    }

    private boolean transferBucket(final EntityPlayer player, final DankNullHandler handler,
            final int slot, final ItemStack selected, final IFluidHandler tank) {
        if (selected.getItem() == Items.BUCKET) {
            return this.fillBucket(player, handler, slot, selected, tank);
        }
        final FluidStack fluid = DankNullHandler.getBucketFluid(selected);
        if (fluid == null || tank.fill(fluid, false) != fluid.amount) {
            return false;
        }
        final FluidActionResult result = FluidUtil.tryEmptyContainer(selected, tank, fluid.amount, player,
                !player.world.isRemote);
        if (!result.isSuccess() || ItemHandlerHelper.canItemStacksStack(selected, result.getResult())) {
            return false;
        }
        this.exchangeBucket(player, handler, slot, result.getResult());
        return true;
    }

    private boolean fillBucket(final EntityPlayer player, final DankNullHandler handler,
            final int slot, final ItemStack selected, final IFluidHandler source) {
        final IFluidHandlerItem bucket = FluidUtil.getFluidHandler(ItemHandlerHelper.copyStackWithSize(selected, 1));
        if (bucket == null) {
            return false;
        }
        final World world = player.world;
        final FluidStack filled = FluidUtil.tryFluidTransfer(bucket, source, Fluid.BUCKET_VOLUME, !world.isRemote);
        if (filled == null || filled.amount != Fluid.BUCKET_VOLUME
                || (world.isRemote && bucket.fill(filled, true) != filled.amount)) {
            return false;
        }
        final ItemStack result = bucket.getContainer();
        if (result.isEmpty() || ItemHandlerHelper.canItemStacksStack(selected, result)) {
            return false;
        }
        if (!world.isRemote) {
            this.exchangeBucket(player, handler, slot, result);
        }
        world.playSound(player, player.posX, player.posY + 0.5, player.posZ,
                filled.getFluid().getFillSound(filled), SoundCategory.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    @Override
    public EnumActionResult onItemUse(final EntityPlayer player, final World world, final BlockPos pos,
            final EnumHand hand, final EnumFacing side, final float hitX, final float hitY, final float hitZ) {
        final ItemStack dank = player.getHeldItem(hand);
        final DankNullHandler handler = getHandler(dank);
        if (handler == null || player.isSpectator()) {
            return EnumActionResult.PASS;
        }

        final int slot = handler.getSelected();
        final ItemStack selected = getSelectedStack(handler, slot);
        final boolean bucketInteractions = !areBucketInteractionsDisabled(world);
        final boolean emptyBucket = bucketInteractions && selected.getItem() == Items.BUCKET;
        final FluidStack fluid = bucketInteractions ? DankNullHandler.getBucketFluid(selected) : null;
        if (fluid == null && !emptyBucket && !(selected.getItem() instanceof ItemBlock)) {
            return EnumActionResult.PASS;
        }
        if (!this.canPlaceSelected(player, handler, slot, selected)) {
            return EnumActionResult.PASS;
        }
        final ItemStack offered = ItemHandlerHelper.copyStackWithSize(selected, 1);
        if (fluid != null || emptyBucket) {
            final IBlockState state = world.getBlockState(pos);
            if (!world.isBlockModifiable(player, pos)) {
                return EnumActionResult.FAIL;
            }
            if (!player.isSneaking() && player.canPlayerEdit(pos, side, offered)) {
                final boolean activated;
                final ItemStack result;
                final int heldSlot = getHeldSlot(player, hand);
                player.inventory.setInventorySlotContents(heldSlot, offered);
                try {
                    activated = state.getBlock().onBlockActivated(world, pos, state, player, hand, side, hitX, hitY,
                            hitZ);
                    result = player.getHeldItem(hand);
                } finally {
                    player.inventory.setInventorySlotContents(heldSlot, dank);
                }
                if (activated) {
                    if (!ItemHandlerHelper.canItemStacksStack(selected, result)) {
                        this.exchangeBucket(player, handler, slot, result);
                    }
                    return EnumActionResult.SUCCESS;
                }
            }
            if (fluid == null) {
                return EnumActionResult.PASS;
            }
            final BlockPos target = pos.offset(side);
            if (!player.canPlayerEdit(target, side, offered)) {
                return EnumActionResult.FAIL;
            }
            final FluidActionResult placed = FluidUtil.tryPlaceFluid(player, world, target, offered, fluid);
            if (!placed.isSuccess()) {
                return EnumActionResult.FAIL;
            }
            this.exchangeBucket(player, handler, slot, placed.getResult());
            return EnumActionResult.SUCCESS;
        }

        final ItemBlock item = (ItemBlock) selected.getItem();
        final Block block = item.getBlock();
        if ((block instanceof BlockCommandBlock || block instanceof BlockStructure) && !player.canUseCommandBlock()) {
            return EnumActionResult.FAIL;
        }
        final int heldSlot = getHeldSlot(player, hand);
        final EnumActionResult result;
        // ItemBlock and its subclasses read the stack from the hand during onItemUse.
        player.inventory.setInventorySlotContents(heldSlot, offered);
        try {
            result = item.onItemUse(player, world, pos, hand, side, hitX, hitY, hitZ);
        } finally {
            player.inventory.setInventorySlotContents(heldSlot, dank);
        }
        if (!world.isRemote && result == EnumActionResult.SUCCESS && !player.capabilities.isCreativeMode
                && !this.tier.isCreative()
                && offered.isEmpty()) {
            handler.consumePlacedItem(slot);
        }
        return result;
    }

    private static boolean areBucketInteractionsDisabled(final World world) {
        return world.isRemote ? Config.Client.areBucketInteractionsDisabled()
                : Config.General.disableBucketInteractions;
    }

    private static ItemStack getSelectedStack(final DankNullHandler handler, final int slot) {
        return slot >= 0 && slot < handler.getSlots() ? handler.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    private boolean canPlaceSelected(final EntityPlayer player, final DankNullHandler handler,
            final int slot, final ItemStack selected) {
        if (!handler.isItemValid(slot, selected)) {
            return false;
        }

        final ItemMode mode = handler.getPlacementMode(selected);
        return player.capabilities.isCreativeMode || (mode != ItemMode.NONE
                && (this.tier.isCreative() || selected.getCount() > mode.getKeepCount()));
    }

    private void exchangeBucket(final EntityPlayer player, final DankNullHandler handler,
            final int slot, final ItemStack result) {
        if (player.world.isRemote || player.capabilities.isCreativeMode || this.tier.isCreative()) {
            return;
        }
        handler.consumePlacedItem(slot);
        final int bucketSlot = handler.findSlot(result);
        final ItemStack remainder = bucketSlot < 0 ? result : handler.insertItem(bucketSlot, result, false);
        if (!remainder.isEmpty() && !player.inventory.addItemStackToInventory(remainder)) {
            player.dropItem(remainder, false);
        }
    }

    @Override
    public IRarity getForgeRarity(final ItemStack stack) {
        return this.tier;
    }

    @Override
    public String getItemStackDisplayName(final ItemStack stack) {
        return Config.Legacy.formatDisplayName(super.getItemStackDisplayName(stack));
    }

    @Override
    public ICapabilityProvider initCapabilities(
            final ItemStack stack, @Nullable final NBTTagCompound nbt) {
        return new DankNullCapabilityProvider(this.tier, stack);
    }

    // don't reset block breaking progress unless it's a completely different item
    // progress would otherwise reset if an item was picked up by the held dank
    @Override
    public boolean shouldCauseBlockBreakReset(
            final ItemStack oldStack,
            final ItemStack newStack) {
        return !oldStack.isItemEqual(newStack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(final ItemStack oldStack, final ItemStack newStack,
            final boolean slotChanged) {
        return !oldStack.isItemEqual(newStack) || slotChanged;
    }
}
