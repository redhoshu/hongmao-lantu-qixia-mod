package com.guoman.dimension.volumes.qixia.combat;
public final class UnionTrace {
    private UnionTrace(){}
    public static String lastId(){return CombatStroke.latest()==null?"":CombatStroke.latest().art();}
    public static int lead(){return CombatStroke.latest()==null?-99:CombatStroke.latest().ticks();}
    public static long messages(){return CombatStroke.sent();}
}
