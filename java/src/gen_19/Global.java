package gen_19;

import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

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

    public enum GenericTowerType {
        NONE,
        PAINT,
        MONEY,
        DEFENSE
    }

    // map based parameters
    public static int maxMapSizeForPaintTowerFirst = 700;
    public static int maxMapSizeForDefenseTowerInMiddle = 700;
    public static int defenseTowerSpawnDistanceFromCenter = 100; // sqrt of this is the actual tile distance


    // pathfinding costs presets

    // its a little weird
    // FORMATTING : AllyTileCost / EmptyTileCost / EnemyTileCost / RepeatedPositionCost, LessDistanceBuff / TileSparsityBuff / AllyRobotCost
    // rn setting distance buff to 0 is good
    // value other than 0 causes them to get in loops of last 8 positions
    // THIS AFFECTS THE GAME ALOT SO TUNE WELL PLEASE!
    public static float[] attack = {0.0f, 0.0f, 0.0f, 2.0f, 0.0f, 0.0f, 0.05f};
    public static float[] normal = {-0.1f, 0.0f, 0.1f, 2.0f, 0.4f, 0.1f, 0.05f};
    public static float[] mopper = {-0.1f, 0.1f, 0.5f, 2.0f, 0.0f, 0.1f, 0.02f}; // need to be scared af
    public static float[] splasher = {.0f, .0f, 0.0f, 2.0f, 2.0f, 0.2f, .05f}; // these need to be slightly suicidal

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


    public static void initializeGlobalsAndNav (RobotController rc) throws GameActionException {
        Global.mapCenter = new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2);
        Global.mapSize = rc.getMapHeight()*rc.getMapWidth();
        Navigation.spawnLocation = rc.getLocation();
        Navigation.wanderTarget = Navigation.spawnLocation;

        // offset srp creation based on spawn quadrant?
//            if (Navigation.spawnLocation.x > Global.mapCenter.x){
//                if ((rc.getMapWidth()-1)%4!=2){
//                    Global.srpXOffset = 0;
//                }
//            }
//            else {
//                Global.srpXOffset = 2;
//            }
//
//            if (Navigation.spawnLocation.y > Global.mapCenter.y){
//                if ((rc.getMapHeight()-1)%4!=2){
//                    Global.srpYOffset = 0;
//                }
//            }
//            else {
//                Global.srpYOffset = 2;
//            }
    }

}
