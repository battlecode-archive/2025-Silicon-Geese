package gen_o2c;

import battlecode.common.*;

public class Soldier {

    // important surrounding information
    static MapInfo assignedRuin;
    static MapInfo lastAssignedRuin;
    static MapInfo assignedSRPCenter;
    static MapInfo nearestSafeTile;

    static MapInfo lastTargetNonTowerTile;
    static MapInfo targetNonTowerTile;
    static MapInfo flaggedRuin;

    // temporary variables - idc if they global
    static MapInfo farthestRuinTile;
    static MapInfo tooFarRuinTile; // too far to attack
    static int countSRPReadyAroundPlayer = 0;

    static MapLocation potentialSRPCenter;
    static int potentialSRPTileCounter;

    // other goofy crap
    static boolean bullyMode = true;
    static boolean foundInitialEnemyTower;
    static int whenFlagged;


    static GenericTowerType towerTypeRn;



    /** Stores locations of the towers that have receieved our curr frontier msg */
    public static FastSet towersContactedAboutFrontier = new FastSet();

    /* stores locs of towers that have been gossiped to */
    public static FastSet towersContactedAboutPaintTowers = new FastSet();



    public static void initSoldier(RobotController rc) throws GameActionException {
        //Start going to corners to attack/check blind spots early game solders didn't check
        boolean goToCorners = rc.getRoundNum() > (Global.mapSize < 1000 ? 100 : 160);


        if (goToCorners){
            //Divide the map into 4 quadrants
            MapLocation mapLoc = rc.getLocation();
            int cartX = mapLoc.x - Global.mapCenter.x;
            int cartY = mapLoc.y - Global.mapCenter.y;

            cartX = cartX == 0 ? -1 : cartX;
            cartY = cartY == 0 ? -1 : cartY;

            //60% to go to opposite quadrant (most likely ememy towers)
            int ranInt = Global.rng.nextInt(100);
            if (ranInt < 50){
                //Negative quadrant? Go to coord 0. Positive? Go to the other side
                Navigation.wanderTarget = new MapLocation(cartX * -1 / Math.abs(cartX) == -1 ? 0 : Global.mapWidth-1, cartY * -1 / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
                //Use paint for attacking the tower
            }
            else if (ranInt < 70){
                Navigation.wanderTarget = new MapLocation(cartX / Math.abs(cartX) == -1 ? 0 : Global.mapWidth-1, cartY * -1 / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
            }
            else if (ranInt < 90){
                Navigation.wanderTarget = new MapLocation(cartX * -1 / Math.abs(cartX) == -1 ? 0 : Global.mapWidth-1, cartY / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
            }
            else {
                Navigation.wanderTarget = new MapLocation(cartX / Math.abs(cartX) == -1 ? 0 : Global.mapHeight-1, cartY / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
            }


        }
        else {
            //North, NorthEast, East...
            MapLocation[] possibleSpawnLoc = new MapLocation[]{ Global.mapCenter.translate(0, rc.getMapHeight() / 4),
                    new MapLocation(rc.getMapWidth()-1, rc.getMapHeight()-1),
                    Global.mapCenter.translate(rc.getMapWidth() / 4, 0),
                    new MapLocation(rc.getMapWidth()-1, 0),
                    Global.mapCenter.translate(0, rc.getMapHeight() / 4 * -1),
                    new MapLocation(0, 0),
                    Global.mapCenter.translate(rc.getMapHeight() / 4 * -1, 0),
                    new MapLocation(0, rc.getMapHeight()-1)
                    };
            int offset = (searchDirArray(rc.getLocation().directionTo(Global.mapCenter)) + rc.getRoundNum() -1) % 8;
            //Don't set as target if the target location is too close to our current location
            while (possibleSpawnLoc[offset % 8].isWithinDistanceSquared(rc.getLocation(), (int) Math.pow(Math.min(rc.getMapHeight() * .25, rc.getMapWidth() * .25), 2.0))) {
                offset++;
            }
            Navigation.wanderTarget = possibleSpawnLoc[offset % 8];
        }
    }

    private static int searchDirArray(Direction direction) {
        for (int i = 7; --i >= 0;){
            if (Global.directions[i].equals(direction)){
                return i;
            }
        }
        //Uh oh!
        return 0;
    }

    public static void runSoldier(RobotController rc) throws GameActionException {
        RobotPlayer.scanRefillTower(rc);
        Comms.checkMessagesAndUpdateMemory(rc);
        // advanced refill that checks if it can complete a tower before moving
        // doesn't work well if the tower type changes mid build
//        if(soldierRefill(rc)){
//            return;
//        }


        if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/10, 150, true)){
            return;
        }

        Surroundings.updateRawSensedSurroundingsONLY(rc);
        // WanderNodes.updateClosestNode(rc);
        RobotInfo[] robotInfos = rc.senseNearbyRobots();

        towerTypeRn = Util.getTypeTowerToBuild(rc, assignedRuin);

        //kamikaze
        if(Global.behavior == RobotBehavior.KAMIKAZE){
            kamikaze(rc, Surroundings.rawSensedSurroundings, robotInfos);
            return;
        }

        if (rc.getPaint()>5){

            if(rc.getPaint() > 50 && rc.getHealth() > 35) {
                //scan for opponent paint/chip towers to attack
                RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
                for (RobotInfo ri : ris) {
                    UnitType type = ri.getType();
                    if (type.isTowerType() && type != UnitType.LEVEL_ONE_DEFENSE_TOWER && type != UnitType.LEVEL_TWO_DEFENSE_TOWER && type != UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                        attackTowerIfPossible(rc, ri.getLocation());
                    }
                }
            }

            // what a great way to fix this problem... courtesy of yours truly
            MapLocation rcLocation = rc.getLocation();
            MapLocation closestCenter = rc.getLocation().translate(-(rcLocation.x % 4 == 0 ? 4 : rcLocation.x % 4)+ Global.srpXOffset, -(rcLocation.y % 4 == 0 ? 4 : rcLocation.y % 4)+ Global.srpYOffset);
            if (rc.canCompleteResourcePattern(closestCenter)){
                rc.completeResourcePattern(closestCenter);
            }


            checkForWorkableRuin(rc, Surroundings.rawSensedSurroundings);

            countSRPReadyAroundPlayer = 0;
            understandSurroundings(rc, Surroundings.rawSensedSurroundings, towerTypeRn);

            towerBuilding(rc, robotInfos);
        } else {
            //  get tf out of the way
            Navigation.wanderTarget = Navigation.spawnLocation;

            lastAssignedRuin = assignedRuin;
            assignedRuin = null;
            targetNonTowerTile = null;
        }


//        System.out.println(targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20);
        // check to see if within safe tile and has a target
        if (assignedRuin == null && targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            // attack if possible
            if (RobotPlayer.canAttackSafely(rc, targetNonTowerTile.getMapLocation())){
                rc.setIndicatorString("ack non tower "  + targetNonTowerTile.getMapLocation() + " asigned? " + (assignedRuin != null));
                if (assignedSRPCenter != null){
                    rc.setIndicatorString("attacked for srp!");
                    rc.attack(targetNonTowerTile.getMapLocation(), Util.getSRPPaintColor(targetNonTowerTile.getMapLocation(), assignedSRPCenter.getMapLocation()));

                    // try to complete possible pattern
//                  MapLocation[] centers = Util.getSRPCenters(targetNonTowerTile.getMapLocation());
//                  MapLocation closest = centers[0];
                    boolean didComplete = false;
                    if (rc.canCompleteResourcePattern(assignedSRPCenter.getMapLocation())){
                        rc.completeResourcePattern(assignedSRPCenter.getMapLocation());
                        didComplete = true;
                    }

                    // if it didn't complete pattern, go to the center of it
                    if (!didComplete){
                        Navigation.weightedBugNav(rc, assignedSRPCenter.getMapLocation(), Global.normalPathfindParams, false);
                    }

                }

                // means its probably done with a tower waiting for it to build
                // so its just gonna go for some empty squares nearby
                else {
                    rc.attack(targetNonTowerTile.getMapLocation(), Util.shouldTileBeSecondaryColor(targetNonTowerTile.getMapLocation()));
                }

                targetNonTowerTile = null;
                Navigation.lastLeftInBugNav = null;

            }

            // other wise go to it  but check if attacked already
            else if (rc.isActionReady()) {
                Navigation.weightedBugNav(rc, targetNonTowerTile.getMapLocation(), Global.normalPathfindParams, true);
            }
        }


        else if (targetNonTowerTile != null && !targetNonTowerTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            if (!Navigation.weightedBugNav(rc, nearestSafeTile.getMapLocation(), Global.normalPathfindParams, false)) {
                nearestSafeTile = null;
                Navigation.lastLeftInBugNav = null;
            } else {
                rc.setIndicatorString("moving to safe tile!");
            }
        }

        // assign wander target
        if (Navigation.wanderTarget == null) {
            int spreadOutOrCenter = Global.rng.nextInt(2);
//            int spreadOutOrCenter = 0;
            if (rc.getPaint() <= 5) spreadOutOrCenter = 1;
            if (assignedRuin != null && rc.getPaint() > 5){
                Navigation.wanderTarget = assignedRuin.getMapLocation();
//                Navigation.informedHusseinWander(rc, assignedRuin.getMapLocation(), 5, 5);
            }
            else {

                /*
                if (Global.roundNumber < 200) {
                    Navigation.wanderTarget = Navigation.informedMirrorBiasedWander(rc);
                }
                 */

                if (spreadOutOrCenter == 0){
                    Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth(), rc.getMapHeight(), true);
                } else {
                    Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth(), rc.getMapHeight(), false);
                }
            }
        }

        // Wandering - dont do it if there is an assigned tile

        if (rc.isMovementReady() && assignedRuin == null) {
            rc.setIndicatorString("Wander Target " + Navigation.wanderTarget + " " + Navigation.lastLeftInBugNav);
            Navigation.weightedBugNav(rc, Navigation.wanderTarget, Global.normalPathfindParams, true);
        }
        // try to reach assigned tile if not already
        else if (rc.isMovementReady() && assignedRuin != null && rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation())>6){
            Navigation.weightedBugNav(rc, assignedRuin.getMapLocation(), Global.normalPathfindParams, false);
        }


