package com.guoman.dimension.client.rig;
public final class Stage12Lens {
    private static int index=-1;
    public static void frame(int t){
        index=t;
        UmbrellaPlay.clock=live->index;
    }
    public static boolean ready(){return index>=0 && index==UmbrellaPlay.drawn;}
    public static void reset(){UmbrellaPlay.clock=t->t;}
}
