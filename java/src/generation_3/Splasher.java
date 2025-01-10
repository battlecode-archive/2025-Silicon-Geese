package generation_3;

import battlecode.common.*;

import java.util.HashSet;
import java.util.Random;

public class Splasher {

    public static final int[] SPLASHER_OVERWRITEABLE_IDXS = {
                /*-18,*/
            -10,  -9,  -8,
    /*-2,*/  -1,   0,   1,  /*2,*/
              8,   9,  10,
                /*18,*/
    }; // offset by these amounts (from attack center) when
    // scanning for already-painted tiles that the splasher is able to overwrite enemy paint from

    public static final int[] SPLASHER_PAINTABLE_IDXS = {
            -18, -2, 2, 18
    }; // offset by these amounts (from attack center) when
    // scanning for already-painted tiles that the splasher CANNOT overwrite enemy paint (can only paint empty tiles)

    public static final Direction[] EVAL_ORDER = {
            Direction.WEST,
            Direction.NORTHWEST,
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            null
    };

    // vv TUNABLE PARAMETERS ///////////////////////////////////////

    /** chance on spawn to be aggressive */
    public static final float AGGRESSIVE_CHANCE = 0.5f;

    /** start retreating if paint gets below this percentage of max paint */
    public static final float RETREAT_PAINT_THRESHOLD = 0.3f;

    /** threshold below which the splasher wont attack anything (even if it can), and instead wanders */
    public static final int ATTACK_EVAL_THRESHOLD = 10;

    /**
     * prefix-sum thresholds for randomly altering the direction of movement.
     * Select a random float from 0.0->1.0, then find the idx of first ele of
     * this array that is greater than it. to obtain the direction id offset,
     * take `firstGreaterIdx - 4`.
     * Order:
     * [-4, -3, -2, -1, 0, +1, +2, +3]
     */
    public static final float[] RANDOM_MOVEMENT_PREFIXSUMS = {
            0.01f, 0.03f, 0.08f, 0.18f, 0.83f, 0.93f, 0.98f, 1.0f
    };

    // ^^ TUNABLE PARAMETERS ///////////////////////////////////////

    /** `True`: aggressive splasher. `False`: exploratory splasher. See google doc section "Splasher Strat #2" */
    public static boolean isAggressive = true;

    public static MapLocation retreatTower;
    public static HashSet<MapLocation> blacklistedRetreatTowers; // NON-PAINT TOWERS ONLY. use only when we are retreating
    public static boolean retreating; // = true means we dont care about wanderTarget or Dir, we prioritize going back to retreatTower
    public static MapLocation wanderTarget;
    public static Direction wanderDirection; // has priority over ^^^

    /**
     * call on spawn
     */
    public static void initSplasher(RobotController rc) {

        retreatTower = rc.getLocation();
        retreating = false;

        Random rng = new Random();
        isAggressive = rng.nextFloat() < AGGRESSIVE_CHANCE; // set life goal randomly on birth
    }

    public static void runSplasher(RobotController rc) throws GameActionException {

        // sense surroundings once
        MapInfo[] surr = rc.senseNearbyMapInfos();

        scanForRetreatTower(rc);
        refillPaintIfRetreating(rc);

        // evaluate attack options
        Direction maxEvalDir = null;
        int maxEval = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {

            // NOTE - this also contains sensing
            int newEval = evaluateAttackInDirection(rc, surr, EVAL_ORDER[i]);
            if (newEval > maxEval) {
                maxEval = newEval;
                maxEvalDir = EVAL_ORDER[i];
            }
            // attackOptionEvals[i] = evaluateAttackInDirection(rc, EVAL_ORDER[i]);
        }

        if (rc.isActionReady()) {
            if (maxEval >= ATTACK_EVAL_THRESHOLD) {
                // attack in direction of max eval
                MapLocation attackCenter = getCenterOfAttackInDirection(rc, maxEvalDir);
                rc.attack(attackCenter);
            }
        }

        updateWanderTarget(rc, maxEvalDir, maxEval >= ATTACK_EVAL_THRESHOLD);
        moveIfPossible(rc);
    }

