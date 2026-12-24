package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.crafting.RepairDurability;
import com.watermelon0117.aicraft.gpt.CraftIntentClassifier;
import com.watermelon0117.aicraft.gpt.RecipeNameResolver;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Dependency-free regression checks for logic which can be tested without
 * launching a Minecraft client or dedicated server.
 */
public final class VerificationSuite {
    private VerificationSuite() {
    }

    public static void main(String[] args) throws Exception {
        // Verification runs in a plain JVM rather than a launched game process.
        // Bootstrap vanilla registries before constructing ItemStacks or reading Items.
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        verifyRepairDurabilityFormula();
        verifyLegacyStackDetection();
        verifyModernHandlerIsNotRewritten();
        verifyUnlimitedAICrafting();
        verifyStrictRecipeShapes();
        verifyNativeSpriteSizing();
        verifyLocalBlockSheetCompatibility();
        verifyNullSafeCraftingData();
        verifyOriginalBaselineArchive();
        System.out.println("[AICraft verification] All focused regression checks passed.");
    }

    private static void verifyUnlimitedAICrafting() {
        RateLimitSavedData.ConsumeResult idea = RateLimitManager.tryConsumeIdea(null);
        RateLimitSavedData.ConsumeResult craftCheck = RateLimitManager.checkCraft(null);
        RateLimitSavedData.ConsumeResult craft = RateLimitManager.tryConsumeCraft(null);

        assert idea.allowed() && idea.remaining() == Integer.MAX_VALUE && idea.retryAfterMillis() == 0L
                : "AI idea generation must not have a per-player quota or cooldown.";
        assert craftCheck.allowed() && craftCheck.remaining() == Integer.MAX_VALUE
                        && craftCheck.retryAfterMillis() == 0L
                : "Generated craft pickup must not be blocked by a per-player quota or cooldown.";
        assert craft.allowed() && craft.remaining() == Integer.MAX_VALUE && craft.retryAfterMillis() == 0L
                : "Craft completion must not consume or reject a per-player quota.";
    }

