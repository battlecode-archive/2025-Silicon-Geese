package gen_14;

import battlecode.common.*;

public class NewNav {

    static boolean shouldGuessRotation = true; // if I should guess which rotation is the best
    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation lastObstacleFound = null; // latest obstacle I've found in my way
    static int minDistToEnemy = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static MapLocation prevTarget = null; // previous target
    static SBSet visited = new SBSet();


    static int distance(MapLocation A, MapLocation B) {
        return Math.max(Math.abs(A.x - B.x), Math.abs(A.y - B.y));
    }

    static int tileToWeightIndex(MapInfo tile){
        PaintType paint = tile.getPaint();
        return switch (paint) { //wtf java switch can do this??
            case ALLY_PRIMARY, ALLY_SECONDARY -> 0;
            case ENEMY_PRIMARY, ENEMY_SECONDARY -> 2;
            default -> 1;
        };
    }
    /**
     * weighted bug nav
     *
     * @param rc controller
     * @param target map target
     * @param weights - array of 3 doubles: [ALLY_WEIGHT, NEUTRAL_WEIGHT, ENEMY_WEIGHT]
     *
     * @return idk tbh
     * @throws GameActionException idk
     *
     */
    static boolean weightedBugNav(RobotController rc, MapLocation target, double[] weights) throws GameActionException{

        // different target? ==> previous data does not help!
        if (prevTarget == null || target.distanceSquaredTo(prevTarget) > 0) {
            resetPathfinding();
        }


        MapLocation myLoc = rc.getLocation();
        int d = distance(myLoc, target);
        // No longer occluded
        if (d < minDistToEnemy) {
            resetPathfinding();
            minDistToEnemy = d;
        }

        int code = getCode(rc, target);

        if (visited.containsInt(code)) {
            resetPathfinding();
        }
        visited.addInt(code);

        // Update data
        prevTarget = target;

        // If there's an obstacle I try to go around it [until I'm free] instead of
        // going to the target directly
        Direction dir = myLoc.directionTo(target);
        if (lastObstacleFound != null) {
            dir = myLoc.directionTo(lastObstacleFound);
        }

        if (rc.canMove(dir)) {
            resetPathfinding();
        }

        double minCost = Integer.MAX_VALUE;
        Direction minDir = dir; //direction that minimizes cost of moving there
        Direction tempDir = dir; //direction that looks around

        //THIS part scans surrounding 8 tiles to find one with the lowest 'cost' (closest to target & highest weight)
        for(int j = 8; j-- > 0;){
            //TODO: add visited buffer
            MapLocation newLocation = myLoc.add(tempDir);
            double weight = weights[tileToWeightIndex(rc.senseMapInfo(newLocation))]; //higher weight = better
            //ignore walls and tiles outside map
            if(!rc.sensePassability(newLocation) || !rc.onTheMap(newLocation)){
                continue;
            }
            int dist = distance(target, newLocation);

            double cost = dist / weight; //prioritizes smaller distances (direction to target) and higher weights
            if(cost < minCost){
                minCost = cost;
                minDir = tempDir;
            }

            tempDir = tempDir.rotateRight(); //rotate to scan
        }

        dir = minDir;

        if (rc.canMove(dir)){ rc.move(dir);}
        return true;
    }

    // clear some of the previous data
    static void resetPathfinding() {
        lastObstacleFound = null;
        minDistToEnemy = 99999;
        visited.clear();
        shouldGuessRotation = true;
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
}
