package gen_18;

import battlecode.common.Direction;

import java.util.Random;

public class Global {
    public static final Random rng = new Random();
    public static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };

    public enum GenericTowerType {
        NONE,
        PAINT,
        MONEY,
        DEFENSE
    }

    // pathfinding costs presets
    public static float[] wander = {.0f, .55f, 1.f, 2f};
    public static float[] safe = {.4f, .8f, 1.2f, 20.0f};
    public static float distanceBuff = .2f;

    // mopppers
    public static int robotSwingThreshold = 1; // + 1 of this needed to swing

    // splashers

    // soldiers
    public static int paintRefillTrigger = 50; // when to trigger refill
    public static int paintRefillStopper = 150; // when to stop refilling
    public static int roundsBeforeSRP = 0;
    public static int attackPaintThreshold = 25;
    public static int roundsBeforeAttackingRandomEmpties = 50;

}
