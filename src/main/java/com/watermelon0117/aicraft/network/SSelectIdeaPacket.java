package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.VariationContext;
import com.watermelon0117.aicraft.common.FileUtil;
import com.watermelon0117.aicraft.common.ShapedBlockRecipe;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.GenerationException;
import com.watermelon0117.aicraft.gpt.ItemIdSanitizer;
import com.watermelon0117.aicraft.common.AIBlockInstaller;
import com.watermelon0117.aicraft.common.RateLimitManager;
import com.mismotomos.aicraft.runtime.LiveRecipeSnapshot;
import com.mismotomos.aicraft.runtime.Stage1CraftingDesignService;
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

public class SSelectIdeaPacket implements CustomPacketPayload {
    public static final Type<SSelectIdeaPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "select_idea"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SSelectIdeaPacket> STREAM_CODEC =
            StreamCodec.ofMember(SSelectIdeaPacket::encode, SSelectIdeaPacket::new);

    private final BlockPos pos;
    private final String id;
    private final String name;
    private final String candidateImplementationId;
    private final String outputKind;
    private final ItemStack[] recipe;
    private final boolean override;
    private final BlockFaces copiedFaces;
    private static final int MAX_FACE_BYTES = 16_384;

    public SSelectIdeaPacket(BlockPos pos, String id, String name, ItemStack[] recipe, boolean override) {
        this(pos, id, name, "", "item", recipe, override, null);
    }

    public SSelectIdeaPacket(
            BlockPos pos, String id, String name, String candidateImplementationId,
            ItemStack[] recipe, boolean override) {
        this(pos, id, name, candidateImplementationId, "item", recipe, override, null);
    }

    public SSelectIdeaPacket(
            BlockPos pos, String id, String name, String candidateImplementationId,
            ItemStack[] recipe, boolean override, BlockFaces copiedFaces) {
        this(pos, id, name, candidateImplementationId, "item", recipe, override, copiedFaces);
    }

    public SSelectIdeaPacket(
            BlockPos pos, String id, String name, String candidateImplementationId, String outputKind,
            ItemStack[] recipe, boolean override, BlockFaces copiedFaces) {
        this.pos = pos;
        this.id = id == null ? "" : id;
        this.name = name == null ? "" : name;
        this.candidateImplementationId = candidateImplementationId == null ? "" : candidateImplementationId;
        this.outputKind = outputKind == null ? "" : outputKind;
        this.recipe = new ItemStackArray(recipe).items;
        this.override = override;
        this.copiedFaces = copyAndBound(copiedFaces);
    }

