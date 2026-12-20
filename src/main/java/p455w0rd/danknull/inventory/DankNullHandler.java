package p455w0rd.danknull.inventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.UniversalBucket;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import p455w0rd.danknull.core.Tags;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.items.DankNullTier;

public class DankNullHandler extends ItemStackHandler {
    private static final int NO_MANUAL_ORDER = -1;

    public final DankNullTier tier;

    private final ItemStack dank;
    private NonNullList<ItemStack> ghosts;
    private int[] manualOrder;
    private int nextManualOrder;
    // TODO: Should extraction/placement modes be combined? Why have different modes
    // because they're logically both extracting?
    private final Map<ItemStack, ItemMode> extractionModes = new LinkedHashMap<>();
    private final Map<ItemStack, ItemMode> placementModes = new LinkedHashMap<>();
    private final List<ItemStack> oreDictEnabledItems = new ArrayList<>();

    private boolean autoSort = true;
    private boolean autoSortPaused = false;
    private boolean autoSortPending = false;
    private int selected = -1;
    private SortMode sortMode = SortMode.MANUAL;

    private NBTTagCompound loadedData;
    private NBTTagCompound syncState;
    private int contentsUpdateDepth;
    private boolean contentsChanged;
    @Nullable
    private Runnable onSaved;

    public DankNullHandler(final DankNullTier tier, final ItemStack dank) {
        super(0);
        this.tier = tier;
        this.dank = dank;
        this.setSize(tier.getNumSlots());
    }

    public void setOnSaved(@Nullable final Runnable onSaved) {
        this.onSaved = onSaved;
    }

    @Override
    public void setSize(final int size) {
        super.setSize(size);
        this.ghosts = NonNullList.withSize(size, ItemStack.EMPTY);
        this.manualOrder = new int[size];
        Arrays.fill(this.manualOrder, NO_MANUAL_ORDER);
        this.nextManualOrder = 0;
    }

    public ItemStack getGhostStack(final int slot) {
        return this.ghosts.get(slot);
    }

    public ItemStack getSlotItem(final int slot) {
        final ItemStack stored = this.getStackInSlot(slot);
        return stored.isEmpty() ? this.getGhostStack(slot) : stored;
    }

    public void forgetGhost(final int slot) {
        if (!this.getGhostStack(slot).isEmpty()) {
            this.clearSlot(slot);
        }
    }

    public void deleteCreativeSlot(final int slot) {
        if (this.tier.isCreative() && !this.getStackInSlot(slot).isEmpty()) {
            this.clearSlot(slot);
        }
    }

    private void clearSlot(final int slot) {
        this.stacks.set(slot, ItemStack.EMPTY);
        this.ghosts.set(slot, ItemStack.EMPTY);
        this.manualOrder[slot] = NO_MANUAL_ORDER;
        if (slot == this.selected) {
            this.selected = -1;
            for (int index = 0; index < this.getSlots(); index++) {
                if (!this.stacks.get(index).isEmpty()) {
                    this.selected = index;
                    if (index > slot) {
                        break;
                    }
                }
            }
        }
        this.compactSlots();
        this.saveData();
    }

    public int getSelected() {
        return this.selected;
    }

    public int findSlot(final ItemStack stack) {
        for (int slot = 0; slot < this.getSlots(); slot++) {
            if (ItemHandlerHelper.canItemStacksStack(this.getSlotItem(slot), stack)) {
                return slot;
            }
        }
        return -1;
    }

    public int getNextSelectedSlot(final boolean forward, final boolean onlyCycleBlocks) {
        if (onlyCycleBlocks) {
            final boolean selectedNonBlock = this.selected >= 0 && this.selected < this.getSlots()
                    && !(this.getSlotItem(this.selected).getItem() instanceof ItemBlock);
            final int block = this.findNextSelectedSlot(selectedNonBlock ? -1 : this.selected,
                    selectedNonBlock || forward, true);
            if (block >= 0) {
                return block;
            }
        }
        return this.findNextSelectedSlot(this.selected, forward, false);
    }

    private int findNextSelectedSlot(final int selected, final boolean forward, final boolean blocksOnly) {
        final int slots = this.getSlots();
        final int start = selected >= 0 && selected < slots ? selected : forward ? -1 : 0;
        for (int offset = 1; offset <= slots; offset++) {
            final int slot = Math.floorMod(start + (forward ? offset : -offset), slots);
            final ItemStack stack = this.getSlotItem(slot);
            if (!stack.isEmpty() && (!blocksOnly || stack.getItem() instanceof ItemBlock)) {
                return slot;
            }
        }
        return -1;
    }

    public void setSelected(int value) {
        if (this.selected != value && value >= 0 && value < this.getSlots()) {
            this.selected = value;
            this.saveData();
        }
    }

