package gen_14;

import battlecode.common.*;

public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;

    static MapLocation lastLeftInBugNav;

    public static final int maxRotations = 3;

    static boolean shouldGuessRotation = true; // if I should guess which rotation is the best
    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation lastObstacleFound = null; // latest obstacle I've found in my way
    static int minDistToEnemy = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static MapLocation prevTarget = null; // previous target
    static SBSet visited = new SBSet();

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

    public static void wander(RobotController rc) throws GameActionException {

        int halfSize = Math.max(rc.getMapHeight(), rc.getMapWidth()) / 2;
        int maxDistance = halfSize * halfSize;

        while (wanderTarget == null || rc.canSenseLocation(wanderTarget) || spawnLocation.distanceSquaredTo(wanderTarget) > maxDistance) {
            if (Comms.currentDuty != null) {
                wanderTarget = Comms.currentDuty.getTargetLocation();
                System.out.println("[soldier wander]: wanderTarget WAS null, but we have active duty!! responding to " + Comms.currentDuty);
            } else {
                wanderTarget = new MapLocation(Global.rng.nextInt(rc.getMapWidth()), Global.rng.nextInt(rc.getMapHeight()));
            }
        }
    }

    public static void biasedWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation) throws GameActionException {

        int halfSize = Math.max(rc.getMapHeight(), rc.getMapWidth()) / 2;
        int maxDistance = halfSize * halfSize;

        while (wanderTarget == null || rc.canSenseLocation(wanderTarget) || spawnLocation.distanceSquaredTo(wanderTarget) > maxDistance || wanderTarget.equals(rc.getLocation())) {
            int x = (int) Global.rng.nextGaussian(target.x, xDeviation);
            int y = (int) Global.rng.nextGaussian(target.y, yDeviation);
            x = Math.clamp(x, 0, rc.getMapWidth()-1);
            y = Math.clamp(y, 0, rc.getMapHeight()-1);
            wanderTarget = new MapLocation(x, y);
        }
    }

    public static MapLocation returnGaussianWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation) throws GameActionException {
        int x = (int) Global.rng.nextGaussian(target.x, xDeviation);
        int y = (int) Global.rng.nextGaussian(target.y, yDeviation);
        x = Math.clamp(x, 0, rc.getMapWidth()-1);
        y = Math.clamp(y, 0, rc.getMapHeight()-1);
        return new MapLocation(x, y);

    }



    /**
     * Surprisingly decent bugNav, prevents loops by checking if it's going back to the last position it was at.
     * @param rc
     * @param target
     * @return
     * @throws GameActionException
     */

    public static boolean bugNav(RobotController rc, MapLocation target) throws GameActionException {
        //future
        // keep turning right whenever colliding
        // keep track of previous tiles just in case so that you don't try to go back to bad palce

        Direction dir = rc.getLocation().directionTo(target);
        MapLocation endPoint = rc.getLocation().add(dir);
        if (rc.canMove(dir) && !endPoint.equals(lastLeftInBugNav)) {
            lastLeftInBugNav = rc.getLocation();
            rc.move(dir);
            return true;
        } else {
            Direction rotating = dir;
            for (int i = maxRotations; --i >= 0;) {
                rotating = rotating.rotateRight();
                if(rc.canMove(rotating)) {
                    lastLeftInBugNav = rc.getLocation();
                    rc.move(rotating);
                    return true;
                }
            }
        }

        return false;
    }



    static int distance(MapLocation A, MapLocation B) {
        return Math.max(Math.abs(A.x - B.x), Math.abs(A.y - B.y));
    }

    static boolean weightedBugNav(RobotController rc, MapLocation target) throws GameActionException{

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




    public static boolean bugNavAvoidEnemy(RobotController rc, MapLocation target) throws GameActionException {
        Direction dir = rc.getLocation().directionTo(target);
        MapLocation endPoint = rc.getLocation().add(dir);
        if (rc.canMove(dir) && !endPoint.equals(lastLeftInBugNav) && !rc.senseMapInfo(endPoint).getPaint().isEnemy()) {
            lastLeftInBugNav = rc.getLocation();
            rc.move(dir);
            return true;
        } else {
            Direction rotating = dir;
            for (int i = maxRotations; --i >= 0;) {
                rotating = rotating.rotateRight();
                endPoint = rc.getLocation().add(rotating);
                if (endPoint.x < 0 || endPoint.x > rc.getMapWidth()-1) continue;
                if (endPoint.y < 0 || endPoint.y > rc.getMapHeight()-1) continue;
                MapInfo sensedEndpoint = rc.senseMapInfo(endPoint);
                if(rc.canMove(rotating) && !sensedEndpoint.getPaint().isEnemy()) {
                    if (sensedEndpoint.getPaint() != PaintType.EMPTY || rc.getPaint() > 5){
                        lastLeftInBugNav = rc.getLocation();
                        rc.move(rotating);
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static boolean bugNavOnlyAlly(RobotController rc, MapLocation target) throws GameActionException {
        Direction dir = rc.getLocation().directionTo(target);
        MapLocation endPoint = rc.getLocation().add(dir);
        if (rc.canMove(dir) && !endPoint.equals(lastLeftInBugNav) && rc.senseMapInfo(endPoint).getPaint().isAlly()) {
            lastLeftInBugNav = rc.getLocation();
            rc.move(dir);
            return true;
        } else {
            Direction rotating = dir;
            for (int i = maxRotations; --i >= 0;) {
                rotating = rotating.rotateRight();
                endPoint = rc.getLocation().add(rotating);
                if (endPoint.x < 0 || endPoint.x > rc.getMapWidth()-1) continue;
                if (endPoint.y < 0 || endPoint.y > rc.getMapHeight()-1) continue;
                if(rc.canMove(rotating) && rc.senseMapInfo(endPoint).getPaint().isAlly()) {
                    lastLeftInBugNav = rc.getLocation();
                    rc.move(rotating);
                    return true;
                }
            }
        }

        return false;
    }

    public static boolean bugNavMopperScaredyCat(RobotController rc, MapLocation target) throws GameActionException {
        // if already within attack distance
        // return true?
        if (rc.getLocation().distanceSquaredTo(target) < 2) {
            return true;
        }

        RobotInfo[] ris = rc.senseNearbyRobots(-1,  rc.getTeam().opponent());
        Direction dir = rc.getLocation().directionTo(target);
        boolean enemyTower = false;
        MapLocation endPoint = rc.getLocation().add(dir);
        for (RobotInfo ri : ris){
            if (ri.getType().isTowerType() && endPoint.distanceSquaredTo(ri.getLocation()) <= ri.getType().actionRadiusSquared){
                enemyTower = true;
                break;
            }
        }

        if (!enemyTower && rc.canMove(dir) && !endPoint.equals(lastLeftInBugNav) && rc.senseMapInfo(endPoint).getPaint().isAlly()) {
            lastLeftInBugNav = rc.getLocation();
            rc.move(dir);
            return true;
        } else {
            Direction rotating = dir;
            for (int i = maxRotations; --i >= 0;) {
                rotating = rotating.rotateRight();
                endPoint = rc.getLocation().add(rotating);
                enemyTower = false;
                for (RobotInfo ri : ris){
                    if (ri.getType().isTowerType() && endPoint.distanceSquaredTo(ri.getLocation()) <= ri.getType().actionRadiusSquared){
                        enemyTower = true;
                        break;
                    }
                }
                if(!enemyTower && rc.canMove(rotating) && rc.senseMapInfo(endPoint).getPaint().isAlly()) {
                    lastLeftInBugNav = rc.getLocation();
                    rc.move(rotating);
                    return true;
                }
            }
        }

        return false;
    }




}
