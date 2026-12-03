/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.platform;

import com.alexguha.masterwork.config.MasterworkConfig;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.brigadier.CommandDispatcher;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * What the common code needs from the mod loader. Each loader's entry point implements it and hands it to
 * {@link com.alexguha.masterwork.MasterworkTable#init} at startup, before anything is registered.
 */
public interface Platform {
    /**
     * Registers what {@code factory} makes as {@code masterwork:<name>} in {@code registry}, when the loader registers
     * that registry. Call during {@code init}; the returned supplier gives the object once it is registered.
     */
    <T, I extends T> Supplier<I> register(ResourceKey<Registry<T>> registry, String name, Supplier<I> factory);

    /** Lists {@code item} in the creative tab {@code tab}, right after {@code after} (at the end if the tab lacks it). */
    void addToCreativeTab(ResourceKey<CreativeModeTab> tab, ItemLike after, Supplier<? extends ItemLike> item);

    /** Adds commands: {@code commands} is given the server's command dispatcher each time the server builds its commands. */
    void registerCommands(Consumer<CommandDispatcher<CommandSourceStack>> commands);

    /** Whether blocks of this kind can have item storage; asked of every block around a table, so it must be cheap */
    boolean mayHoldItems(Block block);

    /** The item storage of the block at {@code pos}, all its slots whatever the side; null if it has none */
    @Nullable ItemSource itemSource(ServerLevel level, BlockPos pos);

    /**
     * Whether the ingredient looks at items' components itself (a loader's custom ingredient, such as one asking for
     * an enchantment), so it may match damaged, enchanted or named items that plain ingredients leave alone
     */
    boolean testsComponents(Ingredient ingredient);

    /**
     * Whether the ingredient matches exactly the items it lists ({@link Ingredient#getItems()}), whatever their
     * components: a plain item or tag ingredient, not a loader's custom one
     */
    boolean matchesListedItems(Ingredient ingredient);

    /** What is left of one item once it is used in a craft: an empty bucket for a milk bucket, nothing for most */
    ItemStack craftingRemainder(ItemStack item);

    /**
     * Registers a payload the server sends to players. {@code handler} runs on the client's main thread; it must not
     * name client classes itself (the dedicated server loads it too): it goes through {@code ClientHooks}.
     */
    <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                             StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                             Consumer<T> handler);

    /** Registers a payload players send to the server; {@code handler} runs on the server thread with the sender */
    <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                             StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                             BiConsumer<T, ServerPlayer> handler);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** From the client only */
    void sendToServer(CustomPacketPayload payload);

    /** {@code listener} is called for each player who gets the server's data: at login, and for everyone after /reload */
    void onDataSentToPlayers(Consumer<ServerPlayer> listener);

    /** Calls {@code listener} at the end of each server tick */
    void onServerTick(Consumer<MinecraftServer> listener);

    /** The mod's settings */
    MasterworkConfig config();

    /**
     * {@code listener} gets the server's recipes after every load (startup and /reload), once every other mod, pack and
     * script has had its say, and before players are sent them
     */
    void onRecipesLoaded(BiConsumer<RecipeManager, RegistryAccess> listener);

    /** Whether the mod with this id is loaded: optional integrations load only with their mod */
    boolean isModLoaded(String modId);

    /** Tells other mods that {@code player} crafted {@code result} (NeoForge's ItemCraftedEvent), as a crafting grid does */
    void fireItemCrafted(ServerPlayer player, ItemStack result, Container ingredients);
}
