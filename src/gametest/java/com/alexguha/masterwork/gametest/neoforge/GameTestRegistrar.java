/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.neoforge;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.gametest.ClaimTests;
import com.alexguha.masterwork.gametest.DrawInTests;
import com.alexguha.masterwork.gametest.ExclusivityTests;
import com.alexguha.masterwork.gametest.MenuTests;
import com.alexguha.masterwork.gametest.RequirementTests;
import com.alexguha.masterwork.gametest.StorageTests;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The GameTests on NeoForge from 1.21.5 on: each {@link GameTest} method a test function
 * ({@code masterwork:<class>.<method>}) and a test instance of the same id, in an environment per batch so that a
 * batch of its own runs apart, as it did before
 */
@EventBusSubscriber(modid = MasterworkTable.MODID)
public final class GameTestRegistrar {
    private static final List<Class<?>> CLASSES = List.of(ClaimTests.class, DrawInTests.class, ExclusivityTests.class,
        MenuTests.class, RequirementTests.class, StorageTests.class);

    private GameTestRegistrar() {
    }

    private static ResourceLocation id(Method method) {
        return MasterworkTable.id(method.getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT) + "."
            + method.getName().toLowerCase(Locale.ROOT));
    }

    private static List<Method> tests(Class<?> type) {
        return java.util.Arrays.stream(type.getDeclaredMethods())
            .filter(method -> method.isAnnotationPresent(GameTest.class)).toList();
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            for (Class<?> type : CLASSES) {
                Object instance = instance(type);
                for (Method method : tests(type)) {
                    Consumer<GameTestHelper> function = helper -> {
                        try {
                            method.invoke(Modifier.isStatic(method.getModifiers()) ? null : instance, helper);
                        } catch (InvocationTargetException e) {
                            if (e.getCause() instanceof RuntimeException runtime) {
                                throw runtime;
                            }
                            throw new IllegalStateException(e.getCause());
                        } catch (IllegalAccessException e) {
                            throw new IllegalStateException(e);
                        }
                    };
                    registry.register(id(method), function);
                }
            }
        });
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        //? if >=26.1 {
        /*Map<String, Holder<TestEnvironmentDefinition<?>>> environments = new HashMap<>();
        *///?} else {
        Map<String, Holder<TestEnvironmentDefinition>> environments = new HashMap<>();
        //?}
        for (Class<?> type : CLASSES) {
            for (Method method : tests(type)) {
                GameTest test = method.getAnnotation(GameTest.class);
                var environment = environments.computeIfAbsent(test.batch(), batch ->
                    event.registerEnvironment(MasterworkTable.id(batch.isEmpty() ? "default" : "batch_" + batch),
                        new TestEnvironmentDefinition.AllOf(List.of())));
                ResourceLocation id = id(method);
                event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, Ids.parse(test.template()), test.timeoutTicks(), 0, true,
                        Rotation.NONE)));
            }
        }
    }

    private static Object instance(Class<?> type) {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("A test class needs a public constructor without arguments: " + type, e);
        }
    }
}
