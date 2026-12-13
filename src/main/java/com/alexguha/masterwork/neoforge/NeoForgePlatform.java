/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.MasterworkConfig;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.Container;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** {@link Platform} on NeoForge: deferred registers, the mod bus's events and the game bus's. */
final class NeoForgePlatform implements Platform {
    private final IEventBus modEventBus;
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();
    /** The blocks with an item handler provider, every mod's: known once every mod has registered its providers */
    private Set<Block> blocksWithItems = Set.of();
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Blocks whose item storage provider threw, each named in the log once */
    private final Set<Block> failedProviders = ConcurrentHashMap.newKeySet();
    /** Payloads registered during init, handed to NeoForge when it asks for them */
    private final List<Consumer<PayloadRegistrar>> payloads = new ArrayList<>();

    NeoForgePlatform(IEventBus modEventBus) {
        this.modEventBus = modEventBus;
        DeferredRegister<MapCodec<? extends ICondition>> conditions =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, MasterworkTable.MODID);
        conditions.register("config", () -> ConfigCondition.CODEC);
        conditions.register(modEventBus);
        // the lowest priority, so that it runs after every mod has registered its providers
        modEventBus.addListener(EventPriority.LOWEST, RegisterCapabilitiesEvent.class, event ->
            blocksWithItems = BuiltInRegistries.BLOCK.stream()
                .filter(block -> event.isBlockRegistered(Capabilities.ItemHandler.BLOCK, block))
                .collect(Collectors.toUnmodifiableSet()));
        modEventBus.addListener(RegisterPayloadHandlersEvent.class, event -> {
            PayloadRegistrar registrar = event.registrar("1");
            payloads.forEach(payload -> payload.accept(registrar));
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(ResourceKey<Registry<T>> registry, String name,
                                                 Supplier<I> factory) {
        DeferredRegister<T> register = (DeferredRegister<T>) registers.computeIfAbsent(registry, key -> {
            DeferredRegister<T> created = DeferredRegister.create(registry, MasterworkTable.MODID);
            created.register(modEventBus);
            return created;
        });
        return register.register(name, factory);
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends ItemLike> item) {
        modEventBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() != tab) {
                return;
            }
            ItemStack anchor = new ItemStack(after);
            ItemStack stack = new ItemStack(item.get());
            // insertAfter throws when the anchor is missing, which another mod or a pack can arrange
            if (event.getParentEntries().contains(anchor) && event.getSearchEntries().contains(anchor)) {
                event.insertAfter(anchor, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            } else {
                event.accept(stack);
            }
        });
    }

    @Override
    public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> commands) {
        // the game bus, not the mod bus: the server builds its commands at every start and every /reload
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> commands.accept(event.getDispatcher()));
    }

    @Override
    public MasterworkConfig config() {
        return NeoForgeConfig.INSTANCE;
    }

    /**
     * After the server's tags are bound, which follows every reload listener (other mods' and scripts' recipe changes
     * included) and precedes sending players the recipes; the recipe manager from the reload that led to it
     */
    @Override
    public void onRecipesLoaded(BiConsumer<RecipeManager, HolderLookup.Provider> listener) {
        // the highest priority: the first of the mods' listeners, which run in order after vanilla's (recipes included)
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, AddReloadListenerEvent.class, event -> {
            ReloadableServerResources resources = event.getServerResources();
            event.addListener((ResourceManagerReloadListener) manager ->
                listener.accept(resources.getRecipeManager(), event.getRegistryAccess()));
        });
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean mayHoldItems(Block block) {
        return blocksWithItems.contains(block);
    }

    @Override
    public @Nullable ItemSource itemSource(ServerLevel level, BlockPos pos) {
        IItemHandler handler;
        try {
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        } catch (RuntimeException e) {
            // another mod's provider: that block holds nothing for the table, rather than breaking its menu
            if (failedProviders.add(level.getBlockState(pos).getBlock())) {
                LOGGER.error("The item storage of {} failed; the table leaves those blocks out",
                    level.getBlockState(pos).getBlock(), e);
            }
            return null;
        }
        return handler == null ? null : new ItemHandlerSource(handler, pos.immutable());
    }

    @Override
    public boolean testsComponents(Ingredient ingredient) {
        return !ingredient.isSimple();
    }

    @Override
    public boolean matchesListedItems(Ingredient ingredient) {
        return !ingredient.isCustom();
    }

    @Override
    public ItemStack craftingRemainder(ItemStack item) {
        return item.getCraftingRemainingItem();
    }

    @Override
    public <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    Consumer<T> handler) {
        payloads.add(registrar -> registrar.playToClient(type, codec, (payload, context) -> handler.accept(payload)));
    }

    @Override
    public <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    BiConsumer<T, ServerPlayer> handler) {
        payloads.add(registrar -> registrar.playToServer(type, codec,
            (payload, context) -> handler.accept(payload, (ServerPlayer) context.player())));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        // a player without our channel (a mock player in a GameTest) gets nothing; a fake player's connection has no
        // network channel at all, and asking it about ours would throw
        if (player.connection.getConnection().channel() != null && player.connection.hasChannel(payload)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    @Override
    public void onDataSentToPlayers(Consumer<ServerPlayer> listener) {
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, event -> event.getRelevantPlayers().forEach(listener));
    }

    @Override
    public void onServerTick(Consumer<MinecraftServer> listener) {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> listener.accept(event.getServer()));
    }

    @Override
    public void fireItemCrafted(ServerPlayer player, ItemStack result, Container ingredients) {
        EventHooks.firePlayerCraftingEvent(player, result, ingredients);
    }
}
