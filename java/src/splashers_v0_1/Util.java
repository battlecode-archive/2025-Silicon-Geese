package splashers_v0_1;

import battlecode.common.*;

public class Util {


    // not working rn because patterns are different for each tower
    // so if there is a way that we can tell soldiers which tower is being built
    // then it could work otherwise

    // maybe somehow hash the location of ruin as an id to the tower it would become
    public static boolean getRuinPaintMarkNeeded(MapInfo toBePainted, MapInfo ruin) {
        MapLocation relativeLoc = new MapLocation(toBePainted.getMapLocation().x - ruin.getMapLocation().x, toBePainted.getMapLocation().y - ruin.getMapLocation().y);

        if (!toBePainted.getMapLocation().isWithinDistanceSquared(ruin.getMapLocation(), 8)){
            return false;
        }

        if (relativeLoc.x == relativeLoc.y) {
            return true;
        } else return relativeLoc.x == -relativeLoc.y;

    }

    public static boolean checkIfLastTileInPattern(MapInfo toBePainted, MapInfo ruin) {
        return angus_generation.Util.checkIfLastTileInPattern(toBePainted, ruin);
    }

    // its a function so that we can tune distribution later
    // rn wont contain tuning
    public static UnitType getTypeTowerToBuild() {
        double towerType = Parameters.rng.nextDouble();
        if (towerType < .4) return UnitType.LEVEL_ONE_PAINT_TOWER;
        else return UnitType.LEVEL_ONE_MONEY_TOWER;
    }

    public static TileType getType(RobotController rc, MapInfo mi) throws GameActionException {

        if (mi == null) return null;

        MapLocation ml = mi.getMapLocation();

        switch (mi.getPaint()) {
            case ALLY_PRIMARY: return TileType.ALLY_PRIMARY;
            case ALLY_SECONDARY: return TileType.ALLY_SECONDARY;
            case ENEMY_PRIMARY, ENEMY_SECONDARY: return TileType.ENEMY_COLOR;
            default: break;
        }

        // should be an unpaintable tile here
        if (mi.hasRuin()) {
            RobotInfo ri = rc.senseRobotAtLocation(ml);
            if (ri == null) {
                return TileType.RUIN;
            }

            // code reaches here -> must be a tower
            // sense nearby robots on our team.
            // if none of them are at `ml`, then we know its an enemy tower
            // vice versa for our towers
            RobotInfo[] nearbyAllyRobots = rc.senseNearbyRobots(20, rc.getTeam());
            for (RobotInfo r : nearbyAllyRobots) {
                if (r.getLocation().equals(ml)) {
                    return TileType.ALLY_TOWER;
                }
            }
            return TileType.ENEMY_TOWER;
        }

        // only other possible option
        return mi.isWall()? TileType.WALL : TileType.EMPTY;
    }

    /**
     * <h1>UNUSED NOW</h1>
     * Converts an index of a 9x9 square to an index of a sqrt(20) radius circle, both represented by arrays.
     * The circle-shaped array comes from the senseNearbyMapInfos method. This method basically gives the correct
     * index in the circle-shaped array if you pass in an index that would be in the 9x9 square circumscribing that circle.
     * Indicies start at the topleft: for the 9x9 square, topleft is 0, for the circle, its the first cell in the first "row"
     * @param squareCoord index in a perfect world (ranges 0->80 inclusive)
     * @return index corresponding to `squareCoord` actually in the circle (ranges 0->68, inclusive)
     */
    public static int squareIndexToCircularIndex(int squareCoord) {
        if (squareCoord < 0 || squareCoord > 80) {
            throw new IllegalArgumentException("squareCoord was not in range of a 9x9 square (0 -> 80 incl.): " + squareCoord);
        }

        if (2 <= squareCoord && squareCoord <= 6) {
            return squareCoord - 2;
        }
        if (10 <= squareCoord && squareCoord <= 16) {
            return squareCoord - 5;
        }
        if (18 <= squareCoord && squareCoord <= 62) {
            return squareCoord - 6;
        }
        if (64 <= squareCoord && squareCoord <= 70) {
            return squareCoord - 7;
        }
        if (74 <= squareCoord && squareCoord <= 78) {
            return squareCoord - 10;
        }

        throw new IllegalArgumentException("illegal squareCoord: not actually in the circle: " + squareCoord);
    }
}
