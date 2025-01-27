package gen_18;

import battlecode.common.Direction;
import battlecode.common.MapLocation;

import java.util.Random;

public class Global {
    public static final Random rng = new Random();
    public static MapLocation mapCenter;
    public static int mapSize;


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
    public static int defenseTowerSpawnDistanceFromCenterSmall;


    public enum GenericTowerType {
        NONE,
        PAINT,
        MONEY,
        DEFENSE
    }

    // map based parameters
    public static int maxMapSizeForPaintTowerFirst = 700;
    public static int maxMapSizeForDefenseTowerInMiddle = 700;
    public static int defenseTowerSpawnDistanceFromCenter = 36; // 6 tiles basically


    // pathfinding costs presets

    // its a little weird
    // FORMATTING : AllyCost / EmptyCost / EnemyCost / RepeatedPositionCost, LessDistanceBuff <- if the distance goes down increases preference for that tile
    // rn setting distance buff to 0 is good
    // value other than 0 causes them to get in loops of last 8 positions

    public static float[] emptyor = {.0f, .0f, 1.f, 2f, 0.0f};
    public static float[] wander = {.0f, .0f, 1.f, 2f, 0.0f};
    public static float[] safe = {.4f, .8f, 1.2f, 20.0f, 0.0f};
    public static float[] splasher = {.0f, .0f, 1.f, 2f, 0.0f};

    // mopppers
    public static int robotSwingThreshold = 1; // + 1 of this needed to swing

    // splashers
    public static int roundsForInitialSplashingRuins = 50; // set to zero if you don't want to do this

    // soldiers
    public static int roundsBeforeSRP = 0;
    public static int attackPaintThreshold = 25;
    public static int roundsBeforeAttackingRandomEmpties = 50;
    public static int srpXOffset = 2;
    public static int srpYOffset = 2;

}
