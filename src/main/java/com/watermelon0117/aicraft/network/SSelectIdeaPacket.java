package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.VariationContext;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.CraftExampleContext;
import com.watermelon0117.aicraft.common.FileUtil;
import com.watermelon0117.aicraft.common.ShapedBlockRecipe;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.GenerationException;
import com.watermelon0117.aicraft.gpt.ItemIdSanitizer;
import com.watermelon0117.aicraft.common.AIBlockInstaller;
import com.watermelon0117.aicraft.common.RateLimitManager;
import com.watermelon0117.aicraft.common.RecipeManager;
import com.watermelon0117.aicraft.common.SpecialItemManager;
import com.watermelon0117.aicraft.common.TextureManager;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.delegate.ItemGenerator;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;


public class SSelectIdeaPacket implements CustomPacketPayload {
    private static final java.util.regex.Pattern SAFE_TEXTURE_ID =
            java.util.regex.Pattern.compile("[a-z0-9_]{1,64}");

    /**
     * Applies the Visual Architect's selected native texture size, persists the
     * canonical PNG under the current world's texture folder and writes the
     * exact file identity/hash back to the fresh generated stack.
     *
     * This is the same helper used by the normal server-side crafting result path
     * and by the opt-in CREATE/RELOAD acceptance fixture.
     */
    public static byte[] applyGeneratedTexture(ItemStack output, String textureId, byte[] rawPng) {
        if (output == null || output.isEmpty() || !MainItem.isMainItem(output)) {
            throw new IllegalArgumentException("Visual Architect texture requires a fresh AICraft output stack.");
        }
        if (textureId == null || !SAFE_TEXTURE_ID.matcher(textureId).matches()) {
            throw new IllegalArgumentException("Visual Architect texture ID is not a safe canonical AICraft ID.");
        }
        if (rawPng == null || rawPng.length == 0) {
            throw new IllegalArgumentException("Visual Architect source PNG is empty.");
        }

        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        int selectedResolution = aicraft.contains("textureResolution")
                ? aicraft.getInt("textureResolution") : 16;
        selectedResolution = com.watermelon0117.aicraft.common.SpritePixelizer
                .normalizeInventoryResolution(selectedResolution);

        byte[] canonicalPng = TextureManager.applyTexture(rawPng, textureId, selectedResolution);
        final int width;
        final int height;
        try (ByteArrayInputStream input = new ByteArrayInputStream(canonicalPng)) {
            java.awt.image.BufferedImage image = ImageIO.read(input);
            if (image == null) {
                throw new IOException("Canonical Visual Architect PNG could not be decoded.");
            }
            width = image.getWidth();
            height = image.getHeight();
        } catch (IOException error) {
            throw new IllegalStateException("Canonical Visual Architect PNG could not be verified.", error);
        }
        if (width != selectedResolution || height != selectedResolution) {
            throw new IllegalStateException("Visual Architect resolution was not preserved: selected "
                    + selectedResolution + "x" + selectedResolution + " but saved " + width + "x" + height + ".");
        }

        aicraft.putString("textureId", textureId);
        aicraft.putInt("textureResolutionApplied", selectedResolution);
        aicraft.putInt("textureWidth", width);
        aicraft.putInt("textureHeight", height);
        aicraft.putString("textureResolutionStatus", "APPLIED");
        aicraft.putString("textureHash", sha256(canonicalPng));
        root.put("aicraft", aicraft);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return canonicalPng;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is required for Visual Architect texture provenance.", error);
        }
    }
    public static final Type<SSelectIdeaPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "select_idea"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SSelectIdeaPacket> STREAM_CODEC =
            StreamCodec.ofMember(SSelectIdeaPacket::encode, SSelectIdeaPacket::new);

    private final BlockPos pos;
    private final String id;
    private final String name;
    private final String candidateImplementationId;
    private final ItemStack[] recipe;
    private final boolean override;
    private final BlockFaces copiedFaces;
    private static final int MAX_FACE_BYTES = 16_384;

    public SSelectIdeaPacket(BlockPos pos, String id, String name, ItemStack[] recipe, boolean override) {
        this(pos, id, name, "", recipe, override, null);
    }

    public SSelectIdeaPacket(
            BlockPos pos, String id, String name, String candidateImplementationId,
            ItemStack[] recipe, boolean override) {
        this(pos, id, name, candidateImplementationId, recipe, override, null);
    }

    public SSelectIdeaPacket(
            BlockPos pos, String id, String name, String candidateImplementationId,
            ItemStack[] recipe, boolean override, BlockFaces copiedFaces) {
        this.pos = pos;
        this.id = id == null ? "" : id;
        this.name = name == null ? "" : name;
        this.candidateImplementationId = candidateImplementationId == null ? "" : candidateImplementationId;
        this.recipe = new ItemStackArray(recipe).items;
        this.override = override;
        this.copiedFaces = copyAndBound(copiedFaces);
    }

    private static BlockFaces copyAndBound(BlockFaces faces) {
        if (faces == null) {
            return null;
        }
        byte[] top = faces.top().clone();
        byte[] front = faces.front().clone();
        byte[] side = faces.side().clone();
        if (top.length == 0 || front.length == 0 || side.length == 0
                || top.length > MAX_FACE_BYTES || front.length > MAX_FACE_BYTES || side.length > MAX_FACE_BYTES) {
            throw new IllegalArgumentException("Copied block face payload is outside the allowed size.");
        }
        return BlockFaces.ofShaped(top, front, side).validated();
    }

    private static BlockFaces readFaces(RegistryFriendlyByteBuf buf) {
        byte[] top = buf.readByteArray(MAX_FACE_BYTES);
        byte[] front = buf.readByteArray(MAX_FACE_BYTES);
        byte[] side = buf.readByteArray(MAX_FACE_BYTES);
        return copyAndBound(BlockFaces.ofShaped(top, front, side));
    }

    private SSelectIdeaPacket(RegistryFriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.id = buf.readUtf(256);
        this.name = buf.readUtf(512);
        this.candidateImplementationId = buf.readUtf(256);
        ItemStack[] recipe = new ItemStack[9];
        for (int i = 0; i < 9; i++)
            recipe[i] = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.recipe = recipe;
        this.override = buf.readBoolean();
        this.copiedFaces = buf.readBoolean() ? readFaces(buf) : null;
    }

    private void encode(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(id, 256);
        buf.writeUtf(name, 512);
        buf.writeUtf(candidateImplementationId, 256);
        for (int i = 0; i < 9; i++)
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe[i]);
        buf.writeBoolean(override);
        buf.writeBoolean(copiedFaces != null);
        if (copiedFaces != null) {
            BlockFaces bounded = copyAndBound(copiedFaces);
            buf.writeByteArray(bounded.top());
            buf.writeByteArray(bounded.front());
            buf.writeByteArray(bounded.side());
        }
    }

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.level().isClientSide) {
            if (!(player.containerMenu instanceof AICraftingTableMenu menu) || !menu.isFor(pos)
                    || !menu.submittedRecipeMatches(recipe)) {
                return;
            }

            AICraftingTableBlockEntity be = menu.blockEntity;
            ItemStackArray serverRecipe = menu.copyInputGrid();
            var craftLimit = RateLimitManager.checkCraft(player);
            if (!craftLimit.allowed()) {
                PacketHandler.sendToPlayer(CGenIdeaPacket.craftRateLimit(
                        pos, serverRecipe.items, craftLimit.retryAfterMillis()), player);
                return;
            }
            String selectedID;
            String selectedName;
            String selectedCandidateImplementationId = "";
            ItemStack resultBeingRegenerated = ItemStack.EMPTY;

            if (override) {
                if (!be.isGeneratedResultReady()) {
                    return;
                }
                ItemStack currentResult = be.getInventory().getStackInSlot(0);
                resultBeingRegenerated = currentResult.copy();
                selectedID = MainItem.getID(currentResult);
                selectedName = currentResult.getHoverName().getString();
                menu.invalidateIdeaRequest();
            } else {
                if (be.getProgress() != 0 || !be.getInventory().getStackInSlot(0).isEmpty()) {
                    sendRequestError(player, pos, serverRecipe, "The AI crafting table is busy.");
                    return;
                }
                AICraftingTableMenu.IdeaSelection selection = menu.consumePendingIdea(
                        id, name, candidateImplementationId);
                if (selection == null || !selection.recipe().equals(serverRecipe)) {
                    sendRequestError(player, pos, serverRecipe, "The generated choices are no longer valid.");
                    return;
                }
                selectedID = selection.id();
                selectedName = selection.name();
                selectedCandidateImplementationId = selection.candidateImplementationId();
                serverRecipe = selection.recipe();
            }

            if (selectedID == null || selectedID.isBlank() || selectedName == null || selectedName.isBlank()) {
                return;
            }

            ServerLevel level = player.serverLevel();
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }

            // Variation history is scoped to this player and exact positioned
            // recipe. On an exact repeat, keep the last accepted concept as the
            // series identity even when the player chooses a new variant name.
            // Modifier-book operations and explicit regeneration preserve the
            // existing item's identity instead.
            CraftVariationHistorySavedData variationHistory = CraftVariationHistorySavedData.get(server);
            String resolvedVariationConceptName = selectedName;
            if (!override && !serverRecipe.hasBookModifierWithTarget()) {
                String previousConcept = variationHistory.mostRecentConceptForRecipe(
                        player.getUUID(), serverRecipe);
                if (!previousConcept.isBlank()) resolvedVariationConceptName = previousConcept;
            }
            final String variationConceptName = resolvedVariationConceptName;
            VariationContext variationContext = !override && !serverRecipe.hasBookModifierWithTarget()
                    ? variationHistory.createContext(player.getUUID(), variationConceptName, serverRecipe)
                    : VariationContext.none();
            if (variationContext.isRepeat()) {
                String playerVariationKey = player.getUUID().toString()
                        .replace("-", "").substring(0, 8);
                selectedID = ItemIdSanitizer.sanitize(
                        selectedID + "-v" + variationContext.variationIndex() + "-" + playerVariationKey);
                selectedName = selectedName + " (Вариант " + variationContext.variationIndex() + ")";
                if (selectedID.isBlank() || !ItemIdSanitizer.isClean(selectedID)) {
                    sendRequestError(player, pos, serverRecipe,
                            "Could not create a safe unique ID for this item variation.");
                    return;
                }
            }

            int taskID = override
                    ? be.beginRegeneration(serverRecipe, resultBeingRegenerated)
                    : be.beginGeneration(serverRecipe);
            if (taskID < 0) {
                sendRequestError(player, pos, serverRecipe, "The AI crafting table is busy.");
                return;
            }

            if (SpecialItemManager.get(level).hasItem(selectedID)
                    && !override && !variationContext.isRepeat()
                    && selectedCandidateImplementationId.isBlank()
                    && !BlockOutputIntent.requestsBlockOutput(selectedName, selectedCandidateImplementationId)
                    && !serverRecipe.hasBookModifierWithTarget()) {
                ItemStack stack = SpecialItemManager.get(level).getItem(selectedID);
                CraftVariationHistorySavedData.attachVariationMetadata(stack, variationContext);
                SpecialItemManager.get(level).put(stack);
                RecipeManager.get().addRecipe(stack, serverRecipe.items, RecipeManager.get().itemIsShapeless(stack));
                if (be.armGeneratedResult(taskID, stack, serverRecipe)) {
                    if (variationContext.enabled()) {
                        CraftVariationHistorySavedData.get(server).recordAcceptedVariant(
                                player.getUUID(), variationConceptName, serverRecipe, stack, variationContext);
                    }
                    menu.syncResultSlot(player);
                }
                return;
            }

            // Restore the original direct full-block -> slab/stairs/wall/fence
            // path. The server independently re-matches the authoritative grid;
            // it never trusts the client's claimed recipe shape.
            if (!override && selectedCandidateImplementationId.isBlank()) {
                var shaped = ShapedBlockRecipe.match(serverRecipe.items, selectedID)
                        .filter(found -> found.copiedBlock() == null || copiedFaces != null);
                if (shaped.isPresent()) {
                    try {
                        GeneratedBlock block = shaped.get().block(FileUtil.getBlockTextureFolder(), copiedFaces);
                        applyShapedBlockResult(level, player, menu, pos, selectedID, selectedName,
                                variationConceptName, serverRecipe, taskID, block, variationContext);
                    } catch (java.io.IOException | RuntimeException shapedError) {
                        applyGeneratedFailure(level, player, pos, serverRecipe, taskID, shapedError);
                    }
                    return;
                }
            }

            ItemStackArray recipeSnapshot = ItemStackArray.deepCopy(serverRecipe);
            CraftExampleContext craftExamples = serverRecipe.hasBookModifierWithTarget()
                    ? CraftExampleContext.none()
                    : CraftVariationHistorySavedData.get(server).retrieveExamples(
                            player.getUUID(), recipeSnapshot, 3);
            String resultID = selectedID;
            String resultName = selectedName;
            new ItemGenerator().generate(
                    resultID, resultName, recipeSnapshot, player.getStringUUID(),
                    selectedCandidateImplementationId, variationContext, craftExamples)
                    .whenComplete((generatedItem, error) -> server.execute(() -> {
                        if (error != null) {
                            applyGeneratedFailure(level, player, pos, recipeSnapshot, taskID, error);
                            return;
                        }
                        try {
                            applyGeneratedResult(level, player, menu, pos, resultID, resultName,
                                    variationConceptName, recipeSnapshot, taskID, generatedItem, variationContext);
                        } catch (Throwable applyError) {
                            applyGeneratedFailure(level, player, pos, recipeSnapshot, taskID, applyError);
                        }
                    }));
        }
    }

    @Override
    public Type<SSelectIdeaPacket> type() {
        return TYPE;
    }

    private static void applyShapedBlockResult(
            ServerLevel level, ServerPlayer player, AICraftingTableMenu menu,
            BlockPos pos, String id, String name, String variationConcept, ItemStackArray recipe,
            int taskID, GeneratedBlock block, VariationContext variationContext) throws java.io.IOException {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof AICraftingTableBlockEntity be)
                || !be.isGenerationActive(taskID, recipe)) {
            return;
        }

        ItemStack generatedStack = AIBlockInstaller.install(id, name, block);
        generatedStack.setCount(block.count());
        CraftVariationHistorySavedData.attachVariationMetadata(generatedStack, variationContext);
        SpecialItemManager.get(level).put(generatedStack);

        ItemStack canonicalStack = SpecialItemManager.get(level).getItem(id);
        RecipeManager.get().addRecipe(canonicalStack, recipe.items, block.shapeless());
        if (be.armGeneratedResult(taskID, canonicalStack, recipe)) {
            recordAcceptedCraftExample(level, player, variationConcept, recipe, canonicalStack, variationContext);
            if (player.containerMenu == menu && menu.blockEntity == be) {
                menu.syncResultSlot(player);
            }
        }
    }

    private static void applyGeneratedResult(ServerLevel level, ServerPlayer player, AICraftingTableMenu menu,
                                             BlockPos pos, String id, String name, String variationConcept,
                                             ItemStackArray recipe, int taskID, GeneratedItem generatedItem,
                                             VariationContext variationContext) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof AICraftingTableBlockEntity be)) {
            return;
        }
        if (!be.isGenerationActive(taskID, recipe)) {
            return;
        }

        ItemStack itemStack;
        byte[] processedTexture = null;
        String processedTextureId = id;
        if (generatedItem.generatedBlock() != null) {
            try {
                itemStack = AIBlockInstaller.install(id, name, generatedItem.generatedBlock());
                itemStack.setCount(generatedItem.generatedBlock().count());
            } catch (java.io.IOException error) {
                throw new IllegalStateException("Could not save generated block texture data.", error);
            }
        } else {
            itemStack = generatedItem.itemStack().copy();
            if (generatedItem.rawTexture() != null) {
                processedTexture = applyGeneratedTexture(itemStack, id, generatedItem.rawTexture());
            } else if (MainItem.isMainItem(itemStack)) {
                CompoundTag currentData = MainItem.getAICraftData(itemStack);
                String bookState = currentData.getString("bookState");
                if (bookState.equals("OPEN") || bookState.equals("SEALED")) {
                    String sourceTextureId = currentData.getString("baseTextureId");
                    if (sourceTextureId == null || sourceTextureId.isBlank()) {
                        sourceTextureId = currentData.getString("textureId");
                    }
                    if (sourceTextureId == null || sourceTextureId.isBlank()) {
                        sourceTextureId = MainItem.getID(itemStack);
                    }
                    processedTextureId = TextureManager.bookStateTextureId(id, bookState);
                    processedTexture = TextureManager.applyBookStateVariant(
                            sourceTextureId, processedTextureId, bookState);

                    CompoundTag root = itemStack.getOrDefault(
                            DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                    CompoundTag aicraftData = root.getCompound("aicraft");
                    if (!aicraftData.contains("baseTextureId")
                            || aicraftData.getString("baseTextureId").isBlank()) {
                        aicraftData.putString("baseTextureId", sourceTextureId);
                    }
                    aicraftData.putString("textureId", processedTextureId);
                    root.put("aicraft", aicraftData);
                    itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
                }
            }
        }
        if (com.mismotomos.aicraft.runtime.Stage1UtilityAttributeTransfer
                .shouldApplyToNormalGeneratedResult(
                        generatedItem.generatedBlock() != null,
                        recipe.hasBookModifierWithTarget(),
                        itemStack.getItem() instanceof net.minecraft.world.item.ArmorItem)) {
            com.mismotomos.aicraft.runtime.Stage1UtilityAttributeTransfer.applyGeneratedOutput(
                    java.util.Arrays.asList(recipe.items), itemStack);
        }
        CraftVariationHistorySavedData.attachVariationMetadata(itemStack, variationContext);
        SpecialItemManager.get(level).put(itemStack);
        ItemStack canonicalStack = SpecialItemManager.get(level).getItem(id);
        RecipeManager.get().addRecipe(canonicalStack, recipe.items, generatedItem.shapeless());
        if (be.armGeneratedResult(taskID, canonicalStack, recipe)) {
            recordAcceptedCraftExample(level, player, variationConcept, recipe,
                    canonicalStack, variationContext);
            if (processedTexture != null) {
                PacketHandler.sendToAllClients(new CAddTexturePacket(processedTextureId, processedTexture));
            }
            if (player.containerMenu == menu && menu.blockEntity == be) {
                menu.syncResultSlot(player);
            }
        }
    }

    private static void recordAcceptedCraftExample(
            ServerLevel level, ServerPlayer player, String concept, ItemStackArray recipe,
            ItemStack acceptedOutput, VariationContext variationContext) {
        if (variationContext == null || !variationContext.enabled()
                || acceptedOutput == null || acceptedOutput.isEmpty()) return;
        try {
            CraftVariationHistorySavedData.get(level.getServer()).recordAcceptedVariant(
                    player.getUUID(), concept, recipe, acceptedOutput, variationContext);
        } catch (RuntimeException historyError) {
            System.err.println("[AICraft] Could not persist accepted craft example: "
                    + historyError.getMessage());
        }
    }

    private static void applyGeneratedFailure(ServerLevel level, ServerPlayer player, BlockPos pos,
                                              ItemStackArray recipe, int taskID, Throwable error) {
        error.printStackTrace();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof AICraftingTableBlockEntity be
                && be.isGenerationActive(taskID, recipe) && be.failGeneration(taskID)) {
            sendRequestError(player, pos, recipe, unwrapMessage(error));
        }
    }

    private static String unwrapMessage(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return "Unknown error";
    }

    private static void sendRequestError(ServerPlayer player, BlockPos pos, ItemStackArray recipe, String message) {
        PacketHandler.sendToPlayer(new CGenIdeaPacket(
                pos, recipe.items, new ItemIdeas(), true, message), player);
    }
}
