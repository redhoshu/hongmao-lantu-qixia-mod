package com.guoman.dimension.volumes.qixia.fx;

/** Phases for /qixiafx and combat actions. No particle type or spritesheet. */
public final class QixiaSkillParticles {
    private QixiaSkillParticles(){}
    public enum Segment {
        CHARGE("charge"),
        HIT("hit"),
        DISSIPATE("dissipate");

        public final String key;

        Segment(String key) {
            this.key = key;
        }

        public static Segment byName(String name) {
            for (Segment s : values()) {
                if (s.key.equals(name)) {
                    return s;
                }
            }
            return HIT;
        }
    }
}
