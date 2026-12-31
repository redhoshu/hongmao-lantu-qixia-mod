package com.guoman.dimension.client.fx;

/** QA only. Omit the submitted layers for one frame, leaving rig, camera and lighting untouched. */
public final class WhiteControl {
    private WhiteControl(){}
    public static void omit(){MartialLibrary.clear();}
}
