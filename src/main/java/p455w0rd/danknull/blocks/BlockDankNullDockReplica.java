package p455w0rd.danknull.blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.tiles.TileDankNullDockReplica;
import p455w0rd.danknull.core.CreativeTab;
import p455w0rd.danknull.core.GuiHandler;
import p455w0rd.danknull.core.GuiHandler.GUIType;
import p455w0rd.danknull.core.config.Config;
import p455w0rd.danknull.items.ItemDankNullReplica;
import p455w0rd.danknull.util.Tags;

public class BlockDankNullDockReplica extends BlockContainer {

    public static final ResourceLocation REGISTRY_NAME = new ResourceLocation(DankNull.MOD_ID, "danknull_dock_replica");
    public static final double DANK_CENTER_Y = 0.4D;
    public static final double DANK_SCALE = 0.5D;

    private static final double DANK_RADIUS = DANK_SCALE / 2D;
    private static final AxisAlignedBB DANK_BOX = new AxisAlignedBB(0.5D - DANK_RADIUS, DANK_CENTER_Y - DANK_RADIUS,
            0.5D - DANK_RADIUS, 0.5D + DANK_RADIUS, DANK_CENTER_Y + DANK_RADIUS, 0.5D + DANK_RADIUS);
    private static final AxisAlignedBB EMPTY_BOUNDS = box(0, 0, 0, 16, 3, 16);
    private static final AxisAlignedBB OCCUPIED_BOUNDS = EMPTY_BOUNDS.union(DANK_BOX);
    private static final List<AxisAlignedBB> DOCK_BOXES = Collections.unmodifiableList(Arrays.asList(
            box(0, 0, 0, 16, 1, 16), box(4, 1, 4, 12, 2, 12),
            box(4, 2, 3, 12, 3, 4), box(12, 2, 4, 13, 3, 12),
            box(4, 2, 12, 12, 3, 13), box(3, 2, 4, 4, 3, 12)));
    private static final List<AxisAlignedBB> OCCUPIED_BOXES;

    static {
        final List<AxisAlignedBB> boxes = new ArrayList<>(DOCK_BOXES);
        boxes.add(DANK_BOX);
        OCCUPIED_BOXES = Collections.unmodifiableList(boxes);
    }

    public BlockDankNullDockReplica() {
        super(Material.IRON);
        this.setRegistryName(REGISTRY_NAME);
        this.setTranslationKey("dankVoid.dock");
        this.setCreativeTab(CreativeTab.INSTANCE);
        this.setHardness(10F);
        this.setResistance(6000000F);
        this.setHarvestLevel("pickaxe", 0);
        this.useNeighborBrightness = true;
    }

    private static AxisAlignedBB box(final int x1, final int y1, final int z1,
            final int x2, final int y2, final int z2) {
        return new AxisAlignedBB(x1 / 16D, y1 / 16D, z1 / 16D, x2 / 16D, y2 / 16D, z2 / 16D);
    }

    @Nullable
    public static TileDankNullDockReplica getDock(final IBlockAccess world, final BlockPos pos) {
        final TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileDankNullDockReplica ? (TileDankNullDockReplica) tile : null;
    }

    private static boolean hasDank(final IBlockAccess world, final BlockPos pos) {
        final TileDankNullDockReplica dock = getDock(world, pos);
        return dock != null && !dock.getDank().isEmpty();
    }

    public List<AxisAlignedBB> getShape(final IBlockAccess world, final BlockPos pos) {
        return hasDank(world, pos) ? OCCUPIED_BOXES : DOCK_BOXES;
    }

