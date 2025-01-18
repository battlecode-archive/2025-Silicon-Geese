package gen_15_broken;

import battlecode.common.*;

import java.util.Random;

public class Splasher {

    public static final Random rng = new Random();

    public static final int MAX_HEALTH = 150;
    public static final float LOW_HEALTH_RETREAT_THRESHOLD = 0.3f;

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

    /** threshold below which the splasher wont attack anything (even if it can), and instead wanders */
    public static final int ATTACK_EVAL_THRESHOLD = 8;

    public static final int MIN_PAINT_TO_ATTACK = 60;

    /** how close we need to be (tiles^2) from our wanderTarget/duty target location
     * to change off of it/set a new goal */
    public static final int DIST_TO_TARGET_TO_CHANGE_OFF = 2;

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

    /** Stores locations of the towers that have already received the message we currently have */
    public static FastSet towersContacted = new FastSet();

    public static boolean retreating = false; // = true means we dont care about wanderTarget or Dir, we prioritize going back to retreatTower
    public static MapLocation wanderTarget;
    public static Direction wanderDirection; // has priority over ^^^

    /**
     * call on spawn
     */
    public static void initSplasher(RobotController rc) {
        if (rc.getRoundNum() < 20){
            isAggressive = true;
        } else {
            isAggressive = rng.nextFloat() < AGGRESSIVE_CHANCE; // set life goal randomly on birth
        }
    }

    public static void runSplasher(RobotController rc) throws GameActionException {

        Surroundings.updateCachedSurroundings(rc);
        Comms.checkMessagesAndUpdateBestOne(rc);

        retreating = RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/2, true);
        retreating |= (rc.getHealth() <= MAX_HEALTH * LOW_HEALTH_RETREAT_THRESHOLD);

        // TAKING SNAPSHOTS (preparing messages)
        // taking snapshots of the farthest depths of enemy territory we have explored.
        // if we are not retreating/still pushing forward/exploring, dont take snapshots YET (we will eventually),
        // no point doing it every round, thats just a waste of bytecode.
        // also, if we took a snapshot very recently, theres not rlly much point.
        // also if the new snapshot is rlly bad (bad .getEvalForSelf()), then dont even save it
        if (retreating) {
            // if in here:
            boolean gotBetterSnapshot = Comms.updateFrontierSnapshotIfBetter(rc, RobotPlayer.nearbyRefillTower);
            if (gotBetterSnapshot) {
                System.out.println("SPLASHER @ " + rc.getLocation() + " took snapshot: " + Comms.currentStoredSnapshot);
                towersContacted.clear();
            }
        }

        handleSendingMessages(rc);

        if (retreating) {
            wanderDirection = null;
            rc.setIndicatorString(getIndicatorString(rc));
            return;
        }

        RobotPlayer.scanRefillTower(rc);

        // ATTACKING
        int[] attackResult = handleAttacking(rc);
        int maxEval = attackResult[0];
        Direction maxEvalDir = attackResult[1] == -1? null : Direction.DIRECTION_ORDER[attackResult[1]];

        // MOVING N STUFF
        updateWanderTarget(rc, maxEvalDir, maxEval >= ATTACK_EVAL_THRESHOLD);

        /*
        if (wanderTarget == null) {
            System.out.println("DSFJKKASDFDSLAKFHDASFLKJHLAKDFLKFDASFLKDASHFDSAJFHLASDKJHFLASDKJFHLAKSJDHFLKASDJHFLASKDJHFLAKSDJFHALSKDJFHLASKDJFHASLDKJFHLSKDJHFLKAJDSFHLASKDJHFLKDASJFHLAKSJDHFLKASDJFHALSKDJHFLDSFKJH");
        }
         */

