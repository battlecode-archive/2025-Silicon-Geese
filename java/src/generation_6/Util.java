package generation_6;

import battlecode.common.MapInfo;
import battlecode.common.MapLocation;
import battlecode.common.UnitType;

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

    // its a function so that we can tune distribution later
    // rn wont contain tuning
    public static UnitType getTypeTowerToBuild() {
        double towerType = Parameters.rng.nextDouble();
        if (towerType < .4) return UnitType.LEVEL_ONE_PAINT_TOWER;
        else return UnitType.LEVEL_ONE_MONEY_TOWER;
    }

}
