package gen_ocide;

import battlecode.common.MapLocation;

// stringbuilder-based hashset but it keeps count of how many times each key is added
public class FastList {
    public StringBuilder set;

    public FastList() {
        // large initcapacity cuz this is intended for long nav trajectories
        this.set = new StringBuilder(40);
    }
    public FastList(int initialCapacity) {
        this.set = new StringBuilder(initialCapacity);
    }

    public void addLocation(MapLocation tile) {
        _add(encodeTile(tile));
    }
    public boolean containsLocation(MapLocation tile) {
        return _contains(encodeTile(tile));
    }
    /**
     * @return true if the location was removed, false if it wasnt in the list
     */
    public boolean removeLocation(MapLocation tile) {
        return _remove(encodeTile(tile));
    }
    public MapLocation getLocationAtIndex(int index){
        return new MapLocation(set.charAt(index)>>6, set.charAt(index)&0b111111);
    }
    public MapLocation popLastLocation() {
        MapLocation last = getLocationAtIndex(set.length() - 1);
        set.deleteCharAt(set.length() - 1);
        return last;
    }
    public void clear() {
        this.set = new StringBuilder();
    }

    private void _add(char encoded) {
        String asStr = String.valueOf(encoded);
        set.append(asStr);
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
        return (char) ((tile.x << 6) | tile.y);
    }
}
