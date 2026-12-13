/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.FileConfig;
import com.alexguha.masterwork.config.MasterworkConfig;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** {@link com.alexguha.masterwork.platform.Platform} on Fabric: Fabric API's events, registries written at once. */
public final class FabricPlatform implements com.alexguha.masterwork.platform.Platform {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Blocks whose item storage lookup threw, each named in the log once */
    private final Set<Block> failedProviders = ConcurrentHashMap.newKeySet();
    /** Whether each block may have item storage, worked out the first time a table's scan meets it */
    private final Map<Block, Boolean> mayHoldItems = new ConcurrentHashMap<>();
    private final MasterworkConfig config =
        new FileConfig(FabricLoader.getInstance().getConfigDir().resolve(MasterworkTable.MODID + "-common.toml"));
    private final List<BiConsumer<RecipeManager, HolderLookup.Provider>> recipeListeners = new ArrayList<>();
    /** The payloads the server sends and what the client does with each, registered by the client entry point */
    public final List<Clientbound<?>> clientbound = new ArrayList<>();
    /** Sends a payload to the server: set by the client entry point (Fabric's client networking is client-only) */
    private static Consumer<CustomPacketPayload> toServer = payload -> {
        throw new IllegalStateException("Payloads go to the server from a client only");
    };

    public static void setToServer(Consumer<CustomPacketPayload> sender) {
        toServer = sender;
    }

    public record Clientbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
    }

    FabricPlatform() {
        net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions.register(ConfigCondition.TYPE);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(ResourceKey<Registry<T>> registry, String name, Supplier<I> factory) {
        Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location());
        if (target == null) {
            throw new IllegalArgumentException("No registry " + registry.location());
        }
        I registered = Registry.register(target, ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, name),
            factory.get());
        return () -> registered;
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends ItemLike> item) {
        // after the anchor, or at the end of the tab if it lacks it
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> entries.addAfter(after, item.get()));
    }

    @Override
    public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> commands) {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> commands.accept(dispatcher));
    }

    @Override
    public boolean mayHoldItems(Block block) {
        // Fabric names no list of blocks with storage: a block with a provider of its own, or with a block entity
        // (every container falls back to the inventory provider), may have some
        return mayHoldItems.computeIfAbsent(block,
            key -> key instanceof EntityBlock || ItemStorage.SIDED.getProvider(key) != null);
    }

    @Override
    public @Nullable ItemSource itemSource(ServerLevel level, BlockPos pos) {
        Storage<ItemVariant> storage;
        try {
            storage = ItemStorage.SIDED.find(level, pos, null);
        } catch (RuntimeException e) {
            // another mod's provider: that block holds nothing for the table, rather than breaking its menu
            if (failedProviders.add(level.getBlockState(pos).getBlock())) {
                LOGGER.error("The item storage of {} failed; the table leaves those blocks out",
                    level.getBlockState(pos).getBlock(), e);
            }
            return null;
        }
        return storage == null ? null : new StorageSource(storage, pos.immutable(),
            level.getBlockEntity(pos) instanceof WorldlyContainer worldly ? worldly : null);
    }

    @Override
    public boolean testsComponents(Ingredient ingredient) {
        return ingredient.requiresTesting();
    }

    @Override
    public boolean matchesListedItems(Ingredient ingredient) {
        CustomIngredient custom = ingredient.getCustomIngredient();
        return custom == null;
    }

    @Override
    public ItemStack craftingRemainder(ItemStack item) {
        return item.getRecipeRemainder();
    }

    @Override
    public <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    Consumer<T> handler) {
        PayloadTypeRegistry.playS2C().register(type, codec);
        clientbound.add(new Clientbound<>(type, handler));
    }

    @Override
    public <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    BiConsumer<T, ServerPlayer> handler) {
        PayloadTypeRegistry.playC2S().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload, context.player()));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        // a player without our channel (a mock player in a GameTest, a fake player) gets nothing
        if (player.connection != null && ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        toServer.accept(payload);
    }

    @Override
    public void onDataSentToPlayers(Consumer<ServerPlayer> listener) {
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> listener.accept(player));
    }

    @Override
    public void onServerTick(Consumer<MinecraftServer> listener) {
        ServerTickEvents.END_SERVER_TICK.register(listener::accept);
    }

    @Override
    public MasterworkConfig config() {
        return config;
    }

    /** Right after the recipe manager takes the loaded recipes, before other mods' reload listeners run (a mixin) */
    @Override
    public void onRecipesLoaded(BiConsumer<RecipeManager, HolderLookup.Provider> listener) {
        recipeListeners.add(listener);
    }

    /** From {@code RecipeManagerMixin}: the manager just took its recipes */
    public void recipesLoaded(RecipeManager recipes, HolderLookup.Provider registries) {
        recipeListeners.forEach(listener -> listener.accept(recipes, registries));
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public void fireItemCrafted(ServerPlayer player, ItemStack result, Container ingredients) {
        // Fabric has no crafting event: the result's own onCraftedBy is all a crafting grid calls too
    }
}