    private static String storedOutputKind(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "item";
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft");
        String stored = aicraft.getString("outputKind");
        if (!stored.isBlank()) {
            try {
                return ItemIdeas.normalizeOutputKind(stored);
            } catch (IllegalArgumentException ignored) {
                // Older or malformed provenance must not prevent regeneration.
            }
        }
        if (stack.getItem() instanceof com.watermelon0117.aicraft.items.MainFoodItem) return "food";
        if (stack.getItem() instanceof com.watermelon0117.aicraft.items.MainBrushItem) return "brush";
        if (stack.getItem() instanceof com.watermelon0117.aicraft.items.AICraftArmorItem) return "armor";
        CompoundTag itemData = MainItem.getAICraftData(stack);
        if (itemData.getBoolean("isPickaxe") || itemData.getBoolean("isAxe")
                || itemData.getBoolean("isShovel") || itemData.getBoolean("isHoe")) {
            return "tool";
        }
        return "item";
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
        this.outputKind = buf.readUtf(32);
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
        buf.writeUtf(outputKind, 32);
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
            String selectedOutputKind = "";
            ItemStack resultBeingRegenerated = ItemStack.EMPTY;

            if (override) {
                if (!be.isGeneratedResultReady()) {
                    return;
                }
                ItemStack currentResult = be.getInventory().getStackInSlot(0);
                resultBeingRegenerated = currentResult.copy();
                selectedID = MainItem.getID(currentResult);
                selectedName = currentResult.getHoverName().getString();
                selectedOutputKind = currentResult.getItem() instanceof com.watermelon0117.aicraft.items.AIBlockItem
                        ? "block" : storedOutputKind(currentResult);
                menu.invalidateIdeaRequest();
            } else {
                if (be.getProgress() != 0 || !be.getInventory().getStackInSlot(0).isEmpty()) {
                    sendRequestError(player, pos, serverRecipe, "The AI crafting table is busy.");
                    return;
                }
                AICraftingTableMenu.IdeaSelection selection = menu.consumePendingIdea(
                        id, name, candidateImplementationId, outputKind);
                if (selection == null || !selection.recipe().equals(serverRecipe)) {
                    sendRequestError(player, pos, serverRecipe, "The generated choices are no longer valid.");
                    return;
                }
                selectedID = selection.id();
                selectedName = selection.name();
                selectedCandidateImplementationId = selection.candidateImplementationId();
                selectedOutputKind = selection.outputKind();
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

            // Variation history is scoped to this player, normalized concept and
            // exact positioned recipe. Modifier-book operations and explicit
            // regeneration preserve the existing item's identity instead.
            String variationConceptName = selectedName;
            VariationContext variationContext = !override && !serverRecipe.hasBookModifierWithTarget()
                    ? CraftVariationHistorySavedData.get(server).createContext(
                            player.getUUID(), variationConceptName, serverRecipe)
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
                    && "item".equals(selectedOutputKind)
                    && selectedCandidateImplementationId.isBlank()
                    && !BlockOutputIntent.requestsBlockOutput(
                            selectedName, selectedCandidateImplementationId, selectedOutputKind)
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
            if (!override && "block".equals(selectedOutputKind)) {
                var shaped = ShapedBlockRecipe.match(serverRecipe.items, selectedID)
                        .filter(found -> found.copiedBlock() == null || copiedFaces != null);
                if (shaped.isPresent()) {
                    try {
                        GeneratedBlock block = shaped.get().block(FileUtil.getBlockTextureFolder(), copiedFaces);
                        applyShapedBlockResult(level, player, menu, pos, selectedID, selectedName,
                                serverRecipe, taskID, block);
                    } catch (java.io.IOException | RuntimeException shapedError) {
                        applyGeneratedFailure(level, player, pos, serverRecipe, taskID, shapedError);
                    }
                    return;
                }
            }

            ItemStackArray recipeSnapshot = ItemStackArray.deepCopy(serverRecipe);

            // Stage 1 first classifies the exact live grid and chooses one
            // evidence-backed generic template. The original Visual Architect
            // then generates the actual PNG and fresh AICraft MainItem using
            // that exact template. The clean-room proof is stamped onto the
            // same output before the normal texture/result-slot installation.
            if (!override && "item".equals(selectedOutputKind)
                    && !serverRecipe.hasBookModifierWithTarget()) {
                try {
                    LiveRecipeSnapshot liveSnapshot = LiveRecipeSnapshot.capture(
                            level, recipeSnapshot.items, selectedName);
                    Stage1CraftingDesignService.DesignResult stage1 =
                            Stage1CraftingDesignService.design(liveSnapshot, selectedName);
                    if (stage1.status() == Stage1CraftingDesignService.Status.READY) {
                        String requiredTemplateId = stage1.plan().templateDecision()
                                .selected().orElseThrow().registryId();
                        String resultID = selectedID;
                        String resultName = selectedName;
                        new ItemGenerator().generate(
                                resultID, resultName, recipeSnapshot, player.getStringUUID(),
                                requiredTemplateId, "item", variationContext)
                                .whenComplete((generatedItem, generationError) -> server.execute(() -> {
                                    if (generationError != null) {
                                        applyGeneratedFailure(
                                                level, player, pos, recipeSnapshot, taskID, generationError);
                                        return;
                                    }
                                    try {
                                        if (generatedItem == null || generatedItem.generatedBlock() != null
                                                || generatedItem.itemStack() == null
                                                || generatedItem.itemStack().isEmpty()
                                                || generatedItem.rawTexture() == null
                                                || generatedItem.rawTexture().length == 0) {
                                            throw new IllegalStateException(
                                                    "Stage 1 requires the Visual Architect to return a fresh item and a real PNG texture.");
                                        }
                                        Stage1CraftingDesignService.StampResult stamped =
                                                Stage1CraftingDesignService.stampVisualArchitectOutput(
                                                        liveSnapshot, stage1.plan(), requiredTemplateId,
                                                        generatedItem.itemStack());
                                        if (!stamped.accepted()) {
                                            throw new IllegalStateException(
                                                    "Stage 1 rejected the Visual Architect result: "
                                                            + stamped.explanation());
                                        }
                                        applyGeneratedResult(level, player, menu, pos,
                                                resultID, resultName, variationConceptName,
                                                recipeSnapshot, taskID, generatedItem, variationContext);
                                    } catch (Throwable applyError) {
                                        applyGeneratedFailure(
                                                level, player, pos, recipeSnapshot, taskID, applyError);
                                    }
                                }));
                        return;
                    }
                } catch (RuntimeException stage1Error) {
                    applyGeneratedFailure(level, player, pos, recipeSnapshot, taskID, stage1Error);
                    return;
                }
            }

            String resultID = selectedID;
            String resultName = selectedName;
            new ItemGenerator().generate(
                    resultID, resultName, recipeSnapshot, player.getStringUUID(),
                    selectedCandidateImplementationId, selectedOutputKind, variationContext)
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
            BlockPos pos, String id, String name, ItemStackArray recipe,
            int taskID, GeneratedBlock block) throws java.io.IOException {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof AICraftingTableBlockEntity be)
                || !be.isGenerationActive(taskID, recipe)) {
            return;
        }

