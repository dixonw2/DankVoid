package p455w0rd.danknull.client.render;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import p455w0rd.danknull.DankNull;
import p455w0rd.danknull.blocks.BlockDankNullDockReplica;
import p455w0rd.danknull.blocks.tiles.TileDankNullDockReplica;
import p455w0rd.danknull.items.DankItems;

@Mod.EventBusSubscriber(modid = DankNull.MOD_ID, value = Side.CLIENT)
public class TESRDankNullDockReplica extends TileEntitySpecialRenderer<TileDankNullDockReplica> {

    @SubscribeEvent
    public static void registerModel(final ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(DankItems.DANKNULL_DOCK_REPLICA_ITEM, 0,
                new ModelResourceLocation(BlockDankNullDockReplica.REGISTRY_NAME, "inventory"));
        ClientRegistry.bindTileEntitySpecialRenderer(TileDankNullDockReplica.class, new TESRDankNullDockReplica());
    }

    @Override
    public void render(final TileDankNullDockReplica dock, final double x, final double y, final double z,
            final float partialTicks, final int destroyStage, final float alpha) {
        final ItemStack dank = dock.getDank();
        if (!dank.isEmpty()) {
            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(x + 0.5D, y + BlockDankNullDockReplica.DANK_CENTER_Y, z + 0.5D);
                final double scale = BlockDankNullDockReplica.DANK_SCALE;
                GlStateManager.scale(scale, scale, scale);
                final TileEntityItemStackRenderer renderer = dank.getItem().getTileEntityItemStackRenderer();
                if (renderer instanceof DankNullReplicaRenderer) {
                    ((DankNullReplicaRenderer) renderer).renderDocked(dank, dock.getDisplayItem(), dock.isDisplayGhost());
                } else if (MinecraftForgeClient.getRenderPass() == 0) {
                    Minecraft.getMinecraft().getRenderItem().renderItem(dank, TransformType.NONE);
                }
            } finally {
                GlStateManager.popMatrix();
            }
        }
    }

    @SubscribeEvent
    public static void drawOutline(final DrawBlockHighlightEvent event) {
        final RayTraceResult target = event.getTarget();
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        final EntityPlayer player = event.getPlayer();
        final BlockPos pos = target.getBlockPos();
        final Block block = player.world.getBlockState(pos).getBlock();
        if (!(block instanceof BlockDankNullDockReplica) || !player.world.getWorldBorder().contains(pos)) {
            return;
        }

        final float partialTicks = event.getPartialTicks();
        final double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        final double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        final double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
        final List<AxisAlignedBB> shape = ((BlockDankNullDockReplica) block).getShape(player.world, pos);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.glLineWidth(2F);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        try {
            for (final AxisAlignedBB box : shape) {
                RenderGlobal.drawSelectionBoundingBox(box.grow(0.002D).offset(pos).offset(-x, -y, -z),
                        0F, 0F, 0F, 0.4F);
            }
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
        }
        event.setCanceled(true);
    }
}