    public boolean getAutoSort() {
        return this.autoSort;
    }

    public void setAutoSort(boolean value) {
        if (this.autoSort != value) {
            this.autoSort = value;
            this.autoSortPending = false;
            this.sortAutomatically();
            this.saveData();
        }
    }

    public void setAutoSortPaused(final boolean paused) {
        this.autoSortPaused = paused;
        if (this.hasReadyAutoSort()) {
            this.sortContents();
        }
    }

    public boolean hasReadyAutoSort() {
        return this.autoSortPending && !this.autoSortPaused;
    }

    public SortMode getSortMode() {
        return this.sortMode;
    }

    public void setSortMode(final SortMode value) {
        if (value != null && this.sortMode != value) {
            this.sortMode = value;
            this.sortSlots();
            this.saveData();
        }
    }

    public ItemMode getExtractionMode(final ItemStack stack) {
        return getMode(this.extractionModes, stack);
    }

    public ItemMode getPlacementMode(final ItemStack stack) {
        return getMode(this.placementModes, stack);
    }

    public static boolean supportsPlacement(final ItemStack stack) {
        return Block.getBlockFromItem(stack.getItem()) != Blocks.AIR
                || stack.getItem() == Items.BUCKET || getBucketFluid(stack) != null;
    }

    @Nullable
    public static FluidStack getBucketFluid(final ItemStack stack) {
        final Item item = stack.getItem();
        return item == Items.WATER_BUCKET || item == Items.LAVA_BUCKET || item instanceof UniversalBucket
                ? FluidUtil.getFluidContained(stack)
                : null;
    }

    public void cycleExtractionMode(final ItemStack stack, final boolean forward) {
        this.cycleMode(this.extractionModes, stack, forward);
    }

    public void cyclePlacementMode(final ItemStack stack, final boolean forward) {
        if (supportsPlacement(stack)) {
            this.cycleMode(this.placementModes, stack, forward);
        }
    }

    public void cycleSortMode(final boolean forward) {
        this.setSortMode(this.sortMode.cycle(forward));
    }

    public void moveManualSlot(final int source, final int destination) {
        if (this.sortMode != SortMode.MANUAL || source == destination
                || source < 0 || source >= this.getSlots() || destination < 0 || destination >= this.getSlots()) {
            return;
        }

        final List<Integer> order = new ArrayList<>();
        for (int slot = 0; slot < this.getSlots() && !this.getSlotItem(slot).isEmpty(); slot++) {
            order.add(slot);
        }
        final int target = Math.min(destination, order.size() - 1);
        if (source >= order.size() || source == target) {
            return;
        }

        order.add(target, order.remove(source));
        for (int slot = 0; slot < order.size(); slot++) {
            this.manualOrder[order.get(slot)] = slot;
        }
        this.nextManualOrder = order.size();
        this.sortContents();
    }

    public void sortContents() {
        if (this.sortSlots()) {
            this.saveData();
        }
    }

    private void sortAutomatically() {
        if (this.autoSort) {
            this.sortSlots();
        }
    }

    private boolean sortSlots() {
        this.autoSortPending = false;
        final Comparator<Integer> comparator = this.getSortComparator();
        int occupied = 0;
        boolean sorted = true;
        while (occupied < this.getSlots() && !this.getSlotItem(occupied).isEmpty()) {
            if (sorted && occupied > 0 && comparator.compare(occupied - 1, occupied) > 0) {
                sorted = false;
            }
            occupied++;
        }
        if (sorted) {
            return false;
        }

        final List<Integer> order = new ArrayList<>(occupied);
        for (int slot = 0; slot < occupied; slot++) {
            order.add(slot);
        }
        order.sort(comparator);
        final List<ItemStack> stored = new ArrayList<>(this.stacks);
        final List<ItemStack> ghosts = new ArrayList<>(this.ghosts);
        final int[] previousManualOrder = this.manualOrder.clone();
        final int previousSelected = this.selected;

        for (int slot = 0; slot < order.size(); slot++) {
            final int source = order.get(slot);
            this.stacks.set(slot, stored.get(source));
            this.ghosts.set(slot, ghosts.get(source));
            this.manualOrder[slot] = previousManualOrder[source];
            if (source == previousSelected) {
                this.selected = slot;
            }
        }
        return true;
    }