    /**
     * Controls movement logic for splashers.
     * try to call this on every round
     * @param rc robotController
     * @param maxEvalDir attack direciton with highest eval
     * @param shouldSetNewWander should we switch the wander target to that direction?
     *                     (if all attacks were bad, e.g. if the splasher is stuck
     *                     in a large body of ally paint, then we just go randomly)
     */
    private static void updateWanderTarget(RobotController rc, Direction maxEvalDir, boolean shouldSetNewWander) {

        // if paint is low: set wander target to memorized paint tower, set retreat = true
        if (rc.getPaint() < RETREAT_PAINT_THRESHOLD * rc.getType().paintCapacity) {
            wanderTarget = retreatTower;
            retreating = true;
        } else {
            retreating = false;
        }

        // If no current wander target:
        // Set new target in the direction of the HIGHEST-EVALUATED non-centered-on-self attack region (since this likely corresponds with a direction that most matches what this splasher’s life goal is).
        // Then, move toward wander target
        // if best dir wasnt center and its not garbage
        if (shouldSetNewWander && maxEvalDir != null) {
            wanderDirection = maxEvalDir;
        } else {
            wanderDirection = null;
            wanderTarget = pickRandomWanderTarget(rc);
        }
    }

    /**
     * Handles the movement action of the splasher, if it can move rn
     * @return true if movement made, false if no move made
     */
    private static boolean moveIfPossible(RobotController rc) throws GameActionException {

        if (!rc.isMovementReady()) {
            return false;
        }

        Direction mainDirection = wanderDirection != null? wanderDirection : rc.getLocation().directionTo(wanderTarget);

        // chance to go in diff direction:
        Direction newDirection = dampenMovement(mainDirection);
        if (rc.canMove(newDirection)) {
            rc.move(newDirection);
        }
        // fallbacks
        else if (rc.canMove(newDirection.rotateRight())) {
            rc.move(newDirection.rotateRight());
        }
        else if (rc.canMove(newDirection.rotateLeft())) {
            rc.move(newDirection.rotateLeft());
        }
        else if (rc.canMove(newDirection.rotateRight().rotateRight())) {
            rc.move(newDirection.rotateRight().rotateRight());
        }
        else if (rc.canMove(newDirection.rotateLeft().rotateLeft())) {
            rc.move(newDirection.rotateLeft().rotateLeft());
        }
        else if (rc.canMove(newDirection.rotateRight().rotateRight().rotateRight())) {
            rc.move(newDirection.rotateRight().rotateRight().rotateRight());
        }
        else if (rc.canMove(newDirection.rotateLeft().rotateLeft().rotateLeft())) {
            rc.move(newDirection.rotateLeft().rotateLeft().rotateLeft());
        }
        // else: just give up lol. pretty sure this many is dumb tho ^^^

        return true;
    }

    /**
     * "Dampens" movement by probabilistically moving in different directions other
     * than the current intended direction.<br>
     *
     * This is a general purpose function. try not to use this if theres
     * a higher priority action currently in progress though, such as
     * going back to a tower to refill on paint
     * <br>
     * Hardcoded chances as of now:<br>
     * 1 "rotation" left or right: 10% each<br>
     * 2 "rotations" left or right: 5% each<br>
     * 3 "rotations" left or right: 2% each<br>
     * 4 rotations (complete opposite direction): 1%
     * <br>
     * If mainDirection is Direction.CENTER or null, then picks a random direction (which could still be center)
     * @param mainDirection intended direction
     * @return a new "randomized" direction to travel in.
     */
    private static Direction dampenMovement(Direction mainDirection) {

        Random rng = new Random();

        // center or null case - pick completely at random
        if (mainDirection == Direction.CENTER || mainDirection == null) {
            return Direction.values()[rng.nextInt(0, Direction.values().length)];
        }

        // actual direction - apply the 65-10-5-2-1 thingy
        float randF = rng.nextFloat();
        int len = RANDOM_MOVEMENT_PREFIXSUMS.length;
        int firstGreaterIndex = len - 1;
        for (int i = 0; i < len; i++) {
            if (RANDOM_MOVEMENT_PREFIXSUMS[i] > randF) {
                firstGreaterIndex = i;
                break;
            }
        }

        // offset the direction by specified amount
        int newDirectionOrdinal = mainDirection.getDirectionOrderNum() + (firstGreaterIndex - 4);

        // this is only here cuz java % can return negative values ._.
        int eulerianRemainder = (newDirectionOrdinal % 8 > 0)? newDirectionOrdinal % 8 : newDirectionOrdinal % 8 + 8;

        return Direction.values()[eulerianRemainder + 1]; // +1 skips Direction.CENTER
    }

    /**
     * picks a new random wander target from donut-shaped rings around the map.
     * This differs for aggressive vs. exploratory splashers -<br>
     * - aggressive splashers select from a ring closer to the center
     * - exploratory splashers select from a ring closer to the edge
     */
    private static MapLocation pickRandomWanderTarget(RobotController rc) {

        final int halfMapWidth = rc.getMapWidth() / 2;
        final int halfMapHeight = rc.getMapHeight() / 2;

        Random rng = new Random();
        float targetSelectRNG = rng.nextFloat();

        // gives a slight chance for some aggressive robots to act exploratorily
        // and vice versa (might help in endgame or smth)
        boolean aggressiveTarget = targetSelectRNG < (isAggressive? 0.75 : 0.25);

        float xrand = 2*rng.nextFloat() - 1.0f; // -1 to 1
        float yrand = 2*rng.nextFloat() - 1.0f; // -1 to 1
        if (aggressiveTarget) { // pick random tile within middle half of board
            return new MapLocation(
                    (int) (halfMapWidth + (xrand * halfMapWidth / 2)),
                    (int) (halfMapHeight + (yrand * halfMapHeight / 2))
            );
        } else {
            // not aggressive (exploratory) - prioritize edges
            // im too lazy to figure out a clever func to picking a random
            // square around the edges, so we just repick *once* if the first
            // try is within the middle half of both mapWidth and mapHeight
            if (xrand > -0.5 && xrand < 0.5 && yrand > -0.5 && yrand < 0.5) {
                // reroll
                xrand = 2*rng.nextFloat() - 1.0f;
                yrand = 2*rng.nextFloat() - 1.0f;
            }

            return new MapLocation(
                    (int) (halfMapWidth + (xrand * halfMapWidth)),
                    (int) (halfMapHeight + (yrand * halfMapHeight))
            );
        }
    }

    /**
     * Evaluates how "good" attacking 3 units away (max range) in the specified direction is.
     *<br><br>
     * This evaluation is calculated as follows:<br>
     * If the splasher is AGGRESSIVE: 2*numEnemyReplacable + numEmpty - 3*numNonPaintable<br>
     * If the splasher is EXPLORATORY: numEnemyReplacable + 2*numEmpty - 3*numNonPaintable<br>
     *<br>
     * definitions:<br>
     * numEnemyReplacable: number of enemy-colored tiles within the range that
     * the splasher can actually overwrite (3x3 centered on the attack center (<= sqrt2))<br>
     * numEmpty: total number of unpainted, PAINTABLE squares within the attack range (<= sqrt4)
     * numNonPaintable: total number of walls/towers/ruins within attack range (useless to attack)
     */
    private static int evaluateAttackInDirection(RobotController rc, MapInfo[] surroundings, Direction dir) throws GameActionException {

        MapLocation attackCenter = getCenterOfAttackInDirection(rc, dir);

        int idxOfAttackCenter = 40 + (rc.getLocation().x - attackCenter.x) + 9 * (rc.getLocation().y - attackCenter.y);

        // [jan 8, 2025]: with the v1.3.0 splasher range nerf, all possible squares we can attack
        // are GUARANTEED to be within sense-range

        int numEnemyReplaceable = 0;
        int numEmpty = 0;
        int numNonPaintable = 0; // amt of things like walls / ruins / towers that we dont care abt
        for (int offset : SPLASHER_OVERWRITEABLE_IDXS) {
            switch (Util.getType(rc, surroundings[idxOfAttackCenter + offset])) {
                case TileType.ENEMY_COLOR: numEnemyReplaceable++;
                case TileType.EMPTY: numEmpty++;
                case TileType.RUIN, TileType.WALL, TileType.ALLY_TOWER, TileType.ENEMY_TOWER: numNonPaintable++;
            }
        }
        for (int offset : SPLASHER_PAINTABLE_IDXS) {
            switch (Util.getType(rc, surroundings[idxOfAttackCenter + offset])) {
                case TileType.EMPTY: numEmpty++;
                case TileType.RUIN, TileType.WALL, TileType.ALLY_TOWER, TileType.ENEMY_TOWER: numNonPaintable++;
            }
        }

        return isAggressive?
                2*numEnemyReplaceable + numEmpty - 3*numNonPaintable :
                numEnemyReplaceable + 2*numEmpty - 3*numNonPaintable;
    }