    private static void verifyStrictRecipeShapes() {
        ItemStack[] axe = emptyGrid();
        axe[0] = new ItemStack(Items.OAK_PLANKS);
        axe[1] = new ItemStack(Items.OAK_PLANKS);
        axe[3] = new ItemStack(Items.OAK_PLANKS);
        axe[4] = new ItemStack(Items.STICK);
        axe[7] = new ItemStack(Items.STICK);
        RecipeShapeMatcher.Match axeMatch = RecipeShapeMatcher.match(axe);
        assert axeMatch != null && "Axe".equals(axeMatch.shapeName())
                : "A real axe silhouette with registered wood materials must be detected.";

        ItemStack[] pickaxe = emptyGrid();
        for (int slot : new int[]{0, 1, 2}) pickaxe[slot] = new ItemStack(Items.IRON_INGOT);
        pickaxe[4] = new ItemStack(Items.STICK);
        pickaxe[7] = new ItemStack(Items.STICK);
        RecipeShapeMatcher.Match normalPickaxe = RecipeShapeMatcher.match(pickaxe);
        assert normalPickaxe != null && "Pickaxe".equals(normalPickaxe.shapeName())
                : "A standard same-material pickaxe pattern must remain recognized.";

        ItemStack[] mixedPickaxe = emptyGrid();
        mixedPickaxe[0] = new ItemStack(Items.IRON_INGOT);
        mixedPickaxe[1] = new ItemStack(Items.GOLD_INGOT);
        mixedPickaxe[2] = new ItemStack(Items.DIAMOND);
        mixedPickaxe[4] = new ItemStack(Items.STICK);
        mixedPickaxe[7] = new ItemStack(Items.STICK);
        RecipeShapeMatcher.Match mixedPickaxeMatch = RecipeShapeMatcher.match(mixedPickaxe);
        assert mixedPickaxeMatch != null && "Pickaxe".equals(mixedPickaxeMatch.shapeName())
                        && mixedPickaxeMatch.material().contains(" + ")
                : "A mixed-material pickaxe must use the exact three different registered ingredients.";
        ItemStack[] fakeAxe = emptyGrid();
        fakeAxe[0] = new ItemStack(Items.APPLE);
        fakeAxe[1] = new ItemStack(Items.APPLE);
        fakeAxe[3] = new ItemStack(Items.APPLE);
        fakeAxe[4] = new ItemStack(Items.STICK);
        fakeAxe[7] = new ItemStack(Items.STICK);
        assert RecipeShapeMatcher.match(fakeAxe) == null
                : "Food must not be accepted as tool-head material just because the slot pattern matches.";

        ItemStack[] helmet = emptyGrid();
        for (int slot : new int[]{0, 1, 2, 3, 5}) helmet[slot] = new ItemStack(Items.IRON_INGOT);
        RecipeShapeMatcher.Match helmetMatch = RecipeShapeMatcher.match(helmet);
        assert helmetMatch != null && "Helmet".equals(helmetMatch.shapeName())
                : "The exact five-material helmet silhouette must be recognized.";

        ItemStack[] chestplate = emptyGrid();
        for (int slot : new int[]{0, 2, 3, 4, 5, 6, 7, 8}) {
            chestplate[slot] = new ItemStack(Items.IRON_INGOT);
        }
        RecipeShapeMatcher.Match chestMatch = RecipeShapeMatcher.match(chestplate);
        assert chestMatch != null && "Chestplate".equals(chestMatch.shapeName())
                : "The exact chestplate silhouette must be recognized.";

        ItemStack[] boots = emptyGrid();
        for (int slot : new int[]{0, 2, 3, 5}) boots[slot] = new ItemStack(Items.LEATHER);
        RecipeShapeMatcher.Match bootsMatch = RecipeShapeMatcher.match(boots);
        assert bootsMatch != null && "Boots".equals(bootsMatch.shapeName())
                : "Leather must be accepted as a valid wearable-material identity for boots.";

        assert CraftIntentClassifier.requiresGeneratedBlock("Oak Board", new ItemStackArray(), "")
                : "An Oak Board result must be routed to a new AICraft block, not to an existing BlockItem template.";
        assert !com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry
                        .isAllowedItemImplementation(Items.OAK_PLANKS)
                : "An oak-planks BlockItem must never be selectable as an ordinary item behavior template.";
        assert "Oak Board".equals(com.watermelon0117.aicraft.gpt.RecipeNameResolver.resolve(
                "Oak Board", new RecipeShapeMatcher.Match("Block", "minecraft:oak_planks"), false))
                : "A precise board name must not be flattened to a generic Block name.";
        assert "oak_board".equals(RecipeNameResolver.stableIdentifier("Oak Board"))
                : "The internal generated-block ID must be a filesystem-safe slug, not its display name.";
        assert RecipeNameResolver.stableIdentifier("Дубовая доска").matches("[a-z0-9_]{1,64}")
                : "Russian display names must be transliterated into safe ASCII IDs.";
    }

    private static ItemStack[] emptyGrid() {
        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        return grid;
    }