    private Comparator<Integer> getSortComparator() {
        if (this.sortMode == SortMode.MANUAL) {
            return Comparator.comparingInt(slot -> this.manualOrder[slot]);
        }

        final Comparator<Integer> byName = Comparator.comparing(
                slot -> TextFormatting.getTextWithoutFormattingCodes(this.getSlotItem(slot).getDisplayName()),
                String.CASE_INSENSITIVE_ORDER);
        final Map<String, ModContainer> mods = Loader.instance().getIndexedModList();
        final Comparator<Integer> byMod = Comparator.comparing(slot -> getModName(this.getSlotItem(slot), mods),
                String.CASE_INSENSITIVE_ORDER);
        final Comparator<Integer> byNameThenMod = byName.thenComparing(byMod);

        if (this.sortMode == SortMode.QUANTITY) {
            return Comparator.comparingInt((Integer slot) -> this.stacks.get(slot).getCount())
                    .reversed().thenComparing(byNameThenMod);
        }

        return this.sortMode == SortMode.MOD
                ? byMod.thenComparing(byName)
                : byNameThenMod;
    }

    private static String getModName(final ItemStack stack, final Map<String, ModContainer> mods) {
        final ResourceLocation name = stack.getItem().getRegistryName();
        final String modId = name == null ? "" : name.getNamespace();
        final ModContainer mod = mods.get(modId);
        return mod == null ? modId : mod.getName();
    }

    private void cycleMode(final Map<ItemStack, ItemMode> modes, final ItemStack stack, final boolean forward) {
        final Map.Entry<ItemStack, ItemMode> entry = findMode(modes, stack);
        final ItemMode nextMode = (entry == null ? ItemMode.ALL : entry.getValue()).cycle(forward);
        if (entry == null) {
            modes.put(ItemHandlerHelper.copyStackWithSize(stack, 1), nextMode);
        } else if (nextMode == ItemMode.ALL) {
            modes.remove(entry.getKey());
        } else {
            entry.setValue(nextMode);
        }
        this.saveData();
    }

    private static ItemMode getMode(final Map<ItemStack, ItemMode> modes, final ItemStack stack) {
        final Map.Entry<ItemStack, ItemMode> entry = findMode(modes, stack);
        return entry == null ? ItemMode.ALL : entry.getValue();
    }

    @Nullable
    private static Map.Entry<ItemStack, ItemMode> findMode(final Map<ItemStack, ItemMode> modes,
            final ItemStack stack) {
        for (final Map.Entry<ItemStack, ItemMode> entry : modes.entrySet()) {
            if (ItemHandlerHelper.canItemStacksStack(entry.getKey(), stack)) {
                return entry;
            }
        }
        return null;
    }

    public boolean isOreDictEnabled(final ItemStack stack) {
        for (final ItemStack enabled : this.oreDictEnabledItems) {
            if (ItemHandlerHelper.canItemStacksStack(enabled, stack)) {
                return true;
            }
        }
        return false;
    }

    public void toggleOreDict(final ItemStack stack) {
        if (Config.General.getOreDict().getNames(stack).isEmpty()) {
            return;
        }
        if (!this.oreDictEnabledItems.removeIf(enabled -> ItemHandlerHelper.canItemStacksStack(enabled, stack))) {
            this.oreDictEnabledItems.add(ItemHandlerHelper.copyStackWithSize(stack, 1));
        }
        this.saveData();
    }

