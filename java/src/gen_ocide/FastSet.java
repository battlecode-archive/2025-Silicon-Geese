package gen_ocide;

import battlecode.common.MapLocation;

public class FastSet {
    private StringBuilder set;

    public FastSet() {
        this.set = new StringBuilder();
    }
    public FastSet(int initialCapacity) {
        this.set = new StringBuilder(initialCapacity);
    }

    public boolean addLocation(MapLocation tile) {
        return _add(encodeTile(tile));
    }
    public boolean containsLocation(MapLocation tile) {
        return _contains(encodeTile(tile));
    }
    public boolean removeLocation(MapLocation tile) {
        return _remove(encodeTile(tile));
    }
    public MapLocation getLocationAtIndex(int index){
        return new MapLocation(set.charAt(index)>>6, set.charAt(index)&0b111111);
    }
    public MapLocation popLastLocation(MapLocation tile) {
        MapLocation last = getLocationAtIndex(set.length() - 1);
        set.deleteCharAt(set.length() - 1);
        return last;
    }


    public boolean addInt(int num) {
        return _add((char) num);
    }
    public boolean containsInt(int num) {
        return _contains((char) num);
    }
    public boolean removeInt(int num) {
        return _remove((char) num);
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
    private boolean _remove(char encoded) {
        int index = set.indexOf(String.valueOf(encoded));
        if (index < 0) return false;
        set.deleteCharAt(index);
        return true;
    }

    public char encodeTile(MapLocation tile) {
        int encoded = 0;
        encoded |= (tile.x << 6); // board size max 60
        encoded |= tile.y;

        return ((char) (encoded));
    }
}