        moveIfPossible(rc);
        rc.setIndicatorString(getIndicatorString(rc));
    }

    private static void handleSendingMessages(RobotController rc) throws GameActionException {
        // sending message to towers if any are in reach
        if (Comms.currentStoredSnapshot != null
                && Comms.currentStoredSnapshot.isUnexpired(rc.getRoundNum())) {

            if (Comms.currentSnapshotEval >= Comms.GOOD_MESSAGE_EVAL_THRESHOLD) {
                Comms.currentStoredSnapshot.updateAge(rc.getRoundNum());

                // System.out.println("GOOD MSG!");

                for (RobotInfo ri : rc.senseNearbyRobots(-1, rc.getTeam())) {

                    // only attempt send if 1. is legal, 2. twr hasnt already heard us, 3. msg is actually good
                    if (rc.canSendMessage(ri.getLocation()) && !towersContacted.containsLocation(ri.getLocation())) {
                        rc.sendMessage(ri.getLocation(), Comms.currentStoredSnapshot.rawContent);
                        towersContacted.addLocation(ri.getLocation());
                    }
                }
            } else {
                System.out.println("refusing to send bad snapshot: " + Comms.currentStoredSnapshot + "(Eval " + Comms.currentSnapshotEval + " < 25)");
            }
        }
    }

    /** return value in the form <code>[maxEval (might be bad), Enum index of Direction (if maxEval>threshold)]</code> */
    private static int[] handleAttacking(RobotController rc) throws GameActionException {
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

        if (rc.isActionReady() && rc.getPaint() > MIN_PAINT_TO_ATTACK) {
            if (maxEval >= ATTACK_EVAL_THRESHOLD) {
                // attack in direction of max eval
                MapLocation attackCenter = getCenterOfAttackInDirection(rc, maxEvalDir);

                if (rc.canAttack(attackCenter)) {
                    rc.attack(attackCenter);

                    boolean isGoodSRPCenter = true;

                    // sense if placing srp here would be good
                    // if we see a single enemy tile, BAD!!!
                    for (MapInfo mi : Surroundings.rawSensedSurroundings) {
                        if (mi.getPaint().isEnemy()) {
                            isGoodSRPCenter = false;
                            break;
                        }
                        if (mi.hasRuin()) {
                            isGoodSRPCenter = false;
                            break;
                        }
                    }

                    if (isGoodSRPCenter) {
                        rc.mark(attackCenter, false);
                    }
                }
            }
        }

        // return max eval & best dir if there are any (needs to be used by updateWander)
        return new int[] {maxEval, maxEvalDir == null? -1 : maxEvalDir.getDirectionOrderNum()};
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
    private static void updateWanderTarget(RobotController rc, Direction maxEvalDir, boolean shouldSetNewWander) throws GameActionException {
        // If no current wander target:
        // Set new target in the direction of the HIGHEST-EVALUATED non-centered-on-self attack region (since this likely corresponds with a direction that most matches what this splasher’s life goal is).
        // Then, move toward wander target
        // if best dir wasnt center and its not garbage
        if (shouldSetNewWander && maxEvalDir != Direction.CENTER) {
            wanderDirection = maxEvalDir;
            // found good stuff. attack
        } else {
            wanderDirection = null;

            // if we have a duty (received msg that we are responding to, go!!!)
            if (Comms.currentDuty != null) {
                wanderTarget = Comms.currentDuty.getTargetLocation();
                System.out.println("[updateWanderTarget]: bad atk, but we have active duty!! responding to " + Comms.currentDuty);
            } else if (wanderTarget == null) {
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


        // check if its possible to reach it
        if (wanderTarget != null && rc.canSenseLocation(wanderTarget)){
            if (!rc.senseMapInfo(wanderTarget).isPassable()){
                pickRandomWanderTarget(rc);
            }
        }

        Direction mainDirection = wanderDirection != null? wanderDirection : rc.getLocation().directionTo(wanderTarget);

        // chance to go in diff direction (UNLESS RETREATING - BEELINE IF THIS IS THE CASE)
        Direction newDirection = randomizeMovement(mainDirection);
        // System.out.println("DAMPENED: supposed/actual: " + mainDirection + " / " + newDirection);
        // rc.setIndicatorString("d/t/rt/M->N/twr: " + wanderDirection + "/" + wanderTarget + "/" + retreating + "/" + mainDirection + "->" + newDirection + "/");

        MapLocation target = rc.getLocation().add(newDirection);

        if (wanderDirection == null){
            if (!Navigation.bugNavBalls(rc, wanderTarget)){
                rc.setIndicatorString("CAN T MOVE");
                wanderTarget = pickRandomWanderTarget(rc);
            }
            else if (rc.getLocation().distanceSquaredTo(wanderTarget)<2){
                wanderTarget = pickRandomWanderTarget(rc);
            }
        } else {
            if (!Navigation.bugNavBalls(rc, target)){
                rc.setIndicatorString("CAN T MOVE");
                pickRandomWanderTarget(rc);
            }
        }

        if (rc.getLocation().distanceSquaredTo(wanderTarget) < DIST_TO_TARGET_TO_CHANGE_OFF) {
            System.out.println("reached target(s): " + wanderTarget + " | duty: " + Comms.currentDuty + "... picking new wanderTarget & abandoning duty");
            Comms.abandonCurrentDuty();
            wanderTarget = pickRandomWanderTarget(rc);
            System.out.println("NEW WANDER TARGET CUZ REACHED!!! >>> " + wanderTarget);
        }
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
    private static MapLocation pickRandomWanderTarget(RobotController rc) throws GameActionException {
        if (Comms.currentDuty != null) {
            // System.out.println("[pickRandomWanderTarget] -> responding to duty: " + Comms.currentDuty + " instead of generating new random loc");
            return Comms.currentDuty.getTargetLocation();
        }

        return Navigation.returnGaussianWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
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
            MapInfo mi = Surroundings.cachedSurroundings[idxOfAttackCenter + offset];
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
            MapInfo mi = Surroundings.cachedSurroundings[idxOfAttackCenter + offset];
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
        return 2 * numEnemyReplaceable - numNonPaintable;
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

    private static String getIndicatorString(RobotController rc) {
        return "d/t/rt/dty/twr: " + wanderDirection + "/" + wanderTarget + "/" + retreating + "/" + (Comms.currentDuty == null? "[x]" : Comms.currentDuty.getTargetLocation()) + "/" + (RobotPlayer.nearbyRefillTower == null? "[x]" : RobotPlayer.nearbyRefillTower.getLocation());
    }
}
