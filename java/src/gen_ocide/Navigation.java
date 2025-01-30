package gen_ocide;

import battlecode.common.*;


public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;

    public static int xWallOppositeSpawnLocation;
    public static int xWallNearSpawnLocation;
    public static int yWallOppositeSpawnLocation;
    public static int yWallNearSpawnLocation;

    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation prevTarget = null; // previous target
    static FastSet visited = new FastSet();


    static MapLocation lastObstacleFound = null;
    static char[] lastLocsVisited = new char[12];
    static int minDistToTarget = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static Direction tracingDirection = null;



    public static void husseinWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation, boolean calculateConstant) throws GameActionException {
        int constant = 1;

        if(calculateConstant){
            //epic formula
            constant = (int) (17.2 * Math.pow(2.71, -0.0016* Global.mapSize) + 1);
            if(constant > 10) constant = 10;
            if(constant < 1) constant = 1;
        }
        // the american government has prevented me from using gaussians so snad
        while (wanderTarget == null || wanderTarget.equals(rc.getLocation())) {
            int x = Global.rng.nextInt(target.x-xDeviation/(2*constant), target.x+xDeviation/(2*constant));
            int y = Global.rng.nextInt(target.y-yDeviation/(2*constant), target.y+yDeviation/(2*constant));
            wanderTarget = new MapLocation(x, y);
//            System.out.println(wanderTarget);
        }
    }

    public static MapLocation informedWander(RobotController rc, MapLocation target, int xdev, int ydev) throws GameActionException {

        MapLocation wander = returnHusseinWander(rc, target, xdev, ydev);

        // Navigation.wanderTarget = WanderNodes.getRandomActiveLocation();

        // run one iteration of checking
        if (WanderNodes.isNearestNodeInactive(wander)) {
            System.out.println("wander was BAD!! was: " + wander);
            wander = returnHusseinWander(rc, target, xdev, ydev); // gen again
            System.out.println("^^^ became: " + wander);
        }

        return wander;
    }

    public static MapLocation returnHusseinWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation) throws GameActionException {
        // the american government has prevented me from using gaussians so snad
        int x = Global.rng.nextInt(0, Global.mapWidth);
        int y = Global.rng.nextInt(0, Global.mapHeight);
        return new MapLocation(x, y);
    }

    /**
     * Returns a maplocation thats more likely to be on the opposite side of the map
     * from our spawnpoint. maybe use this in earlygame?<br>
     * Also, can adjust the exponent (higher makes it even more biased)
     */
    public static MapLocation mirrorBiasedWander(RobotController rc) {

        // exponentiating biases these proportions closer to 1 (higher values more likely)
        double propToOppositeXEdge = 1 - Math.pow(Global.rng.nextFloat(), 1.2f);
        double propToOppositeYEdge = 1 - Math.pow(Global.rng.nextFloat(), 1.2f);

        // these should be either positive or negative of the map size
        int xDist = xWallOppositeSpawnLocation - xWallNearSpawnLocation;
        int yDist = yWallOppositeSpawnLocation - yWallNearSpawnLocation;

        MapLocation ret = new MapLocation(
                xWallNearSpawnLocation + (int) Math.round(xDist * propToOppositeXEdge),
                yWallNearSpawnLocation + (int) Math.round(yDist * propToOppositeYEdge)
        );

        // System.out.println("mirrorWander: spawn@" + Navigation.spawnLocation + ", yielded " + ret + ", props were " + propToOppositeXEdge + " " + propToOppositeYEdge + " / walls" + xWallOppositeSpawnLocation + " " + yWallOppositeSpawnLocation);

        return ret;
    }

    static int distance(MapLocation A, MapLocation B) {
        return Math.max(Math.abs(A.x - B.x), Math.abs(A.y - B.y));
    }




    static boolean weightedBugNav(RobotController rc, MapLocation target, PathfindParams pathfindParams, boolean avoidTowers) throws GameActionException {
        rc.setIndicatorString("Called Nav " + target);
        if (!rc.isMovementReady()) return false;

        if (target == null) {
            minDistToTarget = 999;
            prevTarget = null;
            return false;
        }


        if (rc.getLocation().equals(target)) {
            rc.setIndicatorString("Already here cuh " + target);
            minDistToTarget = 999;
            clearLastLocsVisited();
            return false;
        }


        if (!target.equals(prevTarget)){
            minDistToTarget = distance(rc.getLocation(), target);
//            clearLastLocsVisited();
        }
        prevTarget = target;


        if (distance(rc.getLocation(), target) <= minDistToTarget){
            lastObstacleFound = null;
            minDistToTarget = distance(rc.getLocation(), target);
        }

        rc.setIndicatorString("Nav Target " + target);

        shiftArrayAdd(encodeTile(rc.getLocation()));


        Direction dirToTarget = rc.getLocation().directionTo(target);
        Direction dir = dirToTarget;
        MapLocation newLoc = rc.getLocation().add(dirToTarget);
        if (rc.senseMapInfo(newLoc).isWall() && lastObstacleFound == null){
            lastObstacleFound = newLoc;
            dir = rc.getLocation().directionTo(lastObstacleFound);
            tracingDirection = dir;

            int centerXDelta = Global.mapCenter.x - rc.getLocation().x;
            int centerYDelta = Global.mapCenter.y - rc.getLocation().y;


            double angleToCenter = Math.atan2(centerYDelta, centerXDelta) - Math.atan2(dir.dy, dir.dx);
//            rotateRight = angleToCenter < 0;

        } else if (lastObstacleFound != null){
            dir = tracingDirection;
        }


        float bestLocValue = 1000f;
        Direction bestDir = null;

        rc.setIndicatorString("nav dir " + dir.toString() + " targ " + target);


        RobotInfo[] nearbyRobots = rc.senseNearbyRobots();
        int numRobots = nearbyRobots.length;
        for (int i = 8; i-- > 0;){

            newLoc = rc.getLocation().add(dir);
            if (!rc.onTheMap(newLoc)) {
                rotateRight = !rotateRight;
                if (rotateRight){dir = dir.rotateRight();}
                else dir = dir.rotateLeft();
                continue;
            }

            MapInfo newLocInfo = rc.senseMapInfo(newLoc);

            if (lastObstacleFound != null){
                if (rc.canMove(dir)){
                    rc.move(dir);
                    rc.setIndicatorString("avoiding wall? " + tracingDirection.toString() + " " + target);
                    if (rotateRight){
                        tracingDirection = dir.rotateLeft().rotateLeft();
                    }
                    else {
                        tracingDirection = dir.rotateRight().rotateRight();
                    }

                    return true;
                }
                if(rotateRight){
                    dir = dir.rotateRight();
                } else {
                    dir = dir.rotateLeft();
                }

                continue;
            }

            if (rc.canMove(dir) && lastObstacleFound == null) {
                float thisCost = 0;

                // cost calculations; // go to Global class to see what index corresponds to what
                // these aren't params so that it's easier to tune all function calls
                // theres probably still a cleaner way
                for (int j = numRobots; --j >= 0; ) {
                    if (avoidTowers){
                        //Check if space is in range of ememy tower
                        if (nearbyRobots[j].getTeam() != rc.getTeam() && nearbyRobots[j].getType().isTowerType() && newLoc.distanceSquaredTo(nearbyRobots[j].getLocation()) <= nearbyRobots[j].getType().actionRadiusSquared) {
                            thisCost += 10;
                        }
                    }

                    if (nearbyRobots[j].getTeam() == rc.getTeam() &&  nearbyRobots[j].getType().isRobotType()){
                        if (nearbyRobots[j].getLocation().distanceSquaredTo(newLoc)<=2){
                            thisCost += pathfindParams.allyRobotCost;
                        }

                    }
                }


                float tileSparsityBuff = 0f;
                int costIndex = getNavCostIndex(newLocInfo);
                if (costIndex == 2) { // enemy or empty tile
                    MapLocation twoTileAhead = newLoc.add(dir);
                    if (rc.onTheMap(twoTileAhead)){
                        MapInfo aheadTile = rc.senseMapInfo(twoTileAhead);
                        if (aheadTile.getPaint().isAlly() && aheadTile.isPassable()){ tileSparsityBuff = pathfindParams.tileSparsityBuff; }
                    }
                }

                thisCost += getTileTypeCost(newLocInfo, pathfindParams);
                thisCost -= tileSparsityBuff;
                thisCost += (12 - charInArray(encodeTile(newLoc))) * pathfindParams.repeatPositionCost; // notice this is a multiplication for repeated position cost - didn't feel like complicating with if statements or smth


                if (distance(newLoc, target) < minDistToTarget){
                    thisCost -= pathfindParams.closerTileBuff; // distance buff
                }

                // TODO: will find a direction no matter what. what if in some cases we shouldn't move?
                if (thisCost < bestLocValue){
                    bestLocValue = thisCost;
                    bestDir = dir;
                }
            }


//            dir = dir.rotateRight();

            if (rotateRight) {
                dir = dir.rotateRight();
            }
            else {
                dir = dir.rotateLeft();
            }
        }

        if (bestDir != null && bestLocValue < 100) {
            if (rc.canMove(bestDir)) {
                rc.move(bestDir);
                Memory.locationsReachedSinceLastTargetChange.addLocation(rc.getLocation());
            } else {
                return false;
            }
        }

        return true;

    }





    static boolean weightedBugNav0(RobotController rc, MapLocation target, PathfindParams pathfindParams, boolean avoidTowers) throws GameActionException{
        if (!rc.isMovementReady()) return false;
        if (target == null) return false;
        if(rc.getLocation().equals(target)){
            resetPathfinding();
            // System.out.println("232 RESET PATHFINDING " + target);
            return false;
        }

        // different target? ==> previous data does not help!
        if (prevTarget == null || target.distanceSquaredTo(prevTarget) > 0) {
            resetPathfinding();
            // System.out.println("239 RESET PATHFINDING " + target);
        }


        MapLocation myLoc = rc.getLocation();
        int d = distance(myLoc, target);
        // No longer occluded
        if (d < minDistToTarget) {
            minDistToTarget = d;
        }

        int code = getCode(rc, target);
        if (visited.containsInt(code)) {
            resetPathfinding();
            // System.out.println("253 RESET PATHFINDING " + target);
        }
        visited.addInt(code);


        shiftArrayAdd(encodeTile(myLoc));

        // Update data
        prevTarget = target;

        // If there's an obstacle I try to go around it [until I'm free] instead of
        // going to the target directly
        Direction dir = myLoc.directionTo(target);



        //ok so follow the edge i guess
        // I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try
        // to go out of the map I change the orientation
        // Note that we have to try at most 16 times since we can switch orientation in
        // the middle of the loop. (It can be done more efficiently)

        RobotInfo[] nearbyRobots = rc.senseNearbyRobots();
        int numRobots = nearbyRobots.length;

        Direction bestDir = null;
        float bestLocValue = Float.MAX_VALUE;

        for (int i = 8; i-- > 0;) {
            MapLocation newLoc = myLoc.add(dir);
            if (!rc.onTheMap(newLoc)) {
                rotateRight = !rotateRight;
                if (rotateRight){dir = dir.rotateRight();}
                else dir = dir.rotateLeft();
                continue;

            }

            MapInfo newLocInfo = rc.senseMapInfo(newLoc);



            lastObstacleFound = newLoc;


            if (rc.canMove(dir)) {
                float thisCost = 0;

                // cost calculations; // go to Global class to see what index corresponds to what
                // these aren't params so that it's easier to tune all function calls
                // theres probably still a cleaner way
                for (int j = numRobots; --j >= 0; ) {
                    if (avoidTowers){
                        //Check if space is in range of ememy tower
                        if (nearbyRobots[j].getTeam() != rc.getTeam() && nearbyRobots[j].getType().isTowerType() && newLoc.distanceSquaredTo(nearbyRobots[j].getLocation()) <= nearbyRobots[j].getType().actionRadiusSquared) {
                            thisCost += 10;
                        }
                    }

                    if (nearbyRobots[j].getTeam() == rc.getTeam() &&  nearbyRobots[j].getType().isRobotType()){
                        if (nearbyRobots[j].getLocation().distanceSquaredTo(newLoc)<=2){
                            thisCost += pathfindParams.allyRobotCost;
                        }

                    }
                }


                float tileSparsityBuff = 0f;
                int costIndex = getNavCostIndex(newLocInfo);
                if (costIndex == 2) { // enemy or empty tile
                    MapLocation twoTileAhead = newLoc.add(dir);
                    if (rc.onTheMap(twoTileAhead)){
                        MapInfo aheadTile = rc.senseMapInfo(twoTileAhead);
                        if (aheadTile.getPaint().isAlly() && aheadTile.isPassable()){ tileSparsityBuff = pathfindParams.tileSparsityBuff; }
                    }
                }

                thisCost += getTileTypeCost(newLocInfo, pathfindParams);
                thisCost -= tileSparsityBuff;
                thisCost += (12 - charInArray(encodeTile(newLoc))) * pathfindParams.repeatPositionCost; // notice this is a multiplication for repeated position cost - didn't feel like complicating with if statements or smth

                int thisDistance = distance(target, newLoc);
                if (thisDistance < minDistToTarget){
                    thisCost -= pathfindParams.closerTileBuff; // distance buff
                }

                // TODO: will find a direction no matter what. what if in some cases we shouldn't move?
                if (thisCost < bestLocValue){
                    bestLocValue = thisCost;
                    bestDir = dir;
                }
            }

            if (rotateRight){dir = dir.rotateRight();}
            else dir = dir.rotateLeft();
        }

        if (bestDir != null && bestLocValue < 100) {
            if (rc.canMove(bestDir)) {
                rc.move(bestDir);
                Memory.locationsReachedSinceLastTargetChange.addLocation(rc.getLocation());
            } else {
                return false;
            }
        }

        return true;
    }

    /** <important>READ!!!</important>
     * A wrapper for <code>weightedBugNav</code> that updates some debug information <b>ON SUCCESS</b>
     * (doesnt update any info if failed). IT WOULD BE BEST IF U GUYS COULD USE THIS FUNCTION INSTEAD
     * OF WEIGHTEDBUGNAV, SINCE ITS HELPFUL FOR DEBUGGING.
     */
    public static boolean weightedBugNav_wrapper(RobotController rc, MapLocation target, PathfindParams pathfindParams, boolean avoidTowers, String reasonIfSuccess) throws GameActionException {
        boolean bugNavResult = Navigation.weightedBugNav(rc, target, pathfindParams, avoidTowers);
        if (bugNavResult) {
            Debug.targetPassedIntoBugnav = target;
            Debug.lastUpdated = rc.getRoundNum();
            Debug.bugnavReason = reasonIfSuccess;
        }
        return bugNavResult;
    }

    static float getTileTypeCost(MapInfo tile, PathfindParams pathfindParams){
        return switch (tile.getPaint()){
            case ALLY_PRIMARY, ALLY_SECONDARY -> pathfindParams.allyTileCost;
            case ENEMY_PRIMARY, ENEMY_SECONDARY -> pathfindParams.enemyTileCost;
            default -> pathfindParams.emptyTileCost;
        };
    }

    static int getNavCostIndex(MapInfo tile){
        return switch (tile.getPaint()) {
            case ALLY_PRIMARY, ALLY_SECONDARY -> 0;
            case ENEMY_PRIMARY, ENEMY_SECONDARY -> 2;
            default -> 1;
        };
    }

    // clear some of the previous data
    static void resetPathfinding() {
        lastObstacleFound = null;
        minDistToTarget = 99999;
        visited.clear();

    }

    static int getCode(RobotController rc, MapLocation target) {
        int x = rc.getLocation().x;
        int y = rc.getLocation().y;
        Direction obstacleDir = rc.getLocation().directionTo(target);
        if (lastObstacleFound != null)
            obstacleDir = rc.getLocation().directionTo(lastObstacleFound);
        int bit = rotateRight ? 1 : 0;
        return (((((x << 6) | y) << 4) | obstacleDir.ordinal()) << 1) | bit;
    }

    static void shiftArrayAdd(char loc){
        for (int i = 11; i-- > 0;){
            lastLocsVisited[i+1] = lastLocsVisited[i];
            lastLocsVisited[i] = loc; // zero means most recent
        }
    }

    static int charInArray(char target){
        for (int i = 12; i-- > 0;){
            if(lastLocsVisited[i] == target){
                return i;
            }
        }
        return 12;
    }

    static void clearLastLocsVisited(){
        for (int i = 12; i-- > 0;){
            lastLocsVisited[i] = 63;
        }
    }

    static char encodeTile(MapLocation tile) {
        int encoded = 0;
        encoded |= (tile.x << 6); // board size max 60
        encoded |= tile.y;

        return ((char) (encoded));
    }

}
