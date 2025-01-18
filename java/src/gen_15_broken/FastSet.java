package gen_15_broken;

import battlecode.common.MapLocation;

public class FastSet {
    private StringBuilder set = new StringBuilder();

    public boolean addLocation(MapLocation tile) {
        return _add(encodeTile(tile));
    }
    public boolean containsLocation(MapLocation tile) {
        return _contains(encodeTile(tile));
    }

    public boolean addInt(int num) {
        String asStr = String.valueOf((char) num);
        if (set.indexOf(asStr) == -1) {
            set.append(asStr);
            return true;
        }
        return false;
    }
    public boolean containsInt(int num) {
        return set.indexOf(String.valueOf((char) num)) != -1;
    }

    public void clear() {
        this.set = new StringBuilder();
    }

    private boolean _add(char encoded) {
        String asStr = String.valueOf(encoded);
        if (set.indexOf(asStr) == -1) {
            set.append(asStr);
            return true;
        }
        return false;
    }
    private boolean _contains(char encoded) {
        return set.indexOf(String.valueOf(encoded)) != -1;
    }

    public char encodeTile(MapLocation tile) {
        int encoded = 0;
        encoded |= (tile.x << 6); // board size max 60
        encoded |= (tile.y);

        return ((char) (encoded));
    }
}