    /**
     * Returns a MapLocation obj representing the center of an attack in the direction of `dir`
     * from our current location. As of v1.3.0, these are the specifications:<br>
     *
     * If `dir` is a cardinal dir (W/N/E/S), then its 2 tiles in that dir<br>
     * if `dir` is a diagonal dir (NW/NE/SE/SW), then its 1 move (1 horiz, 1 vert) in that dir<br>
     * If `dir` is `null` then just returns rc.getLocation() (obviously)<br>
     * This ensures the attack is always within the splasher attack range (got nerfed to sqrt4 in v1.3.0 sadge)
     */
    private static MapLocation getCenterOfAttackInDirection(RobotController rc, Direction dir) {
        return switch (dir) {
            case NORTHEAST, NORTHWEST, SOUTHEAST, SOUTHWEST ->
                // go 1x1 in diag direction
                    rc.getLocation().add(dir);
            case WEST, NORTH, EAST, SOUTH ->
                // go 2 tiles in specified dir
                    rc.getLocation().add(dir).add(dir);
            default -> // for center only (dir == null)
                // center is just at rc.getLocation()
                    rc.getLocation();

        };
    }

    /**
     * Sets new retreatTower if we find one.
     * Also withdraws paint if we are `retreating` and the tower has paint.
     * <br>
     * If the tower has no paint and is not a paint tower,
     * adds these coords to a blacklist, then starts wandering again
     */
    private static void scanForRetreatTower(RobotController rc) {
        for (RobotInfo ri : rc.senseNearbyRobots()) {
            if (ri.getType().isTowerType() && ri.getTeam().equals(rc.getTeam())) {

                if (retreating && blacklistedRetreatTowers.contains(ri.getLocation()))
                    continue;

                // set first spotted eligible tower as retreat
                retreatTower = ri.getLocation();
                return;
            }
        }
    }

    private static void refillPaintIfRetreating(RobotController rc) throws GameActionException {

        if (!retreating) return;

        if (rc.canSenseRobotAtLocation(retreatTower)) {
            RobotInfo ri = rc.senseRobotAtLocation(retreatTower);
            int maxPaintNeeded = rc.getType().paintCapacity - rc.getPaint();
            int paintToTake = Math.min(ri.getPaintAmount(), maxPaintNeeded);

            // idk if checking this is necessary, but just in case yknow
            if (rc.canTransferPaint(retreatTower, -paintToTake)) {
                rc.transferPaint(retreatTower, -paintToTake);
            }

            if (rc.getPaint() >= RETREAT_PAINT_THRESHOLD * rc.getType().paintCapacity) {
                // we're good to go
                retreating = false;
            } else {
                // still need more paint. if curr tower is a paint tower, stay and wait.
                // if not paint tower, we have problems...
                if (ri.getType().paintPerTurn == 0) {
                    blacklistedRetreatTowers.add(retreatTower);
                    retreatTower = null;

                    // TODO = here, maybe make it so that the settingWanderTarget func
                    // instead goes for the LEAST-EVALUATED attack since it hopefully leads back
                    // to allied territory where we can get more paint...
                }
            }
        }
    }
}
