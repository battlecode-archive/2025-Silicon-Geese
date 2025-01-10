package gen7_1_splash1_1;

import battlecode.common.*;

import java.util.HashSet;
import java.util.Random;

public class Splasher {

    public static final Random rng = new Random();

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
            Direction.CENTER
    };

    // vv TUNABLE PARAMETERS ///////////////////////////////////////

    /** chance on spawn to be aggressive */
    public static final float AGGRESSIVE_CHANCE = 0.5f;

    /** start retreating if paint gets below this percentage of max paint */
    public static final float RETREAT_PAINT_THRESHOLD = 0.3f;

    /** threshold below which the splasher wont attack anything (even if it can), and instead wanders */
    public static final int ATTACK_EVAL_THRESHOLD = 8;

    /**
     * prefix-sum thresholds for randomly altering the direction of movement.
     * Select a random float from 0.0->1.0, then find the idx of first ele of
     * this array that is greater than it. to obtain the direction id offset,
     * take `firstGreaterIdx - 4`.
     * Order:
     * [-4, -3, -2, -1, 0, +1, +2, +3]
     */
    public static final float[] RANDOM_MOVEMENT_PREFIXSUMS = {
            0.005f, 0.015f, 0.045f, 0.095f, 0.91f, 0.96f, 0.99f, 1.0f
    };

    // ^^ TUNABLE PARAMETERS ///////////////////////////////////////

    /** `True`: aggressive splasher. `False`: exploratory splasher. See google doc section "Splasher Strat #2" */
    public static boolean isAggressive = true;

    public static MapLocation retreatTower;
    public static HashSet<MapLocation> blacklistedRetreatTowers = new HashSet<>(); // NON-PAINT TOWERS ONLY. use only when we are retreating
    public static boolean retreating = false; // = true means we dont care about wanderTarget or Dir, we prioritize going back to retreatTower

    public static MapLocation wanderTarget;
    public static Direction wanderDirection; // has priority over ^^^

    // only used to save some time when evaling attacks - cuz senseNearbyMapInfos can
    // return a variable-length array when ur on the edge of the map and it sucks...
    public static MapInfo[] cachedSurroundings = new MapInfo[81];

    /**
     * call on spawn
     */
    public static void initSplasher(RobotController rc) {

        // set first spotted tower as "home tower" (initial retreat)
        for (RobotInfo ri : rc.senseNearbyRobots()) {
            if (ri.getType().isTowerType() && ri.getTeam().equals(rc.getTeam())) {
                retreatTower = ri.getLocation();
                break;
            }
        }

        isAggressive = rng.nextFloat() < AGGRESSIVE_CHANCE; // set life goal randomly on birth
    }

    public static void runSplasher(RobotController rc) throws GameActionException {
        scanForRetreatTower(rc);
        refillPaintIfRetreating(rc);

        if (retreating) {
            moveIfPossible(rc);
            return;
        }

        updateCachedSurroundings(rc);

        // evaluate attack options
        Direction maxEvalDir = null;
        int maxEval = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {

            // NOTE - this also contains sensing
            int newEval = evaluateAttackInDirection(rc, EVAL_ORDER[i]);
            if (newEval > maxEval) {
                maxEval = newEval;
                maxEvalDir = EVAL_ORDER[i];
            }
        }

        if (rc.isActionReady()) {
            if (maxEval >= ATTACK_EVAL_THRESHOLD) {
                // attack in direction of max eval
                MapLocation attackCenter = getCenterOfAttackInDirection(rc, maxEvalDir);

                if (rc.canAttack(attackCenter)) {
                    rc.attack(attackCenter, Util.shouldSplasherUseSecondaryColor(attackCenter));
                } else {
                    // System.out.println("too broke to attack sadge. RETREAT!");
                    retreating = true;
                }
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
        if (shouldSetNewWander && maxEvalDir != Direction.CENTER) {
            wanderDirection = maxEvalDir;
        } else {
            wanderDirection = null;
            if (wanderTarget == null) {
                wanderTarget = pickRandomWanderTarget(rc);
            }
        }
    }

    /**
     * Handles the movement action of the splasher, if it can move rn
     */
    private static void moveIfPossible(RobotController rc) throws GameActionException {

        if (!rc.isMovementReady()) {
            return;
        }

        Direction mainDirection = wanderDirection != null? wanderDirection : rc.getLocation().directionTo(wanderTarget);

        // chance to go in diff direction (UNLESS RETREATING - BEELINE IF THIS IS THE CASE)
        Direction newDirection = retreating? rc.getLocation().directionTo(retreatTower) : randomizeMovement(mainDirection);
        // System.out.println("DAMPENED: supposed/actual: " + mainDirection + " / " + newDirection);
        rc.setIndicatorString("d/t/rt/M->N/twr: " + wanderDirection + "/" + wanderTarget + "/" + retreating + "/" + mainDirection + "->" + newDirection + "/" + retreatTower.x + "," + retreatTower.y);

        if (rc.canMove(newDirection) && !wouldBeEnemyPaint(rc, newDirection)) {
            rc.move(newDirection);
        }
        // fallbacks
        else if (rc.canMove(newDirection.rotateRight()) && !wouldBeEnemyPaint(rc, newDirection.rotateRight())) {
            rc.move(newDirection.rotateRight());
        }
        else if (rc.canMove(newDirection.rotateLeft()) && !wouldBeEnemyPaint(rc, newDirection.rotateLeft())) {
            rc.move(newDirection.rotateLeft());
        }
        else if (rc.canMove(newDirection.rotateRight().rotateRight()) && !wouldBeEnemyPaint(rc, newDirection.rotateRight().rotateRight())) {
            rc.move(newDirection.rotateRight().rotateRight());
        }
        else if (rc.canMove(newDirection.rotateLeft().rotateLeft()) && !wouldBeEnemyPaint(rc, newDirection.rotateLeft().rotateLeft())) {
            rc.move(newDirection.rotateLeft().rotateLeft());
        }
        else if (rc.canMove(newDirection.rotateRight().rotateRight().rotateRight()) && !wouldBeEnemyPaint(rc, newDirection.rotateRight().rotateRight().rotateRight())) {
            rc.move(newDirection.rotateRight().rotateRight().rotateRight());
        }
        else if (rc.canMove(newDirection.rotateLeft().rotateLeft().rotateLeft()) && !wouldBeEnemyPaint(rc, newDirection.rotateLeft().rotateLeft().rotateLeft())) {
            rc.move(newDirection.rotateLeft().rotateLeft().rotateLeft());
        }
        // else: just give up lol. pretty sure this many is dumb tho ^^^

        if (rc.getLocation().equals(wanderTarget)) {
            // System.out.println("abt to change off this wanderTarget: " + wanderTarget);
            wanderTarget = pickRandomWanderTarget(rc);
            // System.out.println("NEW WANDER TARGET CUZ REACHED!!! >>> " + wanderTarget);
        }
    }

    /**
     * returns whether or not moving 1 unit in the direction of `dir` from rc's current location
     * would make us land on a square that has STRICTLY enemy color (empty tiles dont count)
     */
    private static boolean wouldBeEnemyPaint(RobotController rc, Direction dir) throws GameActionException {
        return !rc.senseMapInfo(rc.getLocation().add(dir)).getPaint().isAlly();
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
     * 1 "rotation" left or right: 5% each<br>
     * 2 "rotations" left or right: 3% each<br>
     * 3 "rotations" left or right: 1% each<br>
     * 4 rotations (complete opposite direction): 0.5%
     * <br>
     * If mainDirection is Direction.CENTER or null, then picks a random direction (which could still be center)
     * @param mainDirection intended direction
     * @return a new "randomized" direction to travel in.
     */
    private static Direction randomizeMovement(Direction mainDirection) {

        // center or null case - pick completely at random
        if (mainDirection == Direction.CENTER || mainDirection == null) {
            return Direction.DIRECTION_ORDER[rng.nextInt(0, Direction.DIRECTION_ORDER.length)];
        }

        // actual direction - apply the weights thing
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
        int newDirectionOrdinal = mainDirection.getDirectionOrderNum() + (firstGreaterIndex - 4) - 1;

        // this is only here cuz java % can return negative values ._.
        int remEuclid = (newDirectionOrdinal >= 0)? newDirectionOrdinal % 8 : newDirectionOrdinal % 8 + 8;

        /*
        System.out.println("dampenMovement: randF was " + randF + " resulted in firstGT: " + firstGreaterIndex + ", final: " + mainDirection + " -> " + Direction.DIRECTION_ORDER[remEuclid + 1]);
        System.out.println("^^^ new ord: " + newDirectionOrdinal + ", mod8 is " + (newDirectionOrdinal%8) + ", calced remEuclid " + remEuclid);
        */
        return Direction.DIRECTION_ORDER[remEuclid + 1]; // +1 skips Direction.CENTER
    }

    /**
     * picks a new random wander target from donut-shaped rings around the map.
     * This differs for aggressive vs. exploratory splashers -<br>
     * - aggressive splashers select from a ring closer to the center
     * - exploratory splashers select from a ring closer to the edge
     */
    private static MapLocation pickRandomWanderTarget(RobotController rc) {

        float xRand = rng.nextFloat();
        float yRand = rng.nextFloat();

        return new MapLocation(
                (int) (xRand * rc.getMapWidth()),
                (int) (yRand * rc.getMapHeight())
        );

        /* screw all this, were doing uniform distr around the entire map for all splashers
        final int halfMapWidth = rc.getMapWidth() / 2;
        final int halfMapHeight = rc.getMapHeight() / 2;

        float targetSelectRNG = rng.nextFloat();

        // gives a slight chance for some a ggressive robots to act exploratorily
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
         */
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
    private static int evaluateAttackInDirection(RobotController rc, Direction dir) throws GameActionException {

        MapLocation attackCenter = getCenterOfAttackInDirection(rc, dir);

        int idxOfAttackCenter = 40 + (attackCenter.x - rc.getLocation().x) + 9 * (rc.getLocation().y - attackCenter.y);

        // if (rc.getRoundNum() == 1500) {
        //     System.out.println("EVALING @ " + rc.getLocation() + " dir = " + dir + ", ATKCENTER IS " + idxOfAttackCenter);
        // }

        // [jan 8, 2025]: with the v1.3.0 splasher range nerf, all possible squares we can attack
        // are GUARANTEED to be within sense-range

        int numEnemyReplaceable = 0;
        int numEmpty = 0;
        int numNonPaintable = 0; // amt of things like walls / ruins / towers that we dont care abt

        for (int offset : SPLASHER_OVERWRITEABLE_IDXS) {
            MapInfo mi = cachedSurroundings[idxOfAttackCenter + offset];
            if (mi == null) {
                numNonPaintable++; // out of bounds: nonPaintable
            } else {
                switch (Util.getTileType(rc, mi)) {
                    case TileType.ENEMY_COLOR:
                        numEnemyReplaceable++;
                        break;
                    case TileType.EMPTY:
                        numEmpty++;
                        break;
                    case TileType.RUIN, TileType.WALL, TileType.ALLY_TOWER, TileType.ENEMY_TOWER:
                        numNonPaintable++;
                        break;
                }
            }
        }

        for (int offset : SPLASHER_PAINTABLE_IDXS) {
            MapInfo mi = cachedSurroundings[idxOfAttackCenter + offset];
            if (mi == null) {
                numNonPaintable++; // out of bounds: nonPaintable
            } else {
                switch (Util.getTileType(rc, mi)) {
                    case TileType.EMPTY:
                        numEmpty++;
                        break;
                    case TileType.RUIN, TileType.WALL, TileType.ALLY_TOWER, TileType.ENEMY_TOWER:
                        numNonPaintable++;
                        break;
                }
            }
        }

        /*
        if (rc.getRoundNum() == 448) {
            System.out.println("^^ EVAL @ " + rc.getLocation() + ", dir: " + dir + ", idxCenter: " + idxOfAttackCenter + ", replc/empty/nonpaint = " + numEnemyReplaceable + "/" + numEmpty + "/" + numNonPaintable);
            for (int i = 0; i < 9; i++) {
                System.out.print("[ ");
                for (int j = 0; j < 9; j++) {
                    TileType _t = Util.getTileType(rc, cachedSurroundings[9*i + j]);
                    System.out.print((_t == null? "(NULL)" : _t.name().length() > 6? _t.name().substring(0, 6) : _t.name() + " ".repeat(6 - _t.name().length())) + " ");
                }
                System.out.print("]\n");
            }
            System.out.print("---------------------------------\n");
        }
        */

        /*
        return isAggressive?
                2*numEnemyReplaceable + numEmpty - numNonPaintable :
                numEnemyReplaceable + 2*numEmpty - numNonPaintable;
        */
        return 2*numEnemyReplaceable + numEmpty - numNonPaintable;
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
            case CENTER -> // for center only (dir == null)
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
            }
            /*else {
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
            */
        }
    }

    /**
     * updates the static field `cachedSurroundings`. try to run once per round.
     * cachedSurroundings is then used for the evaluating attacks thing cuz senseNearbyMapInfos is unreliable
     */
    private static void updateCachedSurroundings(RobotController rc) throws GameActionException {
        MapLocation currLocation = rc.getLocation();
        for (int x = currLocation.x - 4; x <= currLocation.x + 4; x++) {
            for (int y = currLocation.y + 4; y >= currLocation.y - 4; y--) {
                // y is reversed (arr is 0=topleft, board is 0=bottomleft)
                if (0 <= x && x <= rc.getMapWidth() && 0 <= y && y <= rc.getMapHeight()) {
                    MapLocation locationToSense = new MapLocation(x, y);
                    if (rc.canSenseLocation(locationToSense)) {
                        cachedSurroundings[9 * (currLocation.y - y + 4) + (x - currLocation.x + 4)] = rc.senseMapInfo(locationToSense);
                    }
                }
                // else: not in map bounds, dont care (stay null loser)
            }
        }

        /*
        if (rc.getRoundNum() == 1500) {
            System.out.println("ROUND 1500: PRINTING SURROUNDINGS this round; @ " + rc.getLocation());
            for (int i = 0; i < 9; i++) {
                System.out.print("[ ");
                for (int j = 0; j < 9; j++) {
                    TileType _t = Util.getType(rc, cachedSurroundings[9*i + j]);
                    System.out.print((_t == null? "(NULL)" : _t.name()) + " ");
                }
                System.out.print("]\n");
            }
            System.out.print("^^^\n");
        }
        */
    }
}
