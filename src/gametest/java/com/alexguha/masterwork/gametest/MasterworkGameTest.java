/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A GameTest, from 1.21.5 on (vanilla dropped its {@code @GameTest} annotation for registered test functions and
 * instances): the tests keep writing {@code @GameTest(...)}, which Stonecutter points here on those nodes, and the
 * loader's registrar ({@code gametest.neoforge.GameTestRegistrar}) registers each method. The attributes are the ones
 * our tests use of vanilla's.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface MasterworkGameTest {
    /** The structure, a full id ({@link Templates}) */
    String template();

    /** Tests of one batch run side by side; a batch of its own keeps a test apart */
    String batch() default "";

    int timeoutTicks() default 100;
}