    private boolean canConvertOre(final ItemStack stored, final List<String> incomingOreNames) {
        if (!incomingOreNames.isEmpty() && this.isOreDictEnabled(stored) && this.isItemValid(0, stored)) {
            for (final String oreName : Config.General.getOreDict().getNames(stored)) {
                if (incomingOreNames.contains(oreName)) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<Integer> findInsertionSlots(final ItemStack stack) {
        final List<Integer> slots = new ArrayList<>();
        if (!this.isItemValid(0, stack)) {
            return slots;
        }

        final List<String> oreNames = Config.General.getOreDict().getNames(stack);
        for (int slot = 0; slot < this.getSlots(); slot++) {
            final ItemStack stored = this.getSlotItem(slot);
            if (stored.isEmpty()) {
                break;
            }
            if (ItemHandlerHelper.canItemStacksStack(stored, stack)) {
                slots.add(0, slot);
            } else if (this.canConvertOre(stored, oreNames)) {
                slots.add(slot);
            }
        }
        return slots;
    }

    public ItemStack insertIntoMatchingSlots(final List<Integer> slots, final ItemStack stack) {
        ItemStack remaining = stack;
        this.beginContentsUpdate();
        try {
            for (final int slot : slots) {
                remaining = this.insertItem(slot, remaining, false);
                if (remaining.isEmpty()) {
                    break;
                }
            }
        } finally {
            this.endContentsUpdate();
        }
        return remaining;
    }

    public boolean canInsertIntoSlot(final int slot, final ItemStack stack) {
        if (!this.isItemValid(slot, stack)) {
            return false;
        }

        this.validateSlotIndex(slot);
        if (!this.isOccupiedOrFirstEmpty(slot)) {
            return false;
        }
        final ItemStack stored = this.getSlotItem(slot);
        if (!stored.isEmpty()) {
            return ItemHandlerHelper.canItemStacksStack(stored, stack)
                    || this.canConvertOre(stored, Config.General.getOreDict().getNames(stack));
        }

        for (int index = 0; index < this.getSlots(); index++) {
            if (ItemHandlerHelper.canItemStacksStack(this.getSlotItem(index), stack)) {
                return false;
            }
        }

        return true;
    }

    public void loadInventory() {
        final NBTTagCompound root = this.dank.getTagCompound();
        final NBTTagCompound data = root != null && root.hasKey(Tags.DATA_TAG, Constants.NBT.TAG_COMPOUND)
                ? root.getCompoundTag(Tags.DATA_TAG)
                : null;
        // Forge can replace a stack's NBT after the placement event accepts or cancels
        // a block.
        if (data != this.loadedData) {
            this.loadedData = data;
            this.deserializeNBT(data == null ? new NBTTagCompound() : data);
        }
    }

    public ItemStack insertAndVoidOverflow(final ItemStack stack) {
        return this.insertAndVoidOverflow(stack, -1);
    }

    public ItemStack insertAndVoidOverflow(final ItemStack stack, final int clickedSlot) {
        if (!this.isItemValid(0, stack)) {
            return stack;
        }

        final List<Integer> matchingSlots = this.findInsertionSlots(stack);
        if (!matchingSlots.isEmpty()) {
            final boolean seedVariant = clickedSlot >= 0 && this.getSlotItem(clickedSlot).isEmpty()
                    && !ItemHandlerHelper.canItemStacksStack(this.getSlotItem(matchingSlots.get(0)), stack);
            if (!seedVariant) {
                this.insertIntoMatchingSlots(matchingSlots, stack);
                return ItemStack.EMPTY;
            }
        }

        for (int slot = 0; slot < this.getSlots(); slot++) {
            if (this.getSlotItem(slot).isEmpty()) {
                super.insertItem(slot, stack, false);
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    @Override
    public int getSlotLimit(final int slot) {
        return Config.General.Capacity.getMax(this.tier);
    }

    public void consumePlacedItem(final int slot) {
        final ItemStack stored = this.getStackInSlot(slot);
        this.autoSortPending = false;
        this.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(stored, stored.getCount() - 1));
    }

    @Override
    protected int getStackLimit(final int slot, final ItemStack stack) {
        return this.getSlotLimit(slot);
    }

    @Override
    public ItemStack extractItem(final int slot, final int amount, final boolean simulate) {
        return this.extractItem(slot, amount, simulate, false);
    }

    public ItemStack extractItemForTransfer(final int slot, final int amount) {
        return this.extractItem(slot, amount, false, this.autoSortPaused);
    }

    public ItemStack extractItemForAutomation(final int slot, final int amount, final boolean simulate) {
        return this.extractItem(slot, amount, simulate, true);
    }

    private ItemStack extractItem(final int slot, final int amount, final boolean simulate, final boolean deferSort) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }

        final ItemStack stored = this.getStackInSlot(slot);
        if (stored.isEmpty()) {
            return ItemStack.EMPTY;
        }

        final int available = stored.getCount() - this.getExtractionMode(stored).getKeepCount();
        final int toExtract = Math.min(Math.min(amount, stored.getMaxStackSize()), available);
        if (toExtract <= 0) {
            return ItemStack.EMPTY;
        }
        if (this.tier.isCreative()) {
            return ItemHandlerHelper.copyStackWithSize(stored, toExtract);
        }
        final int remaining = stored.getCount() - toExtract;
        final ItemStack extracted = simulate || remaining > 0
                ? ItemHandlerHelper.copyStackWithSize(stored, toExtract)
                : stored;
        if (simulate) {
            return extracted;
        }

        this.autoSortPending = this.autoSort && deferSort;
        this.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(stored, remaining));
        return extracted;
    }

    @Override
    public void setStackInSlot(final int slot, final ItemStack stack) {
        final ItemStack stored = this.getStackInSlot(slot);
        final boolean empty = stack.isEmpty();
        if (empty && !stored.isEmpty()) {
            this.ghosts.set(slot, ItemHandlerHelper.copyStackWithSize(stored, 1));
        }
        super.setStackInSlot(slot, empty ? ItemStack.EMPTY : stack);
    }

    @Override
    public ItemStack insertItem(final int slot, final ItemStack stack,
            final boolean simulate) {
        if (!this.canInsertIntoSlot(slot, stack)) {
            return stack;
        }

        return this.insertMatchingSlot(slot, stack, simulate);
    }

    public boolean canInsertFromAutomation(final int slot, final ItemStack stack) {
        return this.isItemValid(slot, stack) && ItemHandlerHelper.canItemStacksStack(this.getSlotItem(slot), stack);
    }

    public ItemStack insertItemFromAutomation(final int slot, final ItemStack stack, final boolean simulate) {
        if (!this.canInsertFromAutomation(slot, stack)) {
            return stack;
        }
        this.beginContentsUpdate();
        try {
            super.insertItem(slot, stack, simulate);
            return ItemStack.EMPTY;
        } finally {
            if (this.contentsChanged && this.autoSort) {
                this.autoSortPending = true;
            }
            this.endContentsUpdate();
        }
    }

    private ItemStack insertMatchingSlot(final int slot, final ItemStack stack, final boolean simulate) {
        final ItemStack stored = this.getSlotItem(slot);
        if (stored.isEmpty() || ItemHandlerHelper.canItemStacksStack(stored, stack)) {
            return super.insertItem(slot, stack, simulate);
        }

        final ItemStack converted = ItemHandlerHelper.copyStackWithSize(stored, stack.getCount());
        final ItemStack remainder = super.insertItem(slot, converted, simulate);
        return remainder.getCount() == stack.getCount()
                ? stack
                : ItemHandlerHelper.copyStackWithSize(stack, remainder.getCount());
    }

    @Override
    public boolean isItemValid(final int slot, final ItemStack stack) {
        if (stack.isEmpty() || stack == this.dank) {
            return false;
        }
        final Config.ItemFilter filter = FMLCommonHandler.instance().getEffectiveSide().isClient()
                ? Config.Client.getItemFilter()
                : Config.General.getItemFilter();
        return filter.allows(stack);
    }

    private boolean isOccupiedOrFirstEmpty(final int slot) {
        return slot == 0 || !this.getSlotItem(slot - 1).isEmpty();
    }

    public void markSlotChanged(final int slot) {
        this.validateSlotIndex(slot);
        this.onContentsChanged(slot);
    }

    @Override
    protected void onContentsChanged(final int slot) {
        final ItemStack stored = this.stacks.get(slot);
        if (!stored.isEmpty()) {
            if (this.tier.isCreative() && stored.getCount() != Integer.MAX_VALUE) {
                this.stacks.set(slot, ItemHandlerHelper.copyStackWithSize(stored, Integer.MAX_VALUE));
            }
            this.ghosts.set(slot, ItemStack.EMPTY);
            if (this.selected == -1) {
                this.selected = slot;
            }
        }
        if (this.getSlotItem(slot).isEmpty()) {
            if (this.manualOrder[slot] != NO_MANUAL_ORDER) {
                this.manualOrder[slot] = NO_MANUAL_ORDER;
                this.compactSlots();
            }
        } else if (this.manualOrder[slot] == NO_MANUAL_ORDER) {
            this.manualOrder[slot] = this.nextManualOrder++;
        }

        this.contentsChanged = true;
        this.finishContentsUpdate();
    }

    // Keep slot indices stable until an operation that visits multiple slots
    // finishes.
    public void beginContentsUpdate() {
        this.contentsUpdateDepth++;
    }

    public void endContentsUpdate() {
        this.endContentsUpdate(false);
    }

    public void endContentsUpdate(final boolean respectAutoSortPause) {
        this.contentsUpdateDepth--;
        if (respectAutoSortPause && this.contentsChanged && this.autoSort && this.autoSortPaused) {
            this.autoSortPending = true;
        }
        this.finishContentsUpdate();
    }

    private void finishContentsUpdate() {
        if (this.contentsUpdateDepth != 0 || !this.contentsChanged) {
            return;
        }
        this.contentsChanged = false;
        if (!this.autoSortPending && FMLCommonHandler.instance().getEffectiveSide().isServer()) {
            this.sortAutomatically();
        }
        this.saveData();
    }

    @Override
    public NBTTagCompound serializeNBT() {
        final NBTTagCompound nbt = new NBTTagCompound();
        final NBTTagList items = new NBTTagList();
        final NBTTagList ghostItems = new NBTTagList();

        for (int slot = 0; slot < this.getSlots(); slot++) {
            final boolean ghost = this.stacks.get(slot).isEmpty();
            final ItemStack stored = this.getSlotItem(slot);
            if (stored.isEmpty()) {
                continue;
            }

            final ItemStack copy = stored.copy();
            copy.setCount(1);

            final NBTTagCompound item = new NBTTagCompound();
            copy.writeToNBT(item);
            item.setInteger("Slot", slot);
            item.setInteger("Count", stored.getCount());
            item.setInteger(Tags.MANUAL_ORDER, this.manualOrder[slot]);

            (ghost ? ghostItems : items).appendTag(item);
        }

        if (!items.isEmpty()) {
            nbt.setTag(Tags.DANK_NULL_INVENTORY, items);
        }
        if (!ghostItems.isEmpty()) {
            nbt.setTag(Tags.GHOST_ITEMS, ghostItems);
        }

        writeModes(nbt, Tags.EXTRACTION_MODES, this.extractionModes);
        writeModes(nbt, Tags.PLACEMENT_MODES, this.placementModes);
        if (!this.oreDictEnabledItems.isEmpty()) {
            final NBTTagList enabledItems = new NBTTagList();
            for (final ItemStack stack : this.oreDictEnabledItems) {
                enabledItems.appendTag(stack.serializeNBT());
            }
            nbt.setTag(Tags.ORE_DICT_ENABLED_ITEMS, enabledItems);
        }
        nbt.setInteger(Tags.SELECTED_INDEX, this.selected);
        nbt.setBoolean(Tags.AUTO_SORT, this.autoSort);
        if (this.sortMode != SortMode.MANUAL) {
            nbt.setString(Tags.SORT_MODE, this.sortMode.name());
        }
        return nbt;
    }

    @Override
    public void deserializeNBT(final NBTTagCompound nbt) {
        this.syncState = null;
        this.setSize(this.tier.getNumSlots());

        readSlots(nbt.getTagList(Tags.DANK_NULL_INVENTORY, Constants.NBT.TAG_COMPOUND), this.stacks);
        readSlots(nbt.getTagList(Tags.GHOST_ITEMS, Constants.NBT.TAG_COMPOUND), this.ghosts);

        this.selected = nbt.hasKey(Tags.SELECTED_INDEX, Constants.NBT.TAG_INT)
                ? nbt.getInteger(Tags.SELECTED_INDEX)
                : -1;
        this.autoSort = nbt.getBoolean(Tags.AUTO_SORT);
        this.sortMode = SortMode.fromName(nbt.getString(Tags.SORT_MODE));

        readModes(nbt, Tags.EXTRACTION_MODES, this.extractionModes);
        readModes(nbt, Tags.PLACEMENT_MODES, this.placementModes);
        this.readOreDictEnabledItems(nbt);
        this.compactSlots();
        this.onLoad();
    }

    private void readSlots(final NBTTagList items, final NonNullList<ItemStack> slots) {
        for (int i = 0; i < items.tagCount(); i++) {
            final NBTTagCompound item = items.getCompoundTagAt(i);
            final int slot = item.getInteger("Slot");

            if (slot >= 0 && slot < slots.size()) {
                if (item.hasKey("id", Constants.NBT.TAG_STRING)) {
                    final ItemStack stack = new ItemStack(item);
                    final int count = item.getInteger("Count");
                    stack.setCount(this.tier.isCreative() && slots == this.stacks && count > 0
                            ? Integer.MAX_VALUE
                            : count);
                    slots.set(slot, stack);
                    final int order = item.hasKey(Tags.MANUAL_ORDER, Constants.NBT.TAG_INT)
                            ? item.getInteger(Tags.MANUAL_ORDER)
                            : NO_MANUAL_ORDER;
                    this.manualOrder[slot] = order >= 0 && order < Integer.MAX_VALUE ? order : slot;
                    this.nextManualOrder = Math.max(this.nextManualOrder, this.manualOrder[slot] + 1);
                } else {
                    slots.set(slot, ItemStack.EMPTY);
                    if (this.getSlotItem(slot).isEmpty()) {
                        this.manualOrder[slot] = NO_MANUAL_ORDER;
                    }
                }
            }
        }
    }

    // Treat this snapshot as read-only. The container keeps the last one it sent.
    public NBTTagCompound getSyncState() {
        if (this.syncState == null) {
            this.syncState = this.serializeNBT();
        }
        return this.syncState;
    }

    public static NBTTagCompound getSyncChanges(final NBTTagCompound previous, final NBTTagCompound current) {
        final NBTTagCompound changes = new NBTTagCompound();
        writeSlotChanges(changes, Tags.DANK_NULL_INVENTORY, previous, current);
        writeSlotChanges(changes, Tags.GHOST_ITEMS, previous, current);
        writeModeChanges(changes, Tags.EXTRACTION_MODES, previous, current);
        writeModeChanges(changes, Tags.PLACEMENT_MODES, previous, current);
        writeModeChanges(changes, Tags.ORE_DICT_ENABLED_ITEMS, previous, current);
        if (previous.getInteger(Tags.SELECTED_INDEX) != current.getInteger(Tags.SELECTED_INDEX)) {
            changes.setInteger(Tags.SELECTED_INDEX, current.getInteger(Tags.SELECTED_INDEX));
        }
        final String sortMode = current.getString(Tags.SORT_MODE);
        if (!sortMode.equals(previous.getString(Tags.SORT_MODE))) {
            // An empty string resets the client's sort mode to MANUAL.
            changes.setString(Tags.SORT_MODE, sortMode);
        }

        final boolean autoSort = current.getBoolean(Tags.AUTO_SORT);
        if (autoSort != previous.getBoolean(Tags.AUTO_SORT)) {
            changes.setBoolean(Tags.AUTO_SORT, autoSort);
        }

        return changes;
    }

    private static void writeSlotChanges(final NBTTagCompound changes, final String key,
            final NBTTagCompound previous, final NBTTagCompound current) {
        final Map<Integer, NBTTagCompound> previousSlots = new LinkedHashMap<>();
        final NBTTagList before = previous.getTagList(key, Constants.NBT.TAG_COMPOUND);
        for (int index = 0; index < before.tagCount(); index++) {
            final NBTTagCompound item = before.getCompoundTagAt(index);
            previousSlots.put(item.getInteger("Slot"), item);
        }

        final NBTTagList changed = new NBTTagList();
        final NBTTagList after = current.getTagList(key, Constants.NBT.TAG_COMPOUND);
        for (int index = 0; index < after.tagCount(); index++) {
            final NBTTagCompound item = after.getCompoundTagAt(index);
            if (!item.equals(previousSlots.remove(item.getInteger("Slot")))) {
                changed.appendTag(item);
            }
        }
        for (final int slot : previousSlots.keySet()) {
            // An entry with only a slot index clears that slot.
            final NBTTagCompound cleared = new NBTTagCompound();
            cleared.setInteger("Slot", slot);
            changed.appendTag(cleared);
        }
        if (!changed.isEmpty()) {
            changes.setTag(key, changed);
        }
    }

    private static void writeModeChanges(final NBTTagCompound changes, final String key,
            final NBTTagCompound previous, final NBTTagCompound current) {
        final NBTTagList modes = current.getTagList(key, Constants.NBT.TAG_COMPOUND);
        if (!modes.equals(previous.getTagList(key, Constants.NBT.TAG_COMPOUND))) {
            changes.setTag(key, modes);
        }
    }

    public void applySync(final NBTTagCompound update, final boolean full) {
        if (full) {
            this.deserializeNBT(update);
        } else {
            readSlots(update.getTagList(Tags.DANK_NULL_INVENTORY, Constants.NBT.TAG_COMPOUND), this.stacks);
            readSlots(update.getTagList(Tags.GHOST_ITEMS, Constants.NBT.TAG_COMPOUND), this.ghosts);
            if (update.hasKey(Tags.SELECTED_INDEX, Constants.NBT.TAG_INT)) {
                this.selected = update.getInteger(Tags.SELECTED_INDEX);
            }
            if (update.hasKey(Tags.SORT_MODE, Constants.NBT.TAG_STRING)) {
                this.sortMode = SortMode.fromName(update.getString(Tags.SORT_MODE));
            }
            if (update.hasKey(Tags.EXTRACTION_MODES, Constants.NBT.TAG_LIST)) {
                readModes(update, Tags.EXTRACTION_MODES, this.extractionModes);
            }
            if (update.hasKey(Tags.PLACEMENT_MODES, Constants.NBT.TAG_LIST)) {
                readModes(update, Tags.PLACEMENT_MODES, this.placementModes);
            }
            if (update.hasKey(Tags.ORE_DICT_ENABLED_ITEMS, Constants.NBT.TAG_LIST)) {
                this.readOreDictEnabledItems(update);
            }
            if (update.hasKey(Tags.AUTO_SORT, Constants.NBT.TAG_BYTE)) {
                this.autoSort = update.getBoolean(Tags.AUTO_SORT);
            }
        }
        this.saveData();
    }

    private static void writeModes(final NBTTagCompound nbt, final String key, final Map<ItemStack, ItemMode> modes) {
        if (modes.isEmpty()) {
            return;
        }

        final NBTTagList entries = new NBTTagList();
        for (final Map.Entry<ItemStack, ItemMode> mode : modes.entrySet()) {
            final NBTTagCompound entry = new NBTTagCompound();
            entry.setTag(Tags.STACK, mode.getKey().serializeNBT());
            entry.setString(Tags.MODE, mode.getValue().name());
            entries.appendTag(entry);
        }
        nbt.setTag(key, entries);
    }

    private static void readModes(final NBTTagCompound nbt, final String key, final Map<ItemStack, ItemMode> modes) {
        modes.clear();
        final boolean placement = Tags.PLACEMENT_MODES.equals(key);
        final NBTTagList entries = nbt.getTagList(key, Constants.NBT.TAG_COMPOUND);
        for (int index = 0; index < entries.tagCount(); index++) {
            final NBTTagCompound entry = entries.getCompoundTagAt(index);
            final ItemStack stack = new ItemStack(entry.getCompoundTag(Tags.STACK));
            if (stack.isEmpty() || (placement && !supportsPlacement(stack))
                    || !entry.hasKey(Tags.MODE, Constants.NBT.TAG_STRING)) {
                continue;
            }

            final ItemMode mode = ItemMode.fromName(entry.getString(Tags.MODE));
            final Map.Entry<ItemStack, ItemMode> existing = findMode(modes, stack);
            if (mode == ItemMode.ALL) {
                if (existing != null) {
                    modes.remove(existing.getKey());
                }
            } else if (existing == null) {
                modes.put(ItemHandlerHelper.copyStackWithSize(stack, 1), mode);
            } else {
                existing.setValue(mode);
            }
        }
    }

    private void readOreDictEnabledItems(final NBTTagCompound nbt) {
        this.oreDictEnabledItems.clear();
        final NBTTagList entries = nbt.getTagList(Tags.ORE_DICT_ENABLED_ITEMS, Constants.NBT.TAG_COMPOUND);
        for (int index = 0; index < entries.tagCount(); index++) {
            final ItemStack stack = new ItemStack(entries.getCompoundTagAt(index));
            if (!stack.isEmpty()) {
                this.oreDictEnabledItems.add(ItemHandlerHelper.copyStackWithSize(stack, 1));
            }
        }
    }

    private void compactSlots() {
        int destination = 0;
        int selectedDestination = -1;
        for (int slot = 0; slot < this.getSlots(); slot++) {
            final ItemStack stack = this.stacks.get(slot);
            final ItemStack ghost = stack.isEmpty() ? this.ghosts.get(slot) : ItemStack.EMPTY;
            if (stack.isEmpty() && ghost.isEmpty()) {
                continue;
            }

            if (slot != destination) {
                this.stacks.set(destination, stack);
                this.stacks.set(slot, ItemStack.EMPTY);
                this.ghosts.set(slot, ItemStack.EMPTY);
                this.manualOrder[destination] = this.manualOrder[slot];
                this.manualOrder[slot] = NO_MANUAL_ORDER;
            }
            this.ghosts.set(destination, ghost);

            if (slot == this.selected) {
                selectedDestination = destination;
            }

            destination++;
        }

        this.selected = selectedDestination;
    }

    private void saveData() {
        if (!this.dank.hasTagCompound()) {
            this.dank.setTagCompound(new NBTTagCompound());
        }

        final NBTTagCompound root = this.dank.getTagCompound();
        final NBTTagCompound data = root.getCompoundTag(Tags.DATA_TAG).copy();

        data.removeTag(Tags.DANK_NULL_INVENTORY);
        data.removeTag(Tags.GHOST_ITEMS);
        data.removeTag(Tags.EXTRACTION_MODES);
        data.removeTag(Tags.PLACEMENT_MODES);
        data.removeTag(Tags.ORE_DICT_ENABLED_ITEMS);
        data.removeTag(Tags.SORT_MODE);
        this.syncState = this.serializeNBT();

        // remove old data from previous versions
        data.removeTag("selectedIndex");
        data.removeTag("InsertionOrder");
        data.removeTag("SortModeInitialized");
        data.removeTag("AutoSortDefault");

        data.merge(this.syncState);

        root.setTag(Tags.DATA_TAG, data);
        this.loadedData = data;
        if (this.onSaved != null) {
            this.onSaved.run();
        }
    }

    public enum ItemMode {
        ALL(0),
        ALL_BUT_1(1),
        ALL_BUT_16(16),
        ALL_BUT_64(64),
        NONE(Integer.MAX_VALUE);

        private static final ItemMode[] VALUES = values();

        private final int keepCount;

        ItemMode(final int keepCount) {
            this.keepCount = keepCount;
        }

        public int getKeepCount() {
            return this.keepCount;
        }

        private ItemMode cycle(final boolean forward) {
            return VALUES[Math.floorMod(this.ordinal() + (forward ? 1 : -1), VALUES.length)];
        }

        private static ItemMode fromName(final String name) {
            for (final ItemMode mode : VALUES) {
                if (mode.name().equals(name)) {
                    return mode;
                }
            }
            return ALL;
        }
    }

    public enum SortMode {

        MANUAL("tooltip.dankVoid.mode.manual"),
        MOD("tooltip.dankVoid.mode.mod"),
        NAME("tooltip.dankVoid.mode.name"),
        QUANTITY("tooltip.dankVoid.mode.quantity");

        private static final SortMode[] VALUES = values();
        private final String translationKey;

        SortMode(final String translationKey) {
            this.translationKey = translationKey;
        }

        private SortMode cycle(final boolean forward) {
            return VALUES[Math.floorMod(this.ordinal() + (forward ? 1 : -1), VALUES.length)];
        }

        public String getTranslationKey() {
            return this.translationKey;
        }

        private static SortMode fromName(final String name) {
            for (final SortMode mode : VALUES) {
                if (mode.name().equals(name)) {
                    return mode;
                }
            }
            return MANUAL;
        }
    }
}
