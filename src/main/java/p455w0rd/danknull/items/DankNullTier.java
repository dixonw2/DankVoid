package p455w0rd.danknull.items;

import java.util.Locale;

import org.apache.commons.lang3.StringUtils;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.IRarity;
import p455w0rd.danknull.DankNull;

public enum DankNullTier implements IRarity {

    REDSTONE(TextFormatting.RED),
    LAPIS(TextFormatting.BLUE),
    IRON(TextFormatting.WHITE),
    GOLD(TextFormatting.YELLOW),
    DIAMOND(TextFormatting.AQUA),
    EMERALD(TextFormatting.GREEN),
    CREATIVE(TextFormatting.LIGHT_PURPLE);

    /**
     * The tier's capitalized name
     */
    public final String NAME = StringUtils.capitalize(this.name().toLowerCase());

    private final TextFormatting color;
    private final String rarityName;

    DankNullTier(final TextFormatting color) {
        this.color = color;
        this.rarityName = "dn:" + this.name().toLowerCase(Locale.ROOT);
    }

    private final int PLAYER_INVENTORY_HEIGHT = 140;
    private final int ROW_HEIGHT = 20;

    private static final int[] OPAQUE_HEX_COLORS = new int[] {
            0xFFEC4848,
            0xFF4885EC,
            0xFFFFFFFF,
            0xFFFFFF00,
            0xFF00FFFF,
            0xFF17FF6D,
            0xFF8F15D4,
            0x0
    };
    private static final int[] HEX_COLORS = new int[] {
            0x99EC4848,
            0x994885EC,
            0x99FFFFFF,
            0x99FFFF00,
            0x9900FFFF,
            0x9917FF6D,
            0x998F15D4,
            0x0
    };
    public static DankNullTier[] VALUES = values();

    /**
     * Gets the registry name for the dank using the
     * {@link #getUnlocalizedNameForDankNull unlocalized name}
     * 
     * @return ResourceLocation for the dank registry name
     */
    public ResourceLocation getDankNullRegistryName() {
        return new ResourceLocation(DankNull.MOD_ID, this.getUnlocalizedNameForDankNull());
    }

    /**
     * Gets the registry name for the dank panel using the
     * {@link #getUnlocalizedNameForPanel unlocalized name}
     * 
     * @return ResourceLocation for the dank panel registry name
     */
    public ResourceLocation getDankNullPanelRegistryName() {
        return new ResourceLocation(DankNull.MOD_ID, this.getUnlocalizedNameForDankNullPanel());
    }

    /**
     * Gets the name of the dank for the tier in the form of
     * {@code dank_null_<tierOrdinal>}. Ordinal remains in use for backwards
     * compatibility.
     * 
     * @return unlocalized name of dank for the tier
     */
    public String getUnlocalizedNameForDankNull() {
        return "dank_null_" + this.ordinal();
    }

    /**
     * Gets the new name of the dank for the tier in the form of
     * {@code dankVoid.dank<TierName>}.
     * 
     * @return unlocalized new name of dank for the tier
     */
    public String getUnlocalizedNameForDankVoid() {
        return "dankVoid.dank" + this.NAME;
    }

    /**
     * Gets the name of the dank panel for the tier in the form of
     * {@code dank_null_panel_<tierOrdinal>}. Ordinal remains in use for backwards
     * compatibility.
     * 
     * @return unlocalized name of panel for the tier
     */
    public String getUnlocalizedNameForDankNullPanel() {
        return "dank_null_panel_" + this.ordinal();
    }

    /**
     * Gets the new name of the panel for the tier in the form of
     * {@code dankVoid.panel<TierName>}.
     * 
     * @return unlocalized new name of panel for the tier
     */
    public String getUnlocalizedNameForDankVoidPanel() {
        return "dankVoid.panel" + this.NAME;
    }

    /**
     * Gets the default max stack size for the tier. It uses the formula 2^(9 + 3 *
     * tierOrdinal) to calculate the default max stack size. The Emerald/Creative
     * tiers will return Integer.MAX_VALUE.
     * 
     * @return default max stack size
     */
    public int getDefaultMaxStackSize() {
        if (this == EMERALD || this.isCreative()) {
            return Integer.MAX_VALUE;
        }

        return (int) Math.pow(2, 9 + 3 * this.ordinal());
    }

    /**
     * Gets the max stack size for the tier from versions lower than v2.0.0.
     * 
     * @return legacy max stack size for the tier
     */
    public int getLegacyMaxStackSize() {
        if (this.isCreative() || this == DankNullTier.EMERALD) {
            return Integer.MAX_VALUE;
        }

        return 128 * ((this.ordinal() + 1) * (this.ordinal() + 1));
    }

    /**
     * @return number of rows for the tier
     */
    public int getNumRows() {
        int numRows = ordinal() + 1;
        if (this.isCreative()) {
            numRows--;
        }
        return numRows;
    }

    /**
     * @return number of slots for the tier
     */
    public int getNumSlots() {
        return this.getNumRows() * 9;
    }

    public int getNumRowsMultiplier() {
        return this.getNumRows() - 1;
    }

    /**
     * @return true if the tier is CREATIVE, false otherwise
     */
    public boolean isCreative() {
        return this == CREATIVE;
    }

    /**
     * @return the height of the GUI for the tier
     */
    public int getGuiHeight() {
        return PLAYER_INVENTORY_HEIGHT + this.getNumRowsMultiplier() * ROW_HEIGHT + this.getNumRowsMultiplier() + 1;
    }

    /**
     * @return ResourceLocation for the GUI background texture for the tier
     */
    public ResourceLocation getGuiBackground() {
        return new ResourceLocation(DankNull.MOD_ID,
                "textures/gui/danknullscreen" + this.ordinal() + ".png");
    }

    @Override
    public TextFormatting getColor() {
        return color;
    }

    @Override
    public String getName() {
        return rarityName;
    }

    public int getHexColor(final boolean opaque) {
        return opaque ? OPAQUE_HEX_COLORS[this.ordinal()] : HEX_COLORS[this.ordinal()];
    }
}
