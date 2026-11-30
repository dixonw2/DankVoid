package p455w0rd.danknull.core.config;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

public final class Config {

        public static final class Legacy {
                public static final String CATEGORY = Configuration.CATEGORY_CLIENT
                                + Configuration.CATEGORY_SPLITTER + "legacy";
                private static final String DEFAULT_DISPLAY_NAME = "/dank/null";
                private static final String[] DISPLAY_NAMES = { DEFAULT_DISPLAY_NAME, "/dev/null", "/dank/void" };

                private static String displayName = DEFAULT_DISPLAY_NAME;
                public static boolean toolTips;
                public static boolean itemGlint;
                public static boolean itemGlintSlow;

                public static String formatDisplayName(final String localizedName) {
                        return localizedName.replace(DEFAULT_DISPLAY_NAME, displayName);
                }
        }

        public static final class ToolTips {
                public static final String CATEGORY = Configuration.CATEGORY_CLIENT
                                + Configuration.CATEGORY_SPLITTER + "tooltips";

                public static final class Formatting {
                        public static final String CATEGORY = ToolTips.CATEGORY
                                        + Configuration.CATEGORY_SPLITTER + "formatting";
                        public static final String HEADER_CATEGORY = CATEGORY
                                        + Configuration.CATEGORY_SPLITTER + "header";
                        public static final String HINT_CATEGORY = CATEGORY
                                        + Configuration.CATEGORY_SPLITTER + "hint";
                        public static final String HINT_VALUE_CATEGORY = CATEGORY
                                        + Configuration.CATEGORY_SPLITTER + "hintvalue";

                        public static final String TIER_COLOR = "tier";

                        // A null color uses the Dank's tier color
                        @Nullable
                        public static TextFormatting headerColor = TextFormatting.WHITE;
                        @Nullable
                        public static TextFormatting hintColor = TextFormatting.GRAY;
                        @Nullable
                        public static TextFormatting valueColor;

                        public static String headerStyle = TextFormatting.UNDERLINE.toString();
                        public static String hintStyle = "";
                        public static String valueStyle = "";

                        public static final class Count {
                                public static final String CATEGORY = Formatting.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "count";
                                public static final String HINT_CATEGORY = CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "hint";
                                public static final String HINT_VALUE_CATEGORY = CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "hintvalue";

                                @Nullable
                                public static TextFormatting hintColor = TextFormatting.GRAY;
                                @Nullable
                                public static TextFormatting valueColor = TextFormatting.GRAY;
                                public static String hintStyle = "";
                                public static String valueStyle = "";
                        }

                        public static final class Ghost {
                                public static final String CATEGORY = Formatting.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "ghost";
                                public static final String NAME_CATEGORY = CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "name";
                                public static final String DELETE_CATEGORY = CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "delete";

                                @Nullable
                                public static TextFormatting nameColor = TextFormatting.GRAY;
                                @Nullable
                                public static TextFormatting deleteColor = TextFormatting.GRAY;
                                public static String nameStyle = "";
                                public static String deleteStyle = "";
                        }

                        @Nullable
                        private static TextFormatting parseColor(final String value,
                                        @Nullable final TextFormatting fallback) {
                                if (TIER_COLOR.equalsIgnoreCase(value)) {
                                        return null;
                                }

                                final TextFormatting color = TextFormatting.getValueByName(value);
                                return color != null && color.isColor() ? color : fallback;
                        }
                }

                public static final class Visibility {
                        public static final String CATEGORY = ToolTips.CATEGORY
                                        + Configuration.CATEGORY_SPLITTER + "visibility";

                        public static final String DEFAULT = "default";
                        public static final String ALWAYS_DISPLAY = "alwaysDisplay";
                        public static final String HIDE = "hide";

                        public static final class Misc {
                                public static final String CATEGORY = Visibility.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "misc";

                                public static boolean alwaysDisplayToolTips;
                                public static boolean showHiddenToolTipsOnSectionDisplay;
                                public static String count;
                                public static int countThreshold;
                                public static String itemsPerSlot;
                                public static String numberOfSlots;
                                public static String preview;
                        }

