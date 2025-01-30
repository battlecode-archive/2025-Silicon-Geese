package gen_o2c;

import battlecode.common.*;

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

    public static final int[] ALL_SPLASHER_ATTACKABLE_IDXS = {
            -36,
            -28, -27, -26,
            -20, -19, -18, -17, -16,
            -12, -11, -10,  -9,  -8,  -7,  -6,
            -4,  -3,  -2,  -1,   0,   1,   2,   3,   4,
            6,   7,   8,   9,  10,  11,  12,
            16,  17,  18,  19,  20,
            26,  27,  28,
            36,
    };

    /**
     * An array of 13 child arrays, one for each attack possibility of splashers.
     * Each child array has exactly 3 grandchild arrays: <br>
     * Each grandchild array has this structure:<br>
     * - First ele: always a 1-element array containing the index of the attack center in cachedSurroundings<br>
     * - Second ele: indices within the cached tileTypes array (length 41 - a star-shaped region containing all possible
     * surrounding tiles that the splasher can touch with some attack), where the splasher can OVERWRITE ENEMY PAINT.
     * should have len 9.
     * - Third ele: same as above but only for the squares the splasher CANNOT overwrite enemy paint on (should have len 4
     */
    public static final int[][][] SPLASHER_ATTACK_INFORMATION = {
            {{-18}, {1, 2, 3, 5, 6, 7, 11, 12, 13}, {0, 4, 8, 20}},

            {{-10}, {4, 5, 6, 10, 11, 12, 18, 19, 20}, {1,  9, 13, 27}},
            {{ -9}, {5, 6, 7, 11, 12, 13, 19, 20, 21}, {2, 10, 14, 28}},
            {{ -8}, {6, 7, 8, 12, 13, 14, 20, 21, 22}, {3, 11, 15, 29}},

            {{-2}, { 9, 10, 11, 17, 18, 19, 25, 26, 27}, {4, 16, 20, 32}},
            {{-1}, {10, 11, 12, 18, 19, 20, 26, 27, 28}, {5, 17, 21, 33}},
            {{ 0}, {11, 12, 13, 19, 20, 21, 27, 28, 29}, {6, 18, 22, 34}},
            {{ 1}, {12, 13, 14, 20, 21, 22, 28, 29, 30}, {7, 19, 23, 35}},
            {{ 2}, {13, 14, 15, 21, 22, 23, 29, 30, 31}, {8, 20, 24, 36}},

            {{ 8}, {18, 19, 20, 26, 27, 28, 32, 33, 34}, {11, 25, 29, 37}},
            {{ 9}, {19, 20, 21, 27, 28, 29, 33, 34, 35}, {12, 26, 30, 38}},
            {{10}, {20, 21, 22, 28, 29, 30, 34, 35, 36}, {13, 27, 31, 39}},

            {{18}, {27, 28, 29, 33, 34, 35, 37, 38, 39}, {20, 32, 36, 40}},
    };
    public static final Direction[] SPLASHER_ATTACK_CENTER_DIRECTIONS = {
            Direction.NORTH,
            Direction.NORTHWEST, Direction.NORTH, Direction.NORTHEAST,
            Direction.WEST, Direction.WEST, Direction.CENTER, Direction.EAST, Direction.EAST,
            Direction.SOUTHWEST, Direction.SOUTH, Direction.SOUTHEAST,
            Direction.SOUTH,
    };

    // vv TUNABLE PARAMETERS ///////////////////////////////////////

    /** chance on spawn to be aggressive */
    public static final float AGGRESSIVE_CHANCE = 0.5f;

    /** threshold below which the splasher wont attack anything (even if it can), and instead wanders */
    public static final int BASE_ATTACK_EVAL_THRESHOLD = 12;

    public static final int INTERESTING_DIRECTION_THRESHOLD = 8;

    /** Bonus eval added to attack eval if the attack center is a ruin */
    public static final int SPLASHING_ON_RUINS_BONUS = 12;

    public static final int MIN_PAINT_TO_ATTACK = 70;

    /** how close we need to be (tiles^2) from our wanderTarget/duty target location
     * to change off of it/set a new goal */
    public static final int DIST_TO_TARGET_TO_CHANGE_OFF = 4;

    /**
     * prefix-sum thresholds for randomly altering the direction of movement.
     * Select a random float from 0.0->1.0, then find the idx of first ele of
     * this array that is greater than it. to obtain the direction id offset,
     * take `firstGreaterIdx - 4`.
     * Order:
     * [-4, -3, -2, -1, 0, +1, +2, +3]
     */
    public static final float[] RANDOM_MOVEMENT_PREFIXSUMS = {
            0.005f, 0.015f, 0.025f, 0.035f, 0.97f, 0.98f, 0.99f, 1.0f
    };

    // ^^ TUNABLE PARAMETERS ///////////////////////////////////////

    /** `True`: aggressive splasher. `False`: exploratory splasher. */
    public static boolean isAggressive = true;

    public static MapLocation targetRuin = null;

    // slightly variable attack eval threshold that changes based on situation
    public static int currAttackEvalThreshold = BASE_ATTACK_EVAL_THRESHOLD;

    /** Stores locations of the towers that have receieved our curr frontier msg */
    public static FastSet towersContactedAboutFrontier = new FastSet();

    /* stores locs of towers that have been gossiped to */
    public static FastSet towersContactedAboutPaintTowers = new FastSet();

    public static boolean retreating = false; // = true means we dont care about wanderTarget or Dir, we prioritize going back to retreatTower

    public static MapLocation wanderTarget;
    public static WanderConfidence wanderTargetConfidence;

    public static Direction wanderDirection;
    public static WanderConfidence wanderDirectionConfidence;

    public static int numGoodAttackZones = 0;

    /** If we see a fk ton of paint just dont even bother wandering.s
     * Instead, look for ally tiles to stand on while we troll the opponent */
    public static boolean shouldBeWanderingAtAll;

    // TODO - implement the memorized trajectory thing!!!!!!!
    public static FastList trajectoryToPaintTower;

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
        Comms.checkMessagesAndUpdateMemory(rc);
        RobotPlayer.scanRefillTower(rc);
        Surroundings.updateCachedNearbyRuins(rc);

        // tune these paint values
        retreating = RobotPlayer.attemptRefill(rc, 80, 160, true);
        Surroundings.updateCachedSurroundings(rc);

        WanderNodes.updateClosestNode(rc);

        // TAKING SNAPSHOTS (preparing messages)
        // taking snapshots of the farthest depths of enemy territory we have explored.
        // if we are not retreating/still pushing forward/exploring, dont take snapshots YET (we will eventually),
        // no point doing it every round, thats just a waste of bytecode.
        // also, if we took a snapshot very recently, theres not rlly much point.
        // also if the new snapshot is rlly bad (bad .getEvalForSelf()), then dont even save it
        if (retreating) {
            // if in here:
            boolean gotBetterSnapshot = Memory.updateFrontierSnapshotIfBetter(rc, Memory.nearbyRefillTowerLocation);
            if (gotBetterSnapshot) {
                // System.out.println("SPLASHER @ " + rc.getLocation() + " got better snapshot: " + Memory.currentStoredSnapshot);
                towersContactedAboutFrontier.clear();
            }
        }

        handleSendingMessages(rc);

        if (retreating) {
            rc.setIndicatorString(getIndicatorString(1, rc));
            return;
        }


        if (targetRuin == null && rc.getRoundNum() < Global.roundsForInitialSplashingRuins) {
            // finding the first ruin that hasnt already been splashed
            for (int i = Surroundings.cachedNearbyRuins.length; --i >= 0;) {
                if (!Util.isRuinClaimed(rc, Surroundings.cachedNearbyRuins[i])) {
                    targetRuin = Surroundings.cachedNearbyRuins[i];
                    break;
                }
            }
        }

        // ATTACKING
        // attackResult is [
        //      maxEval,
        //      index in SPLASHER_ATTACK_CENTER_DIRECTIONS of attack-center that produced that eval
        // ];

        int[] attackResult = handleAttacking(rc);
        int maxEval = attackResult[0];
        Direction maxEvalDir = SPLASHER_ATTACK_CENTER_DIRECTIONS[attackResult[1]];

        // if close enough to targetRuin, remove
        // "close enough": within attacking distance
        // make sure this is after attacking, so we get a chance to attack the ruin if its good.
        if (targetRuin != null) {
            wanderTarget = null;
            wanderTargetConfidence = WanderConfidence.NULL;
            Memory.locationsReachedSinceLastTargetChange.clear();
            if (rc.getLocation().distanceSquaredTo(targetRuin) <= 4) {
                targetRuin = null;
            }
        }
        else if (rc.getRoundNum() < Global.roundsForInitialSplashingRuins){
            wanderTarget = Global.mapCenter;
            wanderTargetConfidence = WanderConfidence.RANDOMLY_GENERATED;
            Memory.locationsReachedSinceLastTargetChange.clear();
        }

        // MOVING N STUFF
        updateMovementGoals(rc, maxEvalDir, maxEval >= currAttackEvalThreshold - 3);
