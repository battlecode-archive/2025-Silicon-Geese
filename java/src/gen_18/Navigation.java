package gen_18;

import battlecode.common.*;

public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;

    static MapLocation lastLeftInBugNav;

    static boolean shouldGuessRotation = true; // if I should guess which rotation is the best
    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation lastObstacleFound = null; // latest obstacle I've found in my way
    static int minDistToEnemy = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static MapLocation prevTarget = null; // previous target
    static FastSet visited = new FastSet();
    static char[] last8LocVisited = new char[8];


    public static void wander(RobotController rc) throws GameActionException {

        int halfSize = Math.max(rc.getMapHeight(), rc.getMapWidth()) / 2;
        int maxDistance = halfSize * halfSize;

        while (wanderTarget == null || rc.canSenseLocation(wanderTarget) || spawnLocation.distanceSquaredTo(wanderTarget) > maxDistance) {
            wanderTarget = new MapLocation(Global.rng.nextInt(rc.getMapWidth()), Global.rng.nextInt(rc.getMapHeight()));
        }
    }

    public static void biasedWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation) throws GameActionException {
        while (wanderTarget == null || wanderTarget.equals(rc.getLocation())) {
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



    static int distance(MapLocation A, MapLocation B) {
        return Math.max(Math.abs(A.x - B.x), Math.abs(A.y - B.y));
    }

    static int calcPaintPen(RobotController rc, MapInfo tile) throws GameActionException {
        PaintType paint = tile.getPaint();
        int mopperPen = rc.getType() == UnitType.MOPPER ? 2 : 1;
        //Yes, towers count towards the paint pen.
        int numBotsAdj = rc.senseNearbyRobots(tile.getMapLocation(), 2, rc.getTeam()).length;
        return switch (paint) { //pens should always be a negative number
            case ALLY_PRIMARY, ALLY_SECONDARY -> numBotsAdj * -1;
            case ENEMY_PRIMARY, ENEMY_SECONDARY -> (-2 * mopperPen) + (numBotsAdj * -2);
            default -> (-1 * mopperPen) - (numBotsAdj);
        };
    }

    static boolean weightedBugNav(RobotController rc, MapLocation target, boolean avoidTowers) throws GameActionException{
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
        shiftArrayAdd(encodeTile(myLoc), last8LocVisited);

        // Update data
        prevTarget = target;

        // If there's an obstacle I try to go around it [until I'm free] instead of
        // going to the target directly
        Direction dir = myLoc.directionTo(target); //bugNavWeightedDirection(rc, target, avoidTowers); bytecode issues :/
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
     *
     * @return idk tbh
     * @throws GameActionException idk
     *
     */
    static Direction bugNavWeightedDirection(RobotController rc, MapLocation target, boolean avoidTowers) throws GameActionException{
        MapLocation myLoc = rc.getLocation();

        Direction dir = myLoc.directionTo(target);

        double maxWeight = Integer.MIN_VALUE;
        Direction maxDir = dir; //direction that minimizes cost of moving there
        Direction tempDir = dir; //direction that looks around

        //for avoiding robots
        RobotInfo[] ris = rc.senseNearbyRobots(16,  rc.getTeam().opponent());



        //THIS part scans surrounding 8 tiles to find one with the lowest 'cost' (closest to target & highest weight)
        for(int j = 8; j-- > 0;){
            MapLocation newLocation = myLoc.add(tempDir);

            // ignore walls and tiles outside map
            if(!rc.onTheMap(newLocation)){
                tempDir = tempDir.rotateRight();
                continue;
            }



            double paintPen = calcPaintPen(rc, rc.senseMapInfo(newLocation));


            double towerWeight = 0;

            //For now, we assume that robots must avoid towers (e.g they are low on health and will die).
            if(avoidTowers) {
                for (RobotInfo ri : ris){
                    if (ri.getType().isTowerType() && ri.getType().actionRadiusSquared - newLocation.distanceSquaredTo(ri.getLocation()) > 0){
                        towerWeight = -999;
                        break;
                    }
                }
            }

            char tileEnc = encodeTile(newLocation);
            int visitPen = charInArray(last8LocVisited,tileEnc) ? -5 : 0;

            double weight = paintPen + towerWeight + visitPen;
            if(weight > maxWeight){
                maxWeight = weight;
                maxDir = tempDir;
            }

            tempDir = tempDir.rotateRight(); //rotate to scan
        }
        dir = maxDir;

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
    static void shiftArrayAdd(char loc, char[] arr){
        for (int i = arr.length-1; i-- >0;){
            arr[i+1] = arr[i];
            arr[i] = loc;
        }
    }
    static boolean charInArray(char[] arr, char target){
        for (int i = arr.length-1; i-- > 0;){
            if(arr[i] == target){
                return true;
            }
        }
        return false;
    }

    static char encodeTile(MapLocation tile) {
        int encoded = 0;
        encoded |= (tile.x << 6); // board size max 60
        encoded |= tile.y;

        return ((char) (encoded));
    }

}
