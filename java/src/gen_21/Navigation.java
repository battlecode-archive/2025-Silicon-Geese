package gen_21;

import battlecode.common.*;


public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;
    static MapLocation lastLeftInBugNav; // used to track last positions

    public static final int maxRotations = 3;

    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation lastObstacleFound = null; // latest obstacle I've found in my way
    static int minDistToTarget = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static MapLocation prevTarget = null; // previous target
    static FastSet visited = new FastSet();
    static char[] last8LocVisited = new char[12];

    static int obstacleStartDist = 0;
    static boolean isTracing = false;
    static Direction tracingDirection = null;

    public static void husseinWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation) throws GameActionException {
        // the american government has prevented me from using gaussians so snad
        while (wanderTarget == null || wanderTarget.equals(rc.getLocation())) {
            int x = Global.rng.nextInt(target.x-xDeviation/2, target.x+xDeviation/2);
            int y = Global.rng.nextInt(target.y-yDeviation/2, target.y+yDeviation/2);
            wanderTarget = new MapLocation(x, y);
        }
    }

    public static MapLocation returnHusseinWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation) throws GameActionException {
        // the american government has prevented me from using gaussians so snad
        int x = Global.rng.nextInt(target.x-xDeviation/2, target.x+xDeviation/2);
        int y = Global.rng.nextInt(target.y-yDeviation/2, target.y+yDeviation/2);
        return new MapLocation(x, y);
    }



    static int distance(MapLocation A, MapLocation B) {
        return Math.max(Math.abs(A.x - B.x), Math.abs(A.y - B.y));
    }


    static boolean weightedBugNav(RobotController rc, MapLocation target, PathfindParams pathfindParams, boolean avoidTowers) throws GameActionException {
        // target changes too often
        if (!target.equals(prevTarget) || charInArray(last8LocVisited, encodeTile(rc.getLocation())) != 12) {
//            System.out.println(target + " " + !target.equals(prevTarget) + " " + );
            isTracing = false;
            prevTarget = target;
            BresenhamLine.createLine(target, rc.getLocation());
            rc.setIndicatorLine(target, rc.getLocation(), 1, 1, 1);

            for (int i = 12; --i > 0;) {
                last8LocVisited[i] = 63;
            }
        }

        Direction dir = rc.getLocation().directionTo(target);
        MapLocation oneAhead = rc.getLocation().add(dir);
        MapLocation twoAhead = oneAhead.add(dir);
        // basic sparsity check ig
        if (rc.onTheMap(oneAhead) && rc.onTheMap(twoAhead) && pathfindParams.avoidGoingDeepIntoEnemyTerritory && rc.senseMapInfo(oneAhead).getPaint().isEnemy() && rc.senseMapInfo(twoAhead).getPaint().isEnemy()) {
            return false;
        }

        // alright add each cost one by one lmao
        // add a line + less distance bonus

        if (!isTracing)  {
            if (rc.canMove(dir)){
                shiftArrayAdd(encodeTile(rc.getLocation()), last8LocVisited);
                rc.move(dir);
                return true;
            } else {
                isTracing = true;
                tracingDirection = dir;
                obstacleStartDist = rc.getLocation().distanceSquaredTo(target);

                return weightedMove(rc, target, pathfindParams, avoidTowers);
            }
        } else {
            if (BresenhamLine.line.containsLocation(rc.getLocation()) && rc.getLocation().distanceSquaredTo(target)<obstacleStartDist) {
                isTracing = false;
                for (int i = 12; --i > 0;) {
                    last8LocVisited[i] = 63;
                }
                return true;

            } else {
                return weightedMove(rc, target, pathfindParams, avoidTowers);
            }
        }
//        return false;
    }

    static boolean weightedMove(RobotController rc, MapLocation target, PathfindParams pathfindParams, boolean avoidTowers) throws GameActionException {
        if (rc.canMove(tracingDirection)) {
            shiftArrayAdd(encodeTile(rc.getLocation()), last8LocVisited);
            rc.move(tracingDirection);
            tracingDirection = tracingDirection.rotateRight().rotateRight();
            return true;
        } else {
            Direction bestDir = tracingDirection;
            float lowestCost = 999999.0f;
            for (int i = 8; i-- > 0;) {
                tracingDirection = tracingDirection.rotateLeft();
                if (rc.canMove(tracingDirection)) {
                    MapLocation newLoc = rc.getLocation().add(tracingDirection);
                    MapInfo newLocInfo = rc.senseMapInfo(newLoc);

                    float thisMoveCost = 0.0f;
                    if (newLocInfo.getPaint().isEnemy()) {
                       thisMoveCost += pathfindParams.enemyTileCost;
                    }

                    thisMoveCost += (8 - i + 1) * .01f; // more it turns more cost


                    if (thisMoveCost < lowestCost) {
                        lowestCost = thisMoveCost;
                        bestDir = tracingDirection;
                    }

                    break;
                }
            }
            if (rc.canMove(bestDir)) {
                shiftArrayAdd(encodeTile(rc.getLocation()), last8LocVisited);
                rc.move(bestDir);
                tracingDirection = bestDir.rotateRight().rotateRight();
                return true;
            }
        }
        return false;
    }

    // old lol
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


        shiftArrayAdd(encodeTile(myLoc), last8LocVisited);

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
                if (costIndex == 1 || costIndex == 2) { // enemy or empty tile
                    MapLocation twoTileAhead = newLoc.add(dir);
                    if (rc.onTheMap(twoTileAhead)){
                        MapInfo aheadTile = rc.senseMapInfo(twoTileAhead);
                        if (!aheadTile.getPaint().isEnemy() && aheadTile.isPassable()){ tileSparsityBuff = pathfindParams.tileSparsityBuff; }
                    }
                }

                thisCost += getTileTypeCost(newLocInfo, pathfindParams);
                thisCost -= tileSparsityBuff;
                thisCost += (12 - charInArray(last8LocVisited, encodeTile(newLoc))) * pathfindParams.repeatPositionCost; // notice this is a multiplication for repeated position cost - didn't feel like complicating with if statements or smth

                int thisDistance = distance(target, newLoc);
                if (thisDistance < minDistToTarget){
                    thisCost -= pathfindParams.closerTileBuff; // distance buff
                } else if (thisDistance > minDistToTarget) {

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
            } else {
                return false;
            }
        }

        return true;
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
    static void shiftArrayAdd(char loc, char[] arr){
        for (int i = 11; i-- > 0;){
            arr[i+1] = arr[i];
            arr[i] = loc; // zero means most recent
        }
    }
    static int charInArray(char[] arr, char target){
        for (int i = 12; i-- > 0;){
            if(arr[i] == target){
                return i;
            }
        }
        return 12;
    }

    static char encodeTile(MapLocation tile) {
        int encoded = 0;
        encoded |= (tile.x << 6); // board size max 60
        encoded |= tile.y;

        return ((char) (encoded));
    }

}
