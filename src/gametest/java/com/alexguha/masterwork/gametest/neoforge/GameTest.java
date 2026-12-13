/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.neoforge;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A GameTest on NeoForge from 1.21.5 on (vanilla dropped its {@code @GameTest} annotation for registered test functions
 * and instances): the tests' {@code @GameTest(...)} is this one on those nodes (their import says so), and
 * {@link GameTestRegistrar} registers each method. The attributes are the ones our tests use of vanilla's.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
    /** The structure, a full id ({@code Templates}) */
    String template();

    /** Tests of one batch run side by side; a batch of its own keeps a test apart */
    String batch() default "";

    int timeoutTicks() default 100;
}
