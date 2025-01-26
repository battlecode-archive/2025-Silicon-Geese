package gen_17;

import battlecode.common.*;

public class NewNav {

    static boolean shouldGuessRotation = true; // if I should guess which rotation is the best
    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation lastObstacleFound = null; // latest obstacle I've found in my way
    static int minDistToEnemy = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static MapLocation prevTarget = null; // previous target
    static FastSet visited = new FastSet();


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

    static boolean weightedBugNav(RobotController rc, MapLocation target, double[] weights, boolean avoidTowers) throws GameActionException{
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

//        visited.containsInt(0);

//        if (visited.containsInt(code)) {
//            resetPathfinding();
//        }
//        visited.addInt(code);

        // Update data
        prevTarget = target;

        // If there's an obstacle I try to go around it [until I'm free] instead of
        // going to the target directly
        Direction dir = bugNavWeightedDirection(rc, target, weights, avoidTowers);
        if (lastObstacleFound != null) {
            dir = myLoc.directionTo(lastObstacleFound);
        }

        if (rc.canMove(dir)) {
            resetPathfinding();
        }

        //ok so follow the edge i guess
        // I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try
        // to go out of the map I change the orientation
        // Note that we have to try at most 16 times since we can switch orientation in
        // the middle of the loop. (It can be done more efficiently)
        for (int i = 8; i-- > 0;) {
            MapLocation newLoc = myLoc.add(dir);
            if (rc.canSenseLocation(newLoc)) {
                if (rc.canMove(dir)) {
                    rc.move(dir);
                    return true;
                }
            }
            if (!rc.onTheMap(newLoc)) {
                rotateRight = !rotateRight;
            }
            else if (!rc.sensePassability(newLoc)) {
                // This is the latest obstacle found if
                // - I can't move there
                // - It's on the map
                // - It's not passable
                lastObstacleFound = newLoc;
                if (shouldGuessRotation) {
                    shouldGuessRotation = false;
                    // Rotate left and right and find the first dir that you can move in
                    Direction dirL = dir;
                    for (int j = 8; j-- > 0;) {
                        if (rc.canMove(dirL))
                            break;
                        dirL = dirL.rotateLeft();
                    }

                    Direction dirR = dir;
                    for (int j = 8; j-- > 0;) {
                        if (rc.canMove(dirR))
                            break;
                        dirR = dirR.rotateRight();
                    }

                    // Check which results in a location closer to the target
                    MapLocation locL = myLoc.add(dirL);
                    MapLocation locR = myLoc.add(dirR);

                    int lDist = distance(target, locL);
                    int rDist = distance(target, locR);
                    int lDistSq = target.distanceSquaredTo(locL);
                    int rDistSq = target.distanceSquaredTo(locR);

                    if (lDist < rDist) {
                        rotateRight = false;
                    } else if (rDist < lDist) {
                        rotateRight = true;
                    } else {
                        rotateRight = rDistSq < lDistSq;
                    }
                }
            }
            if (rotateRight){dir = dir.rotateRight();}
            else dir = dir.rotateLeft();
        }
        if (rc.canMove(dir)){ rc.move(dir);}
        return true;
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
    static Direction bugNavWeightedDirection(RobotController rc, MapLocation target, double[] weights, boolean avoidTowers) throws GameActionException{
        MapLocation myLoc = rc.getLocation();

        Direction dir = myLoc.directionTo(target);

        double minCost = Integer.MAX_VALUE;
        Direction minDir = dir; //direction that minimizes cost of moving there
        Direction tempDir = dir; //direction that looks around

        //for avoiding enemies
        RobotInfo[] ris = rc.senseNearbyRobots(-1,  rc.getTeam().opponent());



        //THIS part scans surrounding 8 tiles to find one with the lowest 'cost' (closest to target & highest weight)
        for(int j = 8; j-- > 0;){
            MapLocation newLocation = myLoc.add(tempDir);

            // ignore walls and tiles outside map
            if(!rc.onTheMap(newLocation)){
                tempDir = tempDir.rotateRight();
                continue;
            }

//            double visitedPenalty = visited.containsInt(getCode(rc, newLocation)) ? 300 : 0;

            double weight = weights[tileToWeightIndex(rc.senseMapInfo(newLocation))]; //higher weight = better
            int dist = target.distanceSquaredTo(newLocation);

            double towerWeight = 1;

            if(avoidTowers) {
                for (RobotInfo ri : ris){
                    //negative when not in range
                    int distBetweenRobots = ri.getType().actionRadiusSquared - newLocation.distanceSquaredTo(ri.getLocation());
                    if (ri.getType().isTowerType() && distBetweenRobots > 0){
                        towerWeight = distBetweenRobots * 40; //increases cost a lot based on how close to center - this range also will make it easier for robots to move away
                        break;
                    }
                }
            }

            double cost = towerWeight * dist / weight; //prioritizes smaller distances (direction to target) and higher weights
            if(cost < minCost){
                minCost = cost;
                minDir = tempDir;
            }

            tempDir = tempDir.rotateRight(); //rotate to scan
        }
        dir = minDir;

        return dir;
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