//        rc.setIndicatorString("duty " + Memory.currentDuty.getTargetLocation());

        moveIfPossible(rc);

        rc.setIndicatorString(getIndicatorString(2, rc));
    }

    private static void handleSendingMessages(RobotController rc) throws GameActionException {
        // sending message to towers if any are in reach
        if (Memory.currentStoredSnapshot != null
                && Memory.currentStoredSnapshot.isUnexpired(rc.getRoundNum())) {

            if (Memory.currentSnapshotEval >= FrontierSnapshot.GOOD_MESSAGE_EVAL_THRESHOLD) {

                Memory.currentStoredSnapshot.updateAge(rc.getRoundNum());
                for (RobotInfo ri : rc.senseNearbyRobots(-1, rc.getTeam())) {

                    // only attempt send if 1. is legal, 2. twr hasnt already heard us, 3. msg is actually good
                    if (rc.canSendMessage(ri.getLocation())) {

                        // send frontier msg. prioritize this
                        if (!towersContactedAboutFrontier.containsLocation(ri.getLocation())) {
                            rc.sendMessage(ri.getLocation(), Memory.currentStoredSnapshot.rawContent);
                            towersContactedAboutFrontier.addLocation(ri.getLocation());
                        }

                        // gossip abt paint towres last. kinda unimporatnt,
                        // cuz other splashers can do it too and the info barely ever changes.
                        if (!towersContactedAboutPaintTowers.containsLocation(ri.getLocation())) {
                            Comms.suggestPaintTowerLocToTower(rc, ri.getLocation());
                            towersContactedAboutPaintTowers.addLocation(ri.getLocation());
                        }
                    }
                }
            } else {
                System.out.println("refusing to send bad snapshot: " + Memory.currentStoredSnapshot + "(Eval " + Memory.currentSnapshotEval + " < 25)");
            }
        }
    }

    private static int[] handleAttacking(RobotController rc) throws GameActionException {
        // preprocess ALL squares reachable by our attacks
        numGoodAttackZones = 0;
        TileType[] tileTypes = new TileType[41];
        for (int i = ALL_SPLASHER_ATTACKABLE_IDXS.length; --i >= 0;) {
            tileTypes[i] = Util.getTileType(rc, Surroundings.cachedSurroundings[40 + ALL_SPLASHER_ATTACKABLE_IDXS[i]]);
        }

        // evaluate attack options
        updateAttackEvalThreshold(rc);
        int maxEvalIdx = 0;
        int maxEval = Integer.MIN_VALUE;
        for (int i = SPLASHER_ATTACK_INFORMATION.length; --i >= 0;) {
            int newEval = evaluateAttack(rc, i, tileTypes);
            if (newEval > maxEval) {
                maxEval = newEval;
                maxEvalIdx = i;

                if (newEval >= currAttackEvalThreshold) {
                    numGoodAttackZones++;
                }
            }
        }

        if (rc.isActionReady() && rc.getPaint() > MIN_PAINT_TO_ATTACK) {
            if (maxEval >= currAttackEvalThreshold) {
                // attack in direction of max eval
                MapLocation attackCenter = getCenterOfAttackAtIndex(rc, SPLASHER_ATTACK_INFORMATION[maxEvalIdx][0][0]);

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
                        // HMMMM... we only need to check 5x5 tho...
                        if (mi.hasRuin()) {
                            isGoodSRPCenter = false;
                            break;
                        }
                    }

                    if (isGoodSRPCenter) {
                        if (rc.canMark(attackCenter))
                            rc.mark(attackCenter, false);
                    }
                }
            }
        }

        // return max eval & best dir if there are any (needs to be used by updateWander)
        return new int[] {maxEval, maxEvalIdx};
    }

    /**
     * Evaluates how "good" attacking at the specified location (given an index) is.
     * The index should be "normalized" for a 9x9 square centered on us, such that 0 is right under us,
     * -9 is 1 unit above, 1 is 1 unit to the right, etc.
     * <br>
     * If the attack center is not in bounds, then returns Integer.MIN_VALUE
     */
    private static int evaluateAttack(RobotController rc, int idxInAttackInfoArr, TileType[] cachedSurroundingTypes) throws GameActionException {
        int idxOfAttackCenterInSurroundingsArr = 40 + SPLASHER_ATTACK_INFORMATION[idxInAttackInfoArr][0][0];

        // if cached is null, were probably on the map border
        if (Surroundings.cachedSurroundings[idxOfAttackCenterInSurroundingsArr] == null) {
            return Integer.MIN_VALUE;
        }

        // if (rc.getRoundNum() == 1500) {
        //     System.out.println("EVALING @ " + rc.getLocation() + " dir = " + dir + ", ATKCENTER IS " + idxOfAttackCenter);
        // }

        // [jan 8, 2025]: with the v1.3.0 splasher range nerf, all possible squares we can attack
        // are GUARANTEED to be within sense-range

        int numEnemyReplaceable = 0;
        int numEmpty = 0;
        int numAlly = 0;
        int numNonPaintableInMid = 0; // amt of things like walls / ruins / towers that we dont care abt
        int numNonPaintableOnEdge = 0;

        for (int midSquareIdx : SPLASHER_ATTACK_INFORMATION[idxInAttackInfoArr][1]) {
            TileType type = cachedSurroundingTypes[midSquareIdx];
            if (type == null) {
                numNonPaintableInMid++; // out of bounds: nonPaintable
            } else {
                switch (type) {
                    case TileType.ENEMY_COLOR:
                        numEnemyReplaceable++;
                        break;
                    case TileType.EMPTY:
                        numEmpty++;
                        break;
                    case TileType.ALLY_PRIMARY, TileType.ALLY_SECONDARY:
                        numAlly++;
                        break;
                    case TileType.RUIN, TileType.WALL, TileType.ALLY_TOWER, TileType.ENEMY_TOWER:
                        numNonPaintableInMid++;
                        break;
                    case null:
                        numNonPaintableInMid++;
                        break;
                }
            }
        }

        for (int edgeSquareIdx : SPLASHER_ATTACK_INFORMATION[idxInAttackInfoArr][2]) {
            TileType type = cachedSurroundingTypes[edgeSquareIdx];
            if (type == null) {
                numNonPaintableOnEdge++; // out of bounds: nonPaintable
            } else {
                switch (type) {
                    case TileType.EMPTY:
                        numEmpty++;
                        break;
                    case TileType.ALLY_PRIMARY, TileType.ALLY_SECONDARY:
                        numAlly++;
                        break;
                    case TileType.RUIN, TileType.WALL, TileType.ALLY_TOWER, TileType.ENEMY_TOWER, TileType.ENEMY_COLOR:
                        numNonPaintableInMid++;
                        break;
                    case null:
                        numNonPaintableOnEdge++;
                        break;
                }
            }
        }

        // if splashing on ruin, incentivize it
        // however, also increase the ally-painting debuff to prevent it
        // from repainting over ruins that other splashers have already splashed

        MapInfo atkCenterInfo = Surroundings.cachedSurroundings[idxOfAttackCenterInSurroundingsArr];
        if (atkCenterInfo.hasRuin() && !(
            rc.canSenseRobotAtLocation(atkCenterInfo.getMapLocation())
            && rc.senseRobotAtLocation(atkCenterInfo.getMapLocation()).getTeam().equals(rc.getTeam()))) {
            return /* (EVAL FOR RUIN ATTACK): */
                    + SPLASHING_ON_RUINS_BONUS
                            + 2*numEnemyReplaceable
                            + 2*numEmpty
                            - 2*numAlly
                            - numNonPaintableInMid // these should always be 0 lol
                            - numNonPaintableOnEdge; // these should always be 0 lol
        } else {
            return /* (EVAL FOR NON-RUIN ATTACK): */
                    + 3*numEnemyReplaceable
                            + numEmpty
                            - numAlly
                            - numNonPaintableInMid
                            - numNonPaintableOnEdge;
        }
    }

    /** Returns attack eval threshold based on situation */
    private static void updateAttackEvalThreshold(RobotController rc) {
        // count num of nearby empty tiles.
        if (Surroundings.cachedNearbyRuins != null && Surroundings.cachedNearbyRuins.length > 0) {
            currAttackEvalThreshold = BASE_ATTACK_EVAL_THRESHOLD - 1;
        } else {
            currAttackEvalThreshold = BASE_ATTACK_EVAL_THRESHOLD;
        }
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
    private static void updateMovementGoals(RobotController rc, Direction maxEvalDir, boolean shouldSetNewWander) throws GameActionException {

        // ruin. GO TO IT!!!!!!!!!!!!!!!!!!!
        if (targetRuin != null) { // hawk tuah
            wanderDirection = rc.getLocation().directionTo(targetRuin);
            wanderDirectionConfidence = WanderConfidence.DIVINE_CALLING;

        // good attack. try going in that direction. things are going well.
        } else if (shouldSetNewWander && maxEvalDir != Direction.CENTER) {
            wanderDirection = maxEvalDir;
            wanderDirectionConfidence = WanderConfidence.ATTACK_EVAL_WAS_HIGH_HERE;

        // ok we have neither of the above. try reading comms? if not, just kms
        } else {
            // clear wanderDirection if it suddenly sucks ;-;
            if (wanderDirection != null && Util.numEnemyTilesInDirection(rc, wanderDirection) < INTERESTING_DIRECTION_THRESHOLD) {
                wanderDirection = null;
                wanderDirectionConfidence = WanderConfidence.NULL;
            }

            // if we see enemy paint and its not just fake (not near edges of map,
            // then temporarily go there for a bit (if wanderDir doesnt have anything better)
            // this even overrides comms, which might be a tradeoff, but might be worth it with a bit of tuning
            // look for best (or better than curr) direction

            /* TODO: THIS IS APPARENTLY BAD FOR NOW.
            IM GONNA ATTTEMPT TO FIX TOMORROW!!!
            int highestNumEnemyTilesSpotted = Integer.MIN_VALUE;
            Direction bestSurveyedDirection = null;

            Direction currSurveyDirection = Direction.WEST;
            for (int i = 0; ++i <= 8;) { // scan all 8 directions
                int numEnemyTilesInCurrDirection = Util.numEnemyTilesInDirection(rc, currSurveyDirection);

                if (numEnemyTilesInCurrDirection > highestNumEnemyTilesSpotted) {
                    highestNumEnemyTilesSpotted = numEnemyTilesInCurrDirection;
                    bestSurveyedDirection = currSurveyDirection;
                }

                currSurveyDirection = currSurveyDirection.rotateRight();
            }

            // System.out.println("best dir: " + bestSurveyedDirection + " | num: " + highestNumEnemyTilesSpotted);
            if (highestNumEnemyTilesSpotted > INTERESTING_DIRECTION_THRESHOLD) {
                // you know what? we might be able to find something in this direction...
                wanderDirection = bestSurveyedDirection;
                wanderDirectionConfidence = WanderConfidence.SAW_WITH_MY_OWN_EYES;
                System.out.println("SPLASHER @ " + rc.getLocation() + " saw enemy tiles " + wanderDirection + " (count: " + highestNumEnemyTilesSpotted + ")");
            }
            */

            // if we have a NEW duty (received msg that we are responding to, try going
            if (Memory.currentDuty != null && !Memory.currentDuty.equals(wanderTarget)) {
                wanderTarget = Memory.currentDuty;
                wanderTargetConfidence = WanderConfidence.FROM_COMMS;
                Memory.locationsReachedSinceLastTargetChange.clear();
                // System.out.println("[updateWanderTarget]: dir is null, but we have active duty!! responding to " + Memory.currentDuty);
            }

            // pick a random wander target i guess..............
            // TO PREVENT GETTING STUCK FOREVER:
            // if we are back at the same spot for the THIRD TIME
            // while attempting to go to wanderTarget, just pick a new one...
            // this ones obviously unreachable for our depressed nav
            else if (wanderTarget == null
            || (wanderTargetConfidence.strictlyLessThan(WanderConfidence.FROM_COMMS) && Memory.locationsReachedSinceLastTargetChange.getCountOfLocation(rc.getLocation()) >= 3)
            || Memory.locationsReachedSinceLastTargetChange.getCountOfLocation(rc.getLocation()) >= 5) {

                // TODO - maybe also check if we didnt do anything productive, such as attacking,
                // during the time we've been "stuck"? cuz if we found some good attacks
                // then thats probably good
                if (wanderTarget != null) {
                    if (wanderTargetConfidence.strictlyLessThan(WanderConfidence.FROM_COMMS))
                        System.out.println("Splasher got stuck!! Target was " + wanderTarget);
                    else
                        System.out.println("Splasher got REALLY stuck + conf was high :(!! Target was " + wanderTarget);
                }

                wanderTarget = pickRandomWanderTarget(rc);
                wanderTargetConfidence = WanderConfidence.RANDOMLY_GENERATED;
                Memory.locationsReachedSinceLastTargetChange.clear();
            }

            /* can add back later if we get freezing again
            if (wanderTarget.distanceSquaredTo(rc.getLocation()) < DIST_TO_TARGET_TO_CHANGE_OFF) {
                wanderTarget = pickRandomWanderTarget(rc);
                wanderTargetConfidence = WanderConfidence.RANDOMLY_GENERATED;
                Memory.locationsReachedSinceLastTargetChange.clear();
            }
             */
        }
    }

    /**
     * Handles the movement action of the splasher, if it can move rn
     */
    private static void moveIfPossible(RobotController rc) throws GameActionException {

        if (!rc.isMovementReady()) {
            return;
        }

        // theres good attacks nearby, dont even move
        if (numGoodAttackZones > 3) {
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
        MapLocation target = rc.getLocation().add(newDirection);

        // System.out.println("DAMPENED: supposed/actual: " + mainDirection + " / " + newDirection);

        if (wanderDirection == null){
            boolean bugNavResult = Navigation.weightedBugNav_wrapper(
                    rc, wanderTarget, Global.splasherPathfindParams, true, "wanderDir=null, tg = " + wanderTarget
            );

            if (!bugNavResult) {
                wanderTarget = pickRandomWanderTarget(rc);
                wanderTargetConfidence = WanderConfidence.RANDOMLY_GENERATED;
                Memory.abandonCurrentDuty();
                Memory.locationsReachedSinceLastTargetChange.clear();
            }
            else if (rc.getLocation().distanceSquaredTo(wanderTarget)<2){
                wanderTarget = pickRandomWanderTarget(rc);
                Memory.abandonCurrentDuty();
                wanderTargetConfidence = WanderConfidence.RANDOMLY_GENERATED;
                Memory.locationsReachedSinceLastTargetChange.clear();
            }

        } else {
            boolean bugNavResult = Navigation.weightedBugNav_wrapper(
                    rc, target, Global.splasherPathfindParams, true, "wanderDir NOT null"
            );

            if (!bugNavResult){
                pickRandomWanderTarget(rc);
            }
        }

        if (wanderTarget != null && rc.getLocation().distanceSquaredTo(wanderTarget) < DIST_TO_TARGET_TO_CHANGE_OFF) {
            // System.out.println("reached target(s): " + wanderTarget + " | duty: " + Memory.currentDuty + "... picking new wanderTarget & abandoning duty");
            Memory.abandonCurrentDuty();
            wanderTarget = pickRandomWanderTarget(rc);
            wanderTargetConfidence = WanderConfidence.RANDOMLY_GENERATED;
            Memory.locationsReachedSinceLastTargetChange.clear();
            // System.out.println("NEW WANDER TARGET CUZ REACHED!!! >>> " + wanderTarget);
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
        return Navigation.returnHusseinWander(rc, Global.mapCenter, rc.getMapWidth()/6, rc.getMapHeight()/6, false);
        // return Navigation.informedGaussianWander(rc);
        /*
        return isAggressive?
                Navigation.informedMirrorBiasedWander(rc)
                : Navigation.informedGaussianWander(rc);

         */
    }

    /**
     * Returns a MapLocation obj representing the center of an attack given the "9x9 normalized index".
     *<br>
     * e.g.:
     * <br>
     * If offsetIndex is -9 (1 unit up/north), then returns a MapLocation corresponding to that.
     * <br>
     * offsetIndex == 2: returns a MapLocation 2 units to the right (east)
     * <br>
     * offsetIndex == 10: thats 1 unit right and 1 unit down.
     */
    private static MapLocation getCenterOfAttackAtIndex(RobotController rc, int offsetIndex) {
        return switch (offsetIndex) {
            case -18 -> rc.getLocation().add(Direction.NORTH).add(Direction.NORTH);

            case -10 -> rc.getLocation().add(Direction.NORTHWEST);
            case  -9 -> rc.getLocation().add(Direction.NORTH);
            case  -8 -> rc.getLocation().add(Direction.NORTHEAST);

            case  -2 -> rc.getLocation().add(Direction.WEST).add(Direction.WEST);
            case  -1 -> rc.getLocation().add(Direction.WEST);
            case   0 -> rc.getLocation();
            case   1 -> rc.getLocation().add(Direction.EAST);
            case   2 -> rc.getLocation().add(Direction.EAST).add(Direction.EAST);

            case   8 -> rc.getLocation().add(Direction.SOUTHWEST);
            case   9 -> rc.getLocation().add(Direction.SOUTH);
            case  10 -> rc.getLocation().add(Direction.SOUTHEAST);

            case  18 -> rc.getLocation().add(Direction.SOUTH).add(Direction.SOUTH);

            default -> throw new IllegalStateException("wtf are u doing (splasher attack idx invalid: " + offsetIndex + ")");
        };
    }

    private static String getIndicatorString(int header, RobotController rc) {
        return "[" + header + "] bugnavved to " + Debug.targetPassedIntoBugnav + " why: \"" + Debug.bugnavReason + "\" (upd " + Debug.lastUpdated + ") / Dir:" + wanderDirection + " (conf:" + ((wanderDirectionConfidence == null)? "</>": wanderDirectionConfidence.shortName) + ") / Tg:" + wanderTarget + " (conf:" + ((wanderTargetConfidence == null)? "</>" : wanderTargetConfidence.shortName) + ") / Rt:" + retreating + " / Dty:" + (Memory.currentDuty == null? "</>" : Memory.currentDuty) + " / Rfl:" + (Memory.nearbyRefillTower == null? "</>" : Memory.nearbyRefillTower.getLocation()) + "(loc:" + Memory.nearbyRefillTowerLocation + ") / fb:" + (Memory.fallbackPaintRefillTower == null? "</>" : Memory.fallbackPaintRefillTower.getLocation()) + "(loc:" + Memory.fallbackPaintRefillTowerLocation + ") / Ruin:" + targetRuin;
    }
}