        ItemStack generatedStack = AIBlockInstaller.install(id, name, block);
        generatedStack.setCount(block.count());
        SpecialItemManager.get(level).put(generatedStack);

        ItemStack canonicalStack = SpecialItemManager.get(level).getItem(id);
        RecipeManager.get().addRecipe(canonicalStack, recipe.items, block.shapeless());
        if (be.armGeneratedResult(taskID, canonicalStack, recipe)
                && player.containerMenu == menu && menu.blockEntity == be) {
            menu.syncResultSlot(player);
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
                CompoundTag sourceData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                CompoundTag sourceAicraft = sourceData.getCompound("aicraft");
                int selectedResolution = sourceAicraft.contains("textureResolution")
                        ? sourceAicraft.getInt("textureResolution") : 16;
                selectedResolution = com.watermelon0117.aicraft.common.SpritePixelizer
                        .normalizeInventoryResolution(selectedResolution);
                processedTexture = TextureManager.applyTexture(generatedItem.rawTexture(), id, selectedResolution);

                CompoundTag appliedAicraft = sourceAicraft.copy();
                appliedAicraft.putInt("textureResolutionApplied", selectedResolution);
                appliedAicraft.putInt("textureWidth", selectedResolution);
                appliedAicraft.putInt("textureHeight", selectedResolution);
                appliedAicraft.putString("textureResolutionStatus", "APPLIED");
                sourceData.put("aicraft", appliedAicraft);
                itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(sourceData));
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
        if (generatedItem.generatedBlock() == null) {
            CraftVariationHistorySavedData.attachVariationMetadata(itemStack, variationContext);
        }
        SpecialItemManager.get(level).put(itemStack);
        ItemStack canonicalStack = SpecialItemManager.get(level).getItem(id);
        RecipeManager.get().addRecipe(canonicalStack, recipe.items, generatedItem.shapeless());
        if (be.armGeneratedResult(taskID, canonicalStack, recipe)) {
            if (generatedItem.generatedBlock() == null && variationContext != null
                    && variationContext.enabled()) {
                try {
                    CraftVariationHistorySavedData.get(level.getServer()).recordAcceptedVariant(
                            player.getUUID(), variationConcept, recipe, canonicalStack, variationContext);
                } catch (RuntimeException historyError) {
                    System.err.println("[AICraft] Could not persist accepted craft variation: "
                            + historyError.getMessage());
                }
            }
            if (processedTexture != null) {
                PacketHandler.sendToAllClients(new CAddTexturePacket(processedTextureId, processedTexture));
            }
            if (player.containerMenu == menu && menu.blockEntity == be) {
                menu.syncResultSlot(player);
            }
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
