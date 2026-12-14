/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.MasterworkConfig;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * {@link Platform} on Forge 1.20.1: deferred registers, the mod bus's events and the game bus's, and our payloads over
 * one Forge channel (each sent in an envelope naming its type, as later versions' payloads name themselves).
 */
final class ForgePlatform implements Platform {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PROTOCOL = "1";

    private final IEventBus modEventBus;
    private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new HashMap<>();
    /** Blocks whose item storage threw, each named in the log once */
    private final Set<Block> failedProviders = ConcurrentHashMap.newKeySet();
    private final SimpleChannel channel = NetworkRegistry.newSimpleChannel(MasterworkTable.id("main"), () -> PROTOCOL,
        PROTOCOL::equals, PROTOCOL::equals);
    private final Map<ResourceLocation, Handler<?>> toClient = new HashMap<>();
    private final Map<ResourceLocation, Handler<?>> toServer = new HashMap<>();

    /** How a payload of one type is written, read and handled */
    private record Handler<T extends CustomPacketPayload>(StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                          BiConsumer<T, @Nullable ServerPlayer> handle) {
        @SuppressWarnings("unchecked")
        void encode(CustomPacketPayload payload, FriendlyByteBuf buf) {
            codec.encode(new RegistryFriendlyByteBuf(buf), (T) payload);
        }
    }

    /** A payload on its way to a player, then to the server: its type's id, then its body */
    private record ToClient(CustomPacketPayload payload) {
    }

    private record ToServer(CustomPacketPayload payload) {
    }

    ForgePlatform(IEventBus modEventBus) {
        this.modEventBus = modEventBus;
        channel.messageBuilder(ToClient.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder((message, buf) -> write(toClient, message.payload(), buf))
            .decoder(buf -> new ToClient(read(toClient, buf)))
            .consumerMainThread((message, context) -> handle(toClient, message.payload(), null))
            .add();
        channel.messageBuilder(ToServer.class, 1, NetworkDirection.PLAY_TO_SERVER)
            .encoder((message, buf) -> write(toServer, message.payload(), buf))
            .decoder(buf -> new ToServer(read(toServer, buf)))
            .consumerMainThread((message, context) -> handle(toServer, message.payload(), context.get().getSender()))
            .add();
    }

    private static void write(Map<ResourceLocation, Handler<?>> handlers, CustomPacketPayload payload, FriendlyByteBuf buf) {
        ResourceLocation id = payload.type().id();
        buf.writeResourceLocation(id);
        handlers.get(id).encode(payload, buf);
    }

    private static CustomPacketPayload read(Map<ResourceLocation, Handler<?>> handlers, FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        Handler<?> handler = handlers.get(id);
        if (handler == null) {
            throw new IllegalStateException("No Masterwork payload " + id);
        }
        return handler.codec().decode(new RegistryFriendlyByteBuf(buf));
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> void handle(Map<ResourceLocation, Handler<?>> handlers,
                                                              CustomPacketPayload payload, @Nullable ServerPlayer player) {
        Handler<T> handler = (Handler<T>) handlers.get(payload.type().id());
        handler.handle().accept((T) payload, player);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T, I extends T> Supplier<I> register(ResourceKey<Registry<T>> registry, String name, Supplier<I> factory) {
        DeferredRegister<T> register = (DeferredRegister<T>) registers.computeIfAbsent(registry, key -> {
            DeferredRegister<T> created = DeferredRegister.create(registry, MasterworkTable.MODID);
            created.register(modEventBus);
            return created;
        });
        return register.register(name, factory);
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends ItemLike> item) {
        modEventBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() != tab) {
                return;
            }
            ItemStack anchor = new ItemStack(after);
            ItemStack stack = new ItemStack(item.get());
            if (event.getEntries().contains(anchor)) {
                event.getEntries().putAfter(anchor, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            } else {
                event.accept(stack);
            }
        });
    }

    @Override
    public void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> commands) {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> commands.accept(event.getDispatcher()));
    }

    @Override
    public MasterworkConfig config() {
        return ForgeConfig.INSTANCE;
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    /** On Forge a block entity offers its storage itself: any block with one may */
    @Override
    public boolean mayHoldItems(Block block) {
        return block instanceof EntityBlock;
    }

    @Override
    public @Nullable ItemSource itemSource(ServerLevel level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) {
            return null;
        }
        IItemHandler handler;
        try {
            handler = entity.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null);
        } catch (RuntimeException e) {
            // another mod's capability: that block holds nothing for the table, rather than breaking its menu
            if (failedProviders.add(level.getBlockState(pos).getBlock())) {
                LOGGER.error("The item storage of {} failed; the table leaves those blocks out",
                    level.getBlockState(pos).getBlock(), e);
            }
            return null;
        }
        if (handler == null) {
            return null;
        }
        // Forge's plain wrapper of a container that says per face what it gives, the block's own or another's it
        // forwards (a multiblock's input): the faces decide (ItemHandlerSource)
        WorldlyContainer faces = handler.getClass() == InvWrapper.class
            && ((InvWrapper) handler).getInv() instanceof WorldlyContainer worldly ? worldly : null;
        return new ItemHandlerSource(handler, pos.immutable(), faces);
    }

    @Override
    public boolean testsComponents(Ingredient ingredient) {
        return !ingredient.isSimple();
    }

    @Override
    public boolean matchesListedItems(Ingredient ingredient) {
        return ingredient.isVanilla();
    }

    @Override
    public ItemStack craftingRemainder(ItemStack item) {
        return item.getCraftingRemainingItem();
    }

    @Override
    public <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    Consumer<T> handler) {
        toClient.put(type.id(), new Handler<>(codec, (payload, player) -> handler.accept(payload)));
    }

    @Override
    public <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    BiConsumer<T, ServerPlayer> handler) {
        toServer.put(type.id(), new Handler<>(codec, (payload, player) -> {
            if (player != null) {
                handler.accept(payload, player);
            }
        }));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        // a player without our channel (a mock player in a GameTest, a machine's stand-in) gets nothing
        if (player.connection != null && player.connection.connection != null
            && player.connection.connection.channel() != null && channel.isRemotePresent(player.connection.connection)) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), new ToClient(payload));
        }
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        channel.sendToServer(new ToServer(payload));
    }

    @Override
    public void onDataSentToPlayers(Consumer<ServerPlayer> listener) {
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() != null) {
                listener.accept(event.getPlayer());
            } else {
                event.getPlayerList().getPlayers().forEach(listener);
            }
        });
    }

    @Override
    public void onServerTick(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                listener.accept(event.getServer());
            }
        });
    }

    @Override
    public void fireItemCrafted(ServerPlayer player, ItemStack result, Container ingredients) {
        ForgeEventFactory.firePlayerCraftingEvent(player, result, ingredients);
    }
}