                        public static final class Extraction {
                                public static final String CATEGORY = Visibility.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "extraction";

                                public static String header;
                                public static String changeMode;
                        }

                        public static final class Placement {
                                public static final String CATEGORY = Visibility.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "placement";

                                public static String header;
                                public static String changeMode;
                        }

                        public static final class Sort {
                                public static final String CATEGORY = Visibility.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "sort";

                                public static String autoSort;
                                public static String changeMode;
                                public static String header;
                                public static String keybind;
                        }

                        public static final class Selection {
                                public static final String CATEGORY = Visibility.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "selection";

                                public static String header;
                                public static String keybind;
                        }

                        public static final class Ghost {
                                public static final String CATEGORY = Visibility.CATEGORY
                                                + Configuration.CATEGORY_SPLITTER + "ghost";

                                public static String delete;
                        }
                }
        }

        private static Configuration config;
        private static final boolean DEBUG_RESET = true;

        public static void load(final File configDirectory) {
                final File configFile = new File(configDirectory, "DankVoidAlpha.cfg");

                if (DEBUG_RESET) {
                        try {
                                Files.deleteIfExists(configFile.toPath());
                        } catch (IOException e) {
                                throw new UncheckedIOException("Could not reset " + configFile, e);
                        }
                }

                config = new Configuration(configFile);
                config.setCategoryLanguageKey(Legacy.CATEGORY, "config.dankVoid.legacy");
                config.setCategoryLanguageKey(ToolTips.CATEGORY, "config.dankVoid.tooltips");
                config.setCategoryLanguageKey(ToolTips.Formatting.CATEGORY, "config.dankVoid.tooltips.formatting");
                config.setCategoryLanguageKey(ToolTips.Formatting.HEADER_CATEGORY,
                                "config.dankVoid.tooltips.formatting.header");
                config.setCategoryLanguageKey(ToolTips.Formatting.HINT_CATEGORY,
                                "config.dankVoid.tooltips.formatting.hint");
                config.setCategoryLanguageKey(ToolTips.Formatting.HINT_VALUE_CATEGORY,
                                "config.dankVoid.tooltips.formatting.hintValue");
                config.setCategoryLanguageKey(ToolTips.Formatting.Count.CATEGORY,
                                "config.dankVoid.tooltips.formatting.count");
                config.setCategoryLanguageKey(ToolTips.Formatting.Count.HINT_CATEGORY,
                                "config.dankVoid.tooltips.formatting.count.hint");
                config.setCategoryLanguageKey(ToolTips.Formatting.Count.HINT_VALUE_CATEGORY,
                                "config.dankVoid.tooltips.formatting.count.hintValue");
                config.setCategoryLanguageKey(ToolTips.Formatting.Ghost.CATEGORY,
                                "config.dankVoid.tooltips.formatting.ghost");
                config.setCategoryLanguageKey(ToolTips.Formatting.Ghost.NAME_CATEGORY,
                                "config.dankVoid.tooltips.formatting.ghost.name");
                config.setCategoryLanguageKey(ToolTips.Formatting.Ghost.DELETE_CATEGORY,
                                "config.dankVoid.tooltips.formatting.ghost.delete");
                config.setCategoryLanguageKey(ToolTips.Visibility.CATEGORY, "config.dankVoid.tooltips.visibility");
                config.setCategoryLanguageKey(ToolTips.Visibility.Misc.CATEGORY,
                                "config.dankVoid.tooltips.visibility.misc");
                config.setCategoryLanguageKey(ToolTips.Visibility.Extraction.CATEGORY,
                                "config.dankVoid.tooltips.visibility.extraction");
                config.setCategoryLanguageKey(ToolTips.Visibility.Sort.CATEGORY,
                                "config.dankVoid.tooltips.visibility.sort");
                config.setCategoryLanguageKey(ToolTips.Visibility.Placement.CATEGORY,
                                "config.dankVoid.tooltips.visibility.placement");
                config.setCategoryLanguageKey(ToolTips.Visibility.Selection.CATEGORY,
                                "config.dankVoid.tooltips.visibility.selection");
                config.setCategoryLanguageKey(ToolTips.Visibility.Ghost.CATEGORY,
                                "config.dankVoid.tooltips.visibility.ghost");
                sync();
        }

