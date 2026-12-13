/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

/**
 * The GameTests' structures ({@code data/masterwork/structure}): NeoForge names a template within its holder's
 * namespace ({@code @PrefixGameTestTemplate(false)}), Fabric takes the full id
 */
public final class Templates {
    //? if neoforge {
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