    @Override
    public AxisAlignedBB getBoundingBox(final IBlockState state, final IBlockAccess world, final BlockPos pos) {
        return hasDank(world, pos) ? OCCUPIED_BOUNDS : EMPTY_BOUNDS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addCollisionBoxToList(final IBlockState state, final World world, final BlockPos pos,
            final AxisAlignedBB entityBox, final List<AxisAlignedBB> collisions, @Nullable final Entity entity,
            final boolean actualState) {
        for (final AxisAlignedBB box : this.getShape(world, pos)) {
            addCollisionBoxToList(pos, entityBox, collisions, box);
        }
    }

    @Override
    @Nullable
    public RayTraceResult collisionRayTrace(final IBlockState state, final World world, final BlockPos pos,
            final Vec3d start, final Vec3d end) {
        RayTraceResult nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (final AxisAlignedBB box : this.getShape(world, pos)) {
            final RayTraceResult hit = this.rayTrace(pos, start, end, box);
            if (hit != null) {
                final double hitDistance = start.squareDistanceTo(hit.hitVec);
                if (hitDistance < distance) {
                    nearest = hit;
                    distance = hitDistance;
                }
            }
        }
        return nearest;
    }

    @Override
    public TileEntity createNewTileEntity(final World world, final int metadata) {
        return new TileDankNullDockReplica();
    }

    @Override
    public boolean onBlockActivated(final World world, final BlockPos pos, final IBlockState state,
            final EntityPlayer player, final EnumHand hand, final EnumFacing facing, final float hitX,
            final float hitY, final float hitZ) {
        final TileDankNullDockReplica dock = getDock(world, pos);
        if (dock == null || player.isSpectator() || !world.isBlockModifiable(player, pos)) {
            return false;
        }
        final ItemStack held = player.getHeldItem(hand);
        if (dock.getDank().isEmpty()) {
            if (!(held.getItem() instanceof ItemDankNullReplica) || (!world.isRemote && Config.General.disableDock)) {
                return false;
            }
            if (!world.isRemote) {
                dock.dock(held.splitStack(1));
            }
        } else if (player.isSneaking()) {
            if (!held.isEmpty()) {
                return false;
            }
            if (!world.isRemote) {
                player.setHeldItem(hand, dock.undock());
                dock.notifyDockChanged();
            }
        } else if (hand == EnumHand.MAIN_HAND && dock.canAccessDank()) {
            GuiHandler.launchGui(GUIType.DANKNULL_DOCK_REPLICA, player, world, pos);
        } else {
            return false;
        }
        return true;
    }

    @Override
    public boolean removedByPlayer(final IBlockState state, final World world, final BlockPos pos,
            final EntityPlayer player, final boolean willHarvest) {
        // Keep the tile available until Forge collects the harvest drops.
        if (willHarvest) {
            return true;
        }
        final TileDankNullDockReplica dock = world.isRemote || player.isCreative() ? null : getDock(world, pos);
        final boolean removed = super.removedByPlayer(state, world, pos, player, false);
        if (removed && dock != null && !dock.getDank().isEmpty()) {
            spawnAsEntity(world, pos, dock.undock());
        }
        return removed;
    }

    @Override
    public void harvestBlock(final World world, final EntityPlayer player, final BlockPos pos,
            final IBlockState state, @Nullable final TileEntity tile, final ItemStack tool) {
        super.harvestBlock(world, player, pos, state, tile, tool);
        world.setBlockToAir(pos);
    }

    @Override
    public void onBlockPlacedBy(final World world, final BlockPos pos, final IBlockState state,
            final EntityLivingBase placer, final ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote) {
            final TileDankNullDockReplica dock = getDock(world, pos);
            if (dock != null && !dock.getDank().isEmpty()) {
                dock.notifyDockChanged();
            }
        }
    }

    @Override
    public void getDrops(final NonNullList<ItemStack> drops, final IBlockAccess world, final BlockPos pos,
            final IBlockState state, final int fortune) {
        drops.add(this.getDockStack(world, pos));
    }

    @Override
    public ItemStack getPickBlock(final IBlockState state, final RayTraceResult target, final World world,
            final BlockPos pos, final EntityPlayer player) {
        return this.getDockStack(world, pos);
    }

    private ItemStack getDockStack(final IBlockAccess world, final BlockPos pos) {
        final ItemStack stack = new ItemStack(this);
        final TileDankNullDockReplica dock = getDock(world, pos);
        if (dock != null && !dock.getDank().isEmpty()) {
            final NBTTagCompound data = new NBTTagCompound();
            data.setTag(Tags.DOCKED_STACK, dock.getDank().serializeNBT());
            stack.setTagInfo(Tags.BLOCK_ENTITY_TAG, data);
        }
        return stack;
    }

    @Override
    public void updateTick(final World world, final BlockPos pos, final IBlockState state, final Random random) {
        final TileDankNullDockReplica dock = getDock(world, pos);
        if (dock != null) {
            dock.sortPendingContents();
        }
    }

    @Override
    public EnumBlockRenderType getRenderType(final IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(final IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(final IBlockState state) {
        return false;
    }
}