        public static Configuration getConfig() {
                return config;
        }

        private static String readTooltipStyle(final String category, final boolean underlineByDefault) {
                final StringBuilder style = new StringBuilder();
                if (config.getBoolean("bold", category, false,
                                "Make the text bold", "config.dankVoid.tooltips.formatting.bold")) {
                        style.append(TextFormatting.BOLD);
                }
                if (config.getBoolean("italic", category, false,
                                "Italicize the text", "config.dankVoid.tooltips.formatting.italic")) {
                        style.append(TextFormatting.ITALIC);
                }
                if (config.getBoolean("underline", category, underlineByDefault,
                                "Underline the text", "config.dankVoid.tooltips.formatting.underline")) {
                        style.append(TextFormatting.UNDERLINE);
                }
                return style.toString();
        }

        public static void sync() {
                // #region Client

                // #region Legacy
                // final Property displayName = config.get(Legacy.CATEGORY, "displayName",
                // Legacy.DEFAULT_DISPLAY_NAME,
                // "Choose the display name for Dank items and the Dank GUI");
                // displayName.setValidValues(Legacy.DISPLAY_NAMES);
                // displayName.setLanguageKey("config.dankVoid.legacy.displayName");
                // if (!Arrays.asList(Legacy.DISPLAY_NAMES).contains(displayName.getString())) {
                // displayName.set(Legacy.DEFAULT_DISPLAY_NAME);
                // }
                // Legacy.displayName = displayName.getString();
                Legacy.displayName = config.getString("displayName", Legacy.CATEGORY,
                                Legacy.DEFAULT_DISPLAY_NAME,
                                "Choose the display name for Dank items",
                                Legacy.DISPLAY_NAMES, "config.dankVoid.legacy.displayName");
                Legacy.toolTips = config.getBoolean("tooltips", Legacy.CATEGORY, false,
                                "Use the old /dank/null-style tooltips",
                                "config.dankVoid.legacy.tooltips");
                Legacy.itemGlint = config.getBoolean("glint", Legacy.CATEGORY, false,
                                "Show the enchantment glint on Dank items",
                                "config.dankVoid.legacy.glint");
                Legacy.itemGlintSlow = config.getBoolean("glintSlow", Legacy.CATEGORY, false,
                                "Slow the enchantment glint",
                                "config.dankVoid.legacy.glint.slow");
                // #endregion

                // #region ToolTips
                // #region Formatting
                final List<String> tooltipColors = new ArrayList<>();
                for (final TextFormatting formatting : TextFormatting.values()) {
                        if (formatting.isColor()) {
                                tooltipColors.add(formatting.getFriendlyName());
                        }
                }

                tooltipColors.add(ToolTips.Formatting.TIER_COLOR);
                final String[] colorOptions = tooltipColors.toArray(new String[0]);
                final String[] colorTranslationKeys = new String[colorOptions.length];
                for (int i = 0; i < colorOptions.length; i++) {
                        colorTranslationKeys[i] = "config.dankVoid.tooltips.formatting.color." + colorOptions[i];
                }
                final String headerColor = config.getString("color", ToolTips.Formatting.HEADER_CATEGORY,
                                TextFormatting.WHITE.getFriendlyName(), "The color of the tooltip section headers",
                                colorOptions, colorTranslationKeys, "config.dankVoid.tooltips.formatting.header.color");
                final String hintColor = config.getString("color", ToolTips.Formatting.HINT_CATEGORY,
                                TextFormatting.GRAY.getFriendlyName(), "The color of the hints",
                                colorOptions, colorTranslationKeys, "config.dankVoid.tooltips.formatting.hint.color");
                final String valueColor = config.getString("color", ToolTips.Formatting.HINT_VALUE_CATEGORY,
                                ToolTips.Formatting.TIER_COLOR, "The color of the hint values/shortcuts",
                                colorOptions, colorTranslationKeys,
                                "config.dankVoid.tooltips.formatting.hintValue.color");
                ToolTips.Formatting.headerColor = ToolTips.Formatting.parseColor(headerColor, TextFormatting.WHITE);
                ToolTips.Formatting.hintColor = ToolTips.Formatting.parseColor(hintColor, TextFormatting.GRAY);
                ToolTips.Formatting.valueColor = ToolTips.Formatting.parseColor(valueColor, null);
                ToolTips.Formatting.headerStyle = readTooltipStyle(ToolTips.Formatting.HEADER_CATEGORY, true);
                ToolTips.Formatting.hintStyle = readTooltipStyle(ToolTips.Formatting.HINT_CATEGORY, false);
                ToolTips.Formatting.valueStyle = readTooltipStyle(ToolTips.Formatting.HINT_VALUE_CATEGORY, false);

                final String countHintColor = config.getString("color", ToolTips.Formatting.Count.HINT_CATEGORY,
                                TextFormatting.GRAY.getFriendlyName(), "The color of the Count tooltip",
                                colorOptions, colorTranslationKeys,
                                "config.dankVoid.tooltips.formatting.count.hint.color");
                final String countValueColor = config.getString("color", ToolTips.Formatting.Count.HINT_VALUE_CATEGORY,
                                TextFormatting.GRAY.getFriendlyName(), "The color of the Count number",
                                colorOptions, colorTranslationKeys,
                                "config.dankVoid.tooltips.formatting.count.hintValue.color");
                ToolTips.Formatting.Count.hintColor = ToolTips.Formatting.parseColor(countHintColor,
                                TextFormatting.GRAY);
                ToolTips.Formatting.Count.valueColor = ToolTips.Formatting.parseColor(countValueColor,
                                TextFormatting.GRAY);
                ToolTips.Formatting.Count.hintStyle = readTooltipStyle(ToolTips.Formatting.Count.HINT_CATEGORY, false);
                ToolTips.Formatting.Count.valueStyle = readTooltipStyle(ToolTips.Formatting.Count.HINT_VALUE_CATEGORY,
                                false);

                final String ghostNameColor = config.getString("color", ToolTips.Formatting.Ghost.NAME_CATEGORY,
                                TextFormatting.GRAY.getFriendlyName(), "The color of the ghost item's name",
                                colorOptions, colorTranslationKeys,
                                "config.dankVoid.tooltips.formatting.ghost.name.color");
                final String ghostDeleteColor = config.getString("color", ToolTips.Formatting.Ghost.DELETE_CATEGORY,
                                TextFormatting.GRAY.getFriendlyName(), "The color of the Right Click to Delete hint",
                                colorOptions, colorTranslationKeys,
                                "config.dankVoid.tooltips.formatting.ghost.delete.color");
                ToolTips.Formatting.Ghost.nameColor = ToolTips.Formatting.parseColor(ghostNameColor,
                                TextFormatting.GRAY);
                ToolTips.Formatting.Ghost.deleteColor = ToolTips.Formatting.parseColor(ghostDeleteColor,
                                TextFormatting.GRAY);
                ToolTips.Formatting.Ghost.deleteStyle = readTooltipStyle(ToolTips.Formatting.Ghost.DELETE_CATEGORY,
                                false);
                // #endregion

                // #region Visibility
                final String[] options = new String[] {
                                ToolTips.Visibility.DEFAULT,
                                ToolTips.Visibility.ALWAYS_DISPLAY,
                                ToolTips.Visibility.HIDE };
                final String[] optionTranslationKeys = new String[] {
                                "config.dankVoid.tooltips.visibility.default",
                                "config.dankVoid.tooltips.visibility.alwaysDisplay",
                                "config.dankVoid.tooltips.visibility.hide"
                };

                ToolTips.Visibility.Misc.alwaysDisplayToolTips = config.getBoolean("alwaysDisplayToolTips",
                                ToolTips.Visibility.Misc.CATEGORY, false,
                                "Always display tooltips regardless of Shift being held",
                                "config.dankVoid.tooltips.visibility.misc.alwaysDisplayTooltips");
                ToolTips.Visibility.Misc.count = config.getString("count", ToolTips.Visibility.Misc.CATEGORY,
                                ToolTips.Visibility.ALWAYS_DISPLAY,
                                "When the Count tooltip is displayed once the threshold is met",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.misc.count");
                ToolTips.Visibility.Misc.countThreshold = config.getInt("countThreshold",
                                ToolTips.Visibility.Misc.CATEGORY,
                                10000, 0, Integer.MAX_VALUE,
                                "The minimum value for the Count tooltip to display",
                                "config.dankVoid.tooltips.visibility.misc.countThreshold");
                ToolTips.Visibility.Misc.itemsPerSlot = config.getString("itemsPerSlot",
                                ToolTips.Visibility.Misc.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Items Per Slot tooltip is displayed",
                                options, optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.misc.itemsPerSlot");
                ToolTips.Visibility.Misc.numberOfSlots = config.getString("numberOfSlots",
                                ToolTips.Visibility.Misc.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Number of Slots tooltip is displayed",
                                options, optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.misc.numberOfSlots");
                ToolTips.Visibility.Misc.preview = config.getString("preview", ToolTips.Visibility.Misc.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Contents Preview is displayed",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.misc.preview");
                ToolTips.Visibility.Misc.showHiddenToolTipsOnSectionDisplay = config.getBoolean(
                                "showHiddenToolTipsOnSectionDisplay", ToolTips.Visibility.Misc.CATEGORY, true,
                                "Show hidden tooltips when a key is held for a specific section",
                                "config.dankVoid.tooltips.visibility.misc.showHiddenToolTipsOnSectionDisplay");

                ToolTips.Visibility.Sort.autoSort = config.getString("autoSort", ToolTips.Visibility.Sort.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Auto Sort tooltip is displayed", options,
                                optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.sort.autoSort");
                ToolTips.Visibility.Sort.changeMode = config.getString("changeSortMode",
                                ToolTips.Visibility.Sort.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Change Sort Mode tooltip is displayed",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.sort.changeMode");
                ToolTips.Visibility.Sort.header = config.getString("header", ToolTips.Visibility.Sort.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Sort Header tooltip is displayed",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.sort.header");
                ToolTips.Visibility.Sort.keybind = config.getString("keybind", ToolTips.Visibility.Sort.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Sort keybind tooltip is displayed", options,
                                optionTranslationKeys, "config.dankVoid.tooltips.visibility.sort.keybind");

                ToolTips.Visibility.Extraction.header = config.getString("header",
                                ToolTips.Visibility.Extraction.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Extraction Header tooltip is displayed",
                                options, optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.extraction.header");
                ToolTips.Visibility.Extraction.changeMode = config.getString("changeMode",
                                ToolTips.Visibility.Extraction.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Change Extraction Mode tooltip is displayed",
                                options, optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.extraction.changeMode");

                ToolTips.Visibility.Placement.header = config.getString("header",
                                ToolTips.Visibility.Placement.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the Placement Header tooltip is displayed",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.placement.header");
                ToolTips.Visibility.Placement.changeMode = config.getString("changePlacementMode",
                                ToolTips.Visibility.Placement.CATEGORY, ToolTips.Visibility.DEFAULT,
                                "When the Change Placement Mode tooltip is displayed",
                                options, optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.placement.changeMode");

                ToolTips.Visibility.Selection.header = config.getString("header",
                                ToolTips.Visibility.Selection.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the selection header is displayed",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.selection.header");
                ToolTips.Visibility.Selection.keybind = config.getString("keybind",
                                ToolTips.Visibility.Selection.CATEGORY,
                                ToolTips.Visibility.DEFAULT, "When the selection keybind is displayed",
                                options, optionTranslationKeys,
                                "config.dankVoid.tooltips.visibility.selection.keybind");

                ToolTips.Visibility.Ghost.delete = config.getString("delete", ToolTips.Visibility.Ghost.CATEGORY,
                                ToolTips.Visibility.ALWAYS_DISPLAY, "When the Right Click to Delete hint is displayed",
                                options, optionTranslationKeys, "config.dankVoid.tooltips.visibility.ghost.delete");
                // #endregion

                // #endregion

                // #endregion

                if (config.hasChanged()) {
                        config.save();
                }
        }
}
