package generation_3;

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
        } else if (relativeLoc.x == -relativeLoc.y) {
            return true;
        } else {
            return false;
        }

    }

    public static boolean checkIfLastTileInPattern(MapInfo toBePainted, MapInfo ruin) {
        MapLocation relativeLoc = new MapLocation(toBePainted.getMapLocation().x - ruin.getMapLocation().x, toBePainted.getMapLocation().y - ruin.getMapLocation().y);
        return relativeLoc.x == 2 && relativeLoc.y == 2;
    }

    public static TileType getType(RobotController rc, MapInfo mi) throws GameActionException {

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
            RobotInfo[] nearbyAllyRobots = rc.senseNearbyRobots(20, rc.getTeam().opponent());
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

    public static boolean directionIsDiagonal(Direction dir) {
        return
                dir == Direction.NORTHWEST ||
                dir == Direction.NORTHEAST ||
                dir == Direction.SOUTHEAST ||
                dir == Direction.SOUTHWEST;
    }

    public static boolean directionIsCardinal(Direction dir) {
        return
                dir == Direction.WEST ||
                        dir == Direction.NORTH ||
                        dir == Direction.EAST ||
                        dir == Direction.SOUTH;
    }

    // its a function so that we can tune distribution later
    // rn wont contain tuning
    public static UnitType getTypeTowerToBuild() {
        int towerType = Parameters.rng.nextInt(2);
        if (towerType == 0) return UnitType.LEVEL_ONE_PAINT_TOWER;
        else return UnitType.LEVEL_ONE_MONEY_TOWER;
    }

}
