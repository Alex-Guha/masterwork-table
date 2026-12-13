/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

/**
 * The GameTests' structures ({@code data/masterwork/structure}): NeoForge before 1.21.5 names a template within its
 * holder's namespace ({@code @PrefixGameTestTemplate(false)}); Fabric, and NeoForge from 1.21.5, take the full id
 */
public final class Templates {
    //? if neoforge && <1.21.11 {
    /** 1×1×1 */
    public static final String EMPTY = "empty";
    /** 9×4×9, nothing in it */
    public static final String ROOM = "room";
    //?} else {
    /*/^* 1×1×1 ^/
    public static final String EMPTY = "masterwork:empty";
    /^* 9×4×9, nothing in it ^/
    public static final String ROOM = "masterwork:room";
    *///?}

    private Templates() {
    }
}