    private static void verifyNativeSpriteSizing() {
        BufferedImage tiny = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 5; y < 10; y++) {
            for (int x = 5; x < 10; x++) {
                tiny.setRGB(x, y, ((x + y) & 1) == 0 ? 0xFF9B6738 : 0xFFD8A56B);
            }
        }
        BufferedImage normalized = SpritePixelizer.fitNativeInventoryIcon(tiny);
        int[] bounds = LegacyModEncoder.contentBox(normalized);
        assert normalized.getWidth() == 16 && normalized.getHeight() == 16
                : "Native item art must use a 16x16 transparent canvas.";
        assert bounds != null && Math.max(bounds[2], bounds[3]) >= 12
                        && Math.max(bounds[2], bounds[3]) <= 14
                : "A recovered 5x5 sprite must be scaled to at least 12 visible pixels without exceeding 14.";
    }

    private static void verifyLocalBlockSheetCompatibility() throws Exception {
        String encoded = com.watermelon0117.aicraft.gpt.BuiltInCraftingAI
                .generateLocalBlockSheetBase64("Oak Board", new ItemStackArray(), false);
        byte[] sheetBytes = Base64.getDecoder().decode(encoded);
        BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(sheetBytes));
        assert sheet != null && sheet.getWidth() == 1536 && sheet.getHeight() == 512
                : "The built-in block texture stage must produce the exact three-panel BlockSheet format.";

        java.util.List<byte[]> faces = BlockSheet.process(sheetBytes, false);
        assert faces.size() == 3 : "BlockSheet must recover exactly three generated block faces.";
        for (byte[] faceBytes : faces) {
            BufferedImage face = ImageIO.read(new ByteArrayInputStream(faceBytes));
            assert face != null && face.getWidth() == 16 && face.getHeight() == 16
                    : "Every generated block face must be a readable 16x16 PNG.";
        }

        String transparentSheet = com.watermelon0117.aicraft.gpt.BuiltInCraftingAI
                .generateLocalBlockSheetBase64("Oak Glass Board", new ItemStackArray(), true);
        boolean hasTransparentCell = false;
        for (byte[] faceBytes : BlockSheet.process(Base64.getDecoder().decode(transparentSheet), true)) {
            BufferedImage face = ImageIO.read(new ByteArrayInputStream(faceBytes));
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    if ((face.getRGB(x, y) >>> 24) == 0) hasTransparentCell = true;
                }
            }
        }
        assert hasTransparentCell
                : "A see-through block plan must retain transparent pixels through BlockSheet.";
    }

    private static void verifyNullSafeCraftingData() {
        ItemStackArray empty = ItemStackArray.deepCopy(null);
        assert empty.items.length == 9;
        for (ItemStack stack : empty.items) {
            assert stack != null && stack.isEmpty()
                    : "A missing crafting snapshot must normalize to nine EMPTY slots.";
        }

        ItemStack[] withNull = emptyGrid();
        withNull[0] = null;
        ItemStackArray normalized = new ItemStackArray(withNull);
        assert normalized.items[0].isEmpty()
                : "Null ingredient slots must be normalized to ItemStack.EMPTY.";
        assert "empty".equals(normalized.getDisplayNames()[0])
                : "Null stack slots must remain safe for display-name generation.";
        assert normalized.getPromptDescriptions()[0].contains("EMPTY")
                : "Null stack slots must remain safe for prompt snapshots.";

        expectIllegalArgument(() -> TextureManager.applyTexture(null, "aicraft_null_test"));
        expectIllegalArgument(() -> TextureManager.applyTexture(new byte[]{1, 2, 3}, null));

        assert RecipeShapeMatcher.match((ItemStackArray) null) == null
                : "A null recipe must not throw during shape matching.";
        assert "Live crafting knowledge unavailable; use the ordered 3x3 stack snapshots only."
                .equals(com.watermelon0117.aicraft.gpt.CraftingKnowledgeBase.describe(null, null))
                : "Null world/recipe context must return a safe fallback explanation.";
    }

    private static void verifyOriginalBaselineArchive() throws Exception {
        Path baseline = Path.of("reference", "AICraftingTable-1.21.1-2.0.0 (1).jar");
        if (!Files.isRegularFile(baseline)) {
            throw new AssertionError("Original 2.0.0 reference JAR is missing: " + baseline);
        }

        byte[] bytes = Files.readAllBytes(baseline);
        String actualSha256 = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes));
        String expectedSha256 = "6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971";
        if (!expectedSha256.equals(actualSha256)) {
            throw new AssertionError("Original reference JAR SHA-256 mismatch: " + actualSha256);
        }
        if (bytes.length != 465010) {
            throw new AssertionError("Original reference JAR size mismatch: " + bytes.length);
        }

        int entries = 0;
        int classes = 0;
        int assets = 0;
        int data = 0;
        try (ZipFile zip = new ZipFile(baseline.toFile())) {
            Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                String name = entry.getName();
                entries++;
                if (name.endsWith(".class")) classes++;
                if (name.startsWith("assets/")) assets++;
                if (name.startsWith("data/")) data++;
            }
        }

        if (entries != 299 || classes != 183 || assets != 63 || data != 28) {
            throw new AssertionError("Original JAR inventory mismatch: entries=" + entries
                    + ", classes=" + classes + ", assets=" + assets + ", data=" + data);
        }
        System.out.println("[AICraft verification] Original 2.0.0 JAR verified: SHA-256 "
                + actualSha256 + "; entries=" + entries + "; classes=" + classes
                + "; assets=" + assets + "; data=" + data);
    }

    private static void verifyRepairDurabilityFormula() {
        assert RepairDurability.calculateResultDamage(250, 200, 100) == 38
                : "Repair should combine remaining durability and the 5% bonus.";
        assert RepairDurability.calculateResultDamage(250, 0, 0) == 0
                : "Two undamaged tools should not produce negative damage.";
        assert RepairDurability.calculateResultDamage(250, 249, 249) == 236
                : "The repair bonus must be included for nearly broken tools.";

        expectIllegalArgument(() -> RepairDurability.calculateResultDamage(0, 0, 0));
        expectIllegalArgument(() -> RepairDurability.calculateResultDamage(250, -1, 0));
        expectIllegalArgument(() -> RepairDurability.calculateResultDamage(250, 0, 251));
    }

    private static void verifyLegacyStackDetection() {
        CompoundTag modern = new CompoundTag();
        modern.putString("id", "minecraft:stone");
        modern.putInt("count", 1);
        assert !LegacyItemStackSerialization.isLegacy(modern)
                : "Modern lowercase count data must not be classified as legacy.";

        CompoundTag legacyCount = new CompoundTag();
        legacyCount.putString("id", "minecraft:stone");
        legacyCount.putByte("Count", (byte) 1);
        assert LegacyItemStackSerialization.isLegacy(legacyCount)
                : "The old Count byte must be recognized.";

        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putString("id", "minecraft:stone");
        legacyTag.put("tag", new CompoundTag());
        assert LegacyItemStackSerialization.isLegacy(legacyTag)
                : "The old tag compound must be recognized.";
    }

    private static void verifyModernHandlerIsNotRewritten() {
        CompoundTag modernStack = new CompoundTag();
        modernStack.putString("id", "minecraft:stone");
        modernStack.putInt("count", 1);

        ListTag items = new ListTag();
        items.add(modernStack);

        CompoundTag handler = new CompoundTag();
        handler.put("Items", items);
        handler.putInt("Size", 1);

        assert !LegacyItemStackSerialization.hasLegacyItemHandler(handler)
                : "Modern stacks must not trigger legacy migration.";
        assert LegacyItemStackSerialization.upgradeItemHandler(handler) == handler
                : "A modern handler should be returned unchanged.";

        CompoundTag legacyStack = new CompoundTag();
        legacyStack.putString("id", "minecraft:stone");
        legacyStack.putByte("Count", (byte) 1);
        ListTag legacyItems = new ListTag();
        legacyItems.add(legacyStack);
        CompoundTag legacyHandler = new CompoundTag();
        legacyHandler.put("Items", legacyItems);
        assert LegacyItemStackSerialization.hasLegacyItemHandler(legacyHandler)
                : "Legacy entries inside an ItemStackHandler must be detected.";
    }

    private static void expectIllegalArgument(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected IllegalArgumentException.");
        } catch (IllegalArgumentException expected) {
            // Expected validation result.
        }
    }
}