        // check if wanderTarget is still valid
        if (Navigation.wanderTarget != null && rc.canSenseLocation(Navigation.wanderTarget)) {
            if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable())  {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            }
        }


        // Paint ruins as we walk if there is ememy paint nearby (might not be better somehow????)
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (currentTile.getPaint() == PaintType.EMPTY && RobotPlayer.canAttackSafely(rc, rc.getLocation()) && flaggedRuin != null
            && currentTile.getMapLocation().isWithinDistanceSquared(flaggedRuin.getMapLocation(), 4)) {
            rc.attack(rc.getLocation());
        }
    }
    // end of run soldier function - just a marker cuz i get lost
    // ^ THIS IS WHY YOU DODNT WRITE SPAGHETTI CODE

    //spaghetti slop
    static void kamikaze(RobotController rc,  MapInfo[] mapInfos, RobotInfo[] robotInfos) throws GameActionException {

        RobotInfo towerTarget = null;
        //scan for opponent paint/chip towers to attack
        RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        for (RobotInfo ri : ris) {
            UnitType type = ri.getType();
            if (type.isTowerType() && type != UnitType.LEVEL_ONE_DEFENSE_TOWER && type != UnitType.LEVEL_TWO_DEFENSE_TOWER && type != UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                towerTarget = ri;
            }

        }

//attackTowerIfPossible(rc, ri.getLocation());
        //WANDER
        if (Navigation.wanderTarget == null && towerTarget == null) {
            Navigation.wanderTarget = Navigation.informedHusseinWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth(), rc.getMapHeight(), true);
        }
        //IF IT FINDS TOWER THEN RUSH IT
        if(towerTarget != null){
            Navigation.wanderTarget = towerTarget.getLocation();
            attackTowerIfPossible(rc, Navigation.wanderTarget);
        }

        if (rc.isMovementReady()){
            Navigation.weightedBugNav_wrapper(rc, Navigation.wanderTarget, Global.normalPathfindParams, false, "");
        }

        if(Global.behaviorExpires < Global.roundNumber){
            Global.behavior = RobotBehavior.NORMAL;
        }
    }

    static void attackTowerIfPossible(RobotController rc, MapLocation towerLoc) throws GameActionException {
        if(!rc.isMovementReady() || !rc.isActionReady()){
            return;
        }
        int distanceSq = rc.getLocation().distanceSquaredTo(towerLoc);

        //Not close enough to the tower
        if (distanceSq > 18){
            Navigation.weightedBugNav(rc, towerLoc, Global.attackPathfindParams, false); // Whatever this is, hopefully it gets closers to the tower
            return;
        }

        //TODO Be wary of 2 bots trying to move to the same space... make sure there is enough space between the attacking bots

        /*Execute the following sequence:
          1. Move within 3 blocks of the tower
          2. Attack
          3. End turn
          4. Attack
          5. Move further than 3 blocks of the tower
         */
        Direction dirTowardsTower = rc.getLocation().directionTo(towerLoc);

        if (rc.getLocation().distanceSquaredTo(towerLoc) > 9 && rc.canMove(dirTowardsTower)){
            rc.move(dirTowardsTower);
            if (rc.canAttack(towerLoc)) rc.attack(towerLoc);
        }
        else {
            if (rc.canAttack(towerLoc)) rc.attack(towerLoc);
            if (rc.canMove(dirTowardsTower.opposite())) {
                rc.move(dirTowardsTower.opposite());
            }
        }


    }



    static boolean shouldWorkForTowerAtTarget(RobotController rc, MapInfo tile, MapInfo[] nearbyTiles) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;

        if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation()) && (rc.getRoundNum() - whenFlagged) < 10){
            return false;
        } else if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation())){
            flaggedRuin = null;
            whenFlagged = 0;
        }


        // TODO: gotta try to optimize this
        for (MapInfo mi : nearbyTiles){
            if (mi.getMapLocation().distanceSquaredTo(tile.getMapLocation()) > 8) continue;
            if (mi.getPaint().isEnemy()){
                // if there are enemy tiles don't work here. save it so that you don't try to work here for a bit
                flaggedRuin = tile;
                whenFlagged = rc.getRoundNum();
                return false;
            }
        }
        return true;
    }

    static void attemptTowerBuild(RobotController rc, GenericTowerType towerType) throws GameActionException {

        if (rc.getNumberTowers() < 25) {
            if (rc.getChips() > 750 && rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation()) >= GameConstants.BUILD_TOWER_RADIUS_SQUARED && rc.senseNearbyRobots(assignedRuin.getMapLocation(), GameConstants.BUILD_TOWER_RADIUS_SQUARED, rc.getTeam()).length < 1){
                Navigation.weightedBugNav(rc, assignedRuin.getMapLocation(), Global.normalPathfindParams, false);
            }
            else {
                switch (towerType){
                    case PAINT:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation());
                            lastAssignedRuin = assignedRuin;
                            assignedRuin = null;
                        }
                        return;

                    case MONEY:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation());
                            lastAssignedRuin = assignedRuin;
                            assignedRuin = null;
                        }
                        return;

                    case DEFENSE:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation());
                            lastAssignedRuin = assignedRuin;
                            assignedRuin = null;
                        }
                        return;

                    default:

                }
            }
        }

    }



    static boolean towerBuilding(RobotController rc, RobotInfo[] ris) throws GameActionException {
        if (rc.getNumberTowers() < 25 && assignedRuin != null) {
//             means no more tower building left to do
            if (farthestRuinTile == null && tooFarRuinTile == null){
                GenericTowerType toweryType = towerTypeRn;
                attemptTowerBuild(rc, toweryType);
                return true;
            }

            if (rc.isMovementReady() && tooFarRuinTile == null){
                Navigation.weightedBugNav(rc, assignedRuin.getMapLocation(), Global.normalPathfindParams, true);
            }

            rc.setIndicatorString("line340 towering" + farthestRuinTile + " " + tooFarRuinTile);

            if (farthestRuinTile == null && tooFarRuinTile != null && Navigation.weightedBugNav(rc, tooFarRuinTile.getMapLocation(), Global.normalPathfindParams, false)){
                // toofartowertile we can't attack yet so try to move there
                rc.setIndicatorString("have too far tile! " + tooFarRuinTile.getMapLocation());
                GenericTowerType toweryType = towerTypeRn;
                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, tooFarRuinTile, toweryType);

                if (RobotPlayer.canAttackSafely(rc, tooFarRuinTile.getMapLocation())) {
                    rc.setIndicatorString("attacked too far" + tooFarRuinTile.getMapLocation().x + " " + tooFarRuinTile.getMapLocation().y);
                    rc.attack(tooFarRuinTile.getMapLocation(), useSecondaryColor);
                    lastTargetNonTowerTile = targetNonTowerTile;
                    targetNonTowerTile = null;
                }

            }
            else if (farthestRuinTile != null){
                rc.setIndicatorString("have farthest tile! " + farthestRuinTile.getMapLocation() + " " + rc.isMovementReady());
                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, farthestRuinTile, towerTypeRn);

                if (rc.canAttack(farthestRuinTile.getMapLocation()))
                    rc.attack(farthestRuinTile.getMapLocation(), useSecondaryColor);

                lastTargetNonTowerTile = targetNonTowerTile;
                targetNonTowerTile = null;
                rc.setIndicatorString("farthest " + farthestRuinTile.getMapLocation().toString() + " " + assignedRuin.getMapLocation().toString() + " " + rc.isMovementReady());

            }


            return true;
        }
        return false;
    }



    public static void checkForWorkableRuin(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        // Search for a nearby ruin to complete.
        if (assignedRuin == null && rc.getNumberTowers() < 25) {
            int length = nearbyTiles.length;
            for (int i = length; --i >= 0;) {
                if (shouldWorkForTowerAtTarget(rc, nearbyTiles[i], nearbyTiles)) {
                    assignedRuin = nearbyTiles[i];
                    return;
                }
            }
        } else if (assignedRuin != null && rc.getNumberTowers() < 25){
            if (rc.canSenseRobotAtLocation(assignedRuin.getMapLocation())) {
                lastAssignedRuin = assignedRuin;
                assignedRuin = null;
            }
            else if (!shouldWorkForTowerAtTarget(rc, assignedRuin, nearbyTiles)){
                lastAssignedRuin = assignedRuin;
                assignedRuin = null;
            }
        }
        else {
            lastAssignedRuin = assignedRuin;
            assignedRuin = null;
        }
    }
    /**
     * Places a "1" mark (signifying a good SRP center) right
     * on top of our current location if we determine it to be a good
     * center for a future SRP. Returns whether or not we placed the mark.
     * <br>
     * <b>Greedy Requirements:</b><br>
     * - No other 1-marks in view range (except in those 4 except tiles)<br>
     * - not(there is enemy paint AND enemy robots in view range)<br>
     * - All tiles within sqrt(8) are passable<br>
     */
    public static boolean tryMarkGreedySRPCenter(RobotController rc) throws GameActionException {
        boolean seenEnemyPaint = false;
        for (int i = Surroundings.rawSensedSurroundings.length; --i >= 0;) {
            MapInfo mi = Surroundings.rawSensedSurroundings[i];

            // if a primary ally mark is visible and NOT exactly 16 units^2 away,
            // then we cannot be on a good srp center rn.
            // note: 16 units^2 means exactly 4 in a cardinal dir, which actually
            // does work for greedy srps.
            if (mi.getMark().isAlly()
                    && !mi.getMark().isSecondary()
                    && mi.getMapLocation().distanceSquaredTo(rc.getLocation()) != 16) {
                System.out.println("srp failed to another one @ " + mi.getMapLocation());
                return false;
            }

            // if close, must be nonpassable
            if (mi.getMapLocation().distanceSquaredTo(rc.getLocation()) <= 8) {
                if (!mi.isPassable()) {
                    System.out.println("srp failed to nonpassable @ " + mi.getMapLocation());
                    return false;
                }
            }

            if (mi.getPaint().isEnemy()) {
                seenEnemyPaint = true;
            }

            if (mi.hasRuin()) {
                if (rc.canSenseRobotAtLocation(mi.getMapLocation())) {
                    // DO NOT BUILD SRPS NEAR ENEMY TOWERS LOL
                    RobotInfo towerThere = rc.senseRobotAtLocation(mi.getMapLocation());
                    if (towerThere.getTeam().equals(rc.getTeam().opponent())) {
                        System.out.println("srp failed to opponent tower @ " + towerThere.getLocation());
                        return false;
                    }
                } else {
                    // dont build near incomplete ruins
                    System.out.println("srp failed to incomplete ruin @ " + mi.getMapLocation());
                    return false;
                }
            }
        }
        if (seenEnemyPaint && rc.senseNearbyRobots(-1, rc.getTeam().opponent()).length != 0) {
            // ENEMY PAINT AND ROBOTS!!! baddddd
            System.out.println("srp failed to both enemy tiles & robots!! scawy");
            return false;
        }

        if (rc.canMark(rc.getLocation())) {
            rc.mark(rc.getLocation(), false);
            return true;
        }
        System.out.println("srp failed to WTF?????");
        return false;
    }



    public static void understandSurroundings(RobotController rc, MapInfo[] mapInfos, GenericTowerType towerTypeRn) throws GameActionException {
        farthestRuinTile = null;
        tooFarRuinTile = null;

        MapInfo tempSRPCenter = null;

        // calculate potential coordinate
        MapLocation rcLocation = rc.getLocation();
        potentialSRPCenter = rc.getLocation().translate(-(rcLocation.x % 4 == 0 ? 4 : rcLocation.x % 4)+ Global.srpXOffset, -(rcLocation.y % 4 == 0 ? 4 : rcLocation.y % 4)+ Global.srpYOffset);
        potentialSRPTileCounter = 0;
        boolean failedSRPCheck = false; // could clean up more by not using int but just trying to reduce bytecode for now

        MapInfo assignedRuinLocal = assignedRuin;
        MapInfo patternTile;

        tryMarkGreedySRPCenter(rc);

        for (int i = mapInfos.length; --i >= 0;) {
            patternTile = mapInfos[i];

            // immediately skip common undesirable candidates
            if (patternTile.isWall()) continue;
            if (patternTile.hasRuin()) continue;
            // what else ^ is automatically undesirable?


            MapLocation patternTileLocation = patternTile.getMapLocation();

            boolean isPatternAlly = patternTile.getPaint().isAlly();
            boolean isPatternSecondary = patternTile.getPaint().isSecondary();

            int rcDistanceToTile = rc.getLocation().distanceSquaredTo(patternTileLocation);
            int patternDistanceToAssigned = assignedRuinLocal != null ? patternTileLocation.distanceSquaredTo(assignedRuinLocal.getMapLocation()) : Integer.MAX_VALUE;


            // detect srps by counting valid squares around potential spot
            /*
            if (!failedSRPCheck && rc.getRoundNum() > Global.roundsBeforeSRP){
                int distanceToPotentialCenter = patternTile.getMapLocation().distanceSquaredTo(potentialSRPCenter);
                if (distanceToPotentialCenter <= 8){
                    boolean color = Util.getSRPPaintColor(patternTileLocation, potentialSRPCenter);
                    if (patternTile.getMark() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary)){
                        potentialSRPTileCounter += 1;
                    }
                    if (patternTile.getMark() != PaintType.EMPTY || patternTile.getPaint().isEnemy()){
                        potentialSRPTileCounter -= 1;
                        failedSRPCheck = true;
                    }
                } else if (distanceToPotentialCenter < 16){
                    if (patternTile.getMark() != PaintType.EMPTY || patternTile.getPaint().isEnemy()){
                        potentialSRPTileCounter -= 1;
                        failedSRPCheck = true;
                    }
                }
                if (potentialSRPTileCounter==25){
                    assignedSRPCenter = rc.senseMapInfo(potentialSRPCenter);
                    if (assignedSRPCenter.getMark() == PaintType.EMPTY && rc.canMark(assignedSRPCenter.getMapLocation())){
                        rc.mark(assignedSRPCenter.getMapLocation(), false);
                    }
                }
            }
                */
            if (assignedSRPCenter == null){
                if ((patternTile.getMark() == PaintType.ALLY_PRIMARY && isPatternAlly)){
                    tempSRPCenter = patternTile;
                }
            }

            if (tempSRPCenter != null && assignedSRPCenter == null){
                if (patternTile.getMapLocation().distanceSquaredTo(tempSRPCenter.getMapLocation())<=8){
                    boolean color = Util.getSRPPaintColor(patternTileLocation, tempSRPCenter.getMapLocation());
                    if (!patternTile.getPaint().isEnemy() && isPatternSecondary != color || patternTile.getPaint() == PaintType.EMPTY){
                        assignedSRPCenter = tempSRPCenter;
                    }
                }
            }

            if (isPatternAlly) {
                if (nearestSafeTile !=  null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                    nearestSafeTile = patternTile;
                } else if (nearestSafeTile == null) {
                    nearestSafeTile = patternTile;
                }
            }

//             find tile for srp (non tower tile)
             // should be ignored if there is a robot tower built already?

            if (rc.getRoundNum() > Global.roundsBeforeSRP){
                if (assignedSRPCenter != null){
//                    boolean check = patternDistanceToAssigned>GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED;
                    boolean otherCheck = patternTileLocation.distanceSquaredTo(assignedSRPCenter.getMapLocation())<=8;
                    if (otherCheck) {
                        boolean color = Util.getSRPPaintColor(patternTileLocation, assignedSRPCenter.getMapLocation());
                        if (!patternTile.getMapLocation().equals(lastTargetNonTowerTile) && (patternTile.getPaint() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary))) {
                            if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())){
                                targetNonTowerTile = patternTile;
                            } else if (targetNonTowerTile == null) {
                                targetNonTowerTile = patternTile;
                            }
                        }
                    }
                }
                // should it go for empty tiles? yes for now
                else if (rc.getRoundNum() > Global.roundsBeforeAttackingRandomEmpties){
                    if ((patternTile.getPaint() == PaintType.EMPTY)) {
                        if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())){
                            targetNonTowerTile = patternTile;
                        } else if (targetNonTowerTile == null) {
                            targetNonTowerTile = patternTile;
                        }
                    }
                }
            }


            // check for tower tile
            if (assignedRuinLocal == null) continue; // can't do rest without an assigned ruin
            if (patternDistanceToAssigned<=GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED){
                boolean useSecondaryColor  = Util.getTowerPatternColor(assignedRuinLocal, patternTile, towerTypeRn);;

                if ((patternTile.getPaint() == PaintType.EMPTY || (isPatternSecondary != useSecondaryColor && isPatternAlly))) {
                    if (RobotPlayer.canAttackSafely(rc, patternTileLocation)) {
                        if (farthestRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(farthestRuinTile.getMapLocation()))
                        {
                            farthestRuinTile = patternTile;
                        }
                        else if (farthestRuinTile == null){
                            farthestRuinTile = patternTile;
                        }
                    } else {
                        if (tooFarRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(tooFarRuinTile.getMapLocation())){
                            tooFarRuinTile = patternTile;
                        } else if (tooFarRuinTile == null){
                            tooFarRuinTile = patternTile;
                        }
                    }
                }
            }
        }

        lastTargetNonTowerTile = targetNonTowerTile;
    }



    // putting all unused functions at the end
    // dont wanna delete them in case ideas come up

    static void bullyMode(RobotController rc) throws GameActionException{
        if (bullyMode){
            rc.setIndicatorString("wander target " + Navigation.wanderTarget.toString());
            boolean foundOneRn = false;

            MapLocation closest = null;

            if (!foundInitialEnemyTower && rc.getLocation().equals(Navigation.wanderTarget)){
                RobotInfo[] ris = rc.senseNearbyRobots(9);
                for (RobotInfo ri : ris){
                    if (ri.getTeam() != rc.getTeam() && ri.getType().isTowerType()){
                        if (closest != null && rc.getLocation().distanceSquaredTo(ri.getLocation())<rc.getLocation().distanceSquaredTo(closest)){
                            closest = ri.getLocation();
                        } else if (closest == null){
                            closest = ri.getLocation();
                        }
                    }
                }
                if (closest != null){
                    Navigation.wanderTarget = closest;
                    foundOneRn = true;
                }
            }



            if (foundOneRn){
                foundInitialEnemyTower = true;
            } else if (foundInitialEnemyTower && !foundOneRn){
                if (!rc.canSenseRobotAtLocation(Navigation.wanderTarget)){
                    Navigation.wanderTarget = Navigation.spawnLocation;
                    if (rc.canSenseLocation(Navigation.spawnLocation)){
                        bullyMode = false;
                    }
                }
            }

            //Navigation.bugNav(rc, Navigation.wanderTarget);

            if (foundInitialEnemyTower){
                if (RobotPlayer.canAttackSafely(rc, Navigation.wanderTarget)){
                    rc.attack(Navigation.wanderTarget);
                }
            }

            return;
        }
    }
    public static boolean soldierRefill(RobotController rc) throws GameActionException{
        if (assignedRuin != null){
            MapInfo[] towerTiles = rc.senseNearbyMapInfos(assignedRuin.getMapLocation(), 8);
            int toBePainted = 0;

            for (MapInfo mi : towerTiles){
                boolean isSecondary = Util.getTowerPatternColor(assignedRuin, mi, Util.getTypeTowerToBuild(rc, mi));
                if (mi.getPaint() == PaintType.EMPTY || (mi.getPaint().isSecondary() != isSecondary && mi.getPaint().isAlly())){
                    toBePainted++;
                }

                // refill if there is enemy tile because can't complete
                if (mi.getPaint().isEnemy()){
                    if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/3, (int) (rc.getType().paintCapacity/1.5), true)){
                        rc.setIndicatorString("REFILLING RETURN TURE!");
                        return true;
                    } else if (rc.getPaint() <= 5){
//                        attemptTowerBuild(rc);
//                        return;
                    }
                    break;
                }
            }

            if (toBePainted*5 > rc.getPaint()){
                // refill if there are too many empty tiles to complete
                if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/3, (int) (rc.getType().paintCapacity/1.5), true)){
                    rc.setIndicatorString("REFILLING RETURN TURE!");
                    return true;
                } else if (rc.getPaint() <= 5){
//                    attemptTowerBuild(rc);
//                    return;
                }
            }
        } else {
            // refill if no assigned ruin
            if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/3, (int) (rc.getType().paintCapacity/1.5), true)){
                rc.setIndicatorString("REFILLING RETURN TURE!");
                return true;
            } else if (rc.getPaint() < 5){
//                return;
            }
        }
        return false;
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
}
