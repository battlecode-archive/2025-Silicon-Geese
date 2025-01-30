package gen_o2c;

import battlecode.common.*;

public class Navigation {
    static MapLocation wanderTarget;
    static MapLocation spawnLocation;
    static MapLocation lastLeftInBugNav; // used to track last positions

    public static int xWallOppositeSpawnLocation;
    public static int xWallNearSpawnLocation;
    public static int yWallOppositeSpawnLocation;
    public static int yWallNearSpawnLocation;

    public static final int maxRotations = 3;

    static boolean rotateRight = true; // if I should rotate right or left
    static MapLocation lastObstacleFound = null; // latest obstacle I've found in my way
    static int minDistToTarget = 99999; // minimum distance I've been to the enemy while going around an obstacle
    static MapLocation prevTarget = null; // previous target
    static FastSet visited = new FastSet();
    static char[] last8LocVisited = new char[12];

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
        }
    }

    public static MapLocation fakeGaussianWander(RobotController rc) {
        float x0 = Global.rng.nextFloat(Global.FAKE_GAUSSIAN_WEIGHTS[0]);
        float x1 = Global.rng.nextFloat(Global.FAKE_GAUSSIAN_WEIGHTS[1]);
        float x2 = Global.rng.nextFloat(Global.FAKE_GAUSSIAN_WEIGHTS[2]);

        float y0 = Global.rng.nextFloat(Global.FAKE_GAUSSIAN_WEIGHTS[0]);
        float y1 = Global.rng.nextFloat(Global.FAKE_GAUSSIAN_WEIGHTS[1]);
        float y2 = Global.rng.nextFloat(Global.FAKE_GAUSSIAN_WEIGHTS[2]);

        // note: GUARANTEED to be in range [0, 1]
        float fakeGaussianX = (x0 + x1 + x2) / (Global.FAKE_GAUSSIAN_TOTAL_WEIGHT);
        float fakeGaussianY = (y0 + y1 + y2) / (Global.FAKE_GAUSSIAN_TOTAL_WEIGHT);

        return new MapLocation(
                Math.round(rc.getMapWidth() * fakeGaussianX),
                Math.round(rc.getMapHeight() * fakeGaussianY)
        );
    }

    public static MapLocation returnHusseinWander(RobotController rc, MapLocation target, int xDeviation, int yDeviation, boolean calculateConstant) {
        // the american government has prevented me from using gaussians so snad

        int x = Global.rng.nextInt(0, rc.getMapWidth());
        int y = Global.rng.nextInt(0, rc.getMapHeight());
        return new MapLocation(x, y);

        /*
        int constant = 1;

        if(calculateConstant){
            //epic formula
            constant = (int) (17.2 * Math.pow(2.71, -0.0016* Global.mapSize) + 1);
            if(constant > 10) constant = 10;
            if(constant < 1) constant = 1;
        }
        // the american government has prevented me from using gaussians so snad
        MapLocation curr = null;
        while (curr == null || curr.equals(rc.getLocation())) {
            int x = Global.rng.nextInt(target.x-xDeviation/(2*constant), target.x+xDeviation/(2*constant));
            int y = Global.rng.nextInt(target.y-yDeviation/(2*constant), target.y+yDeviation/(2*constant));
            curr = new MapLocation(x, y);
        }
        return curr;

         */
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

    public static MapLocation informedMirrorBiasedWander(RobotController rc) {
        MapLocation wander = mirrorBiasedWander(rc);

        // run one iteration of checking
        if (WanderNodes.isNearestNodeInactive(wander)) {
            System.out.println("[mirrorBiased] wander was BAD!! was: " + wander);
            wander = mirrorBiasedWander(rc);
            System.out.println("^^^ became: " + wander);
        }

        return wander;
    }

    public static MapLocation informedGaussianWander(RobotController rc) {
        MapLocation wander = fakeGaussianWander(rc);

        // run one iteration of checking
        if (WanderNodes.isNearestNodeInactive(wander)) {
            System.out.println("[gaussian] wander was BAD!! was: " + wander);
            wander = fakeGaussianWander(rc);
            System.out.println("^^^ became: " + wander);
        }

        return wander;
    }

    public static MapLocation informedHusseinWander(RobotController rc, MapLocation target, int xdev, int ydev, boolean calculateConstant) {
        MapLocation wander = returnHusseinWander(rc, target, xdev, ydev, calculateConstant);

        // run one iteration of checking
        if (WanderNodes.isNearestNodeInactive(wander)) {
            System.out.println("[hussein] wander was BAD!! was: " + wander);
            wander = returnHusseinWander(rc, target, xdev, ydev, calculateConstant); // gen again
            System.out.println("^^^ became: " + wander);
        }

        return wander;
    }

    static int distance(MapLocation A, MapLocation B) {
        return Math.max(Math.abs(A.x - B.x), Math.abs(A.y - B.y));
    }


    static boolean weightedBugNav(RobotController rc, MapLocation target, PathfindParams pathfindParams, boolean avoidTowers) throws GameActionException{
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
                        if (aheadTile.getPaint().isAlly() && aheadTile.isPassable()){ tileSparsityBuff = pathfindParams.tileSparsityBuff; }
                    }
                }

                thisCost += getTileTypeCost(newLocInfo, pathfindParams);
                thisCost -= tileSparsityBuff;
                thisCost += (12 - charInArray(last8LocVisited, encodeTile(newLoc))) * pathfindParams.repeatPositionCost; // notice this is a multiplication for repeated position cost - didn't feel like complicating with if statements or smth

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
