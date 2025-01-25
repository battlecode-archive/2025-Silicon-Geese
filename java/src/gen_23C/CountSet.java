package gen_23C;

import battlecode.common.Clock;
import battlecode.common.MapLocation;

// stringbuilder-based hashset but it keeps count of how many times each key is added
public class CountSet {
    public StringBuilder set;
    public StringBuilder counts;

    public CountSet() {
        // large initcapacity cuz this is intended for long nav trajectories
        this.set = new StringBuilder(40);
        this.counts = new StringBuilder(40);
    }
    public CountSet(int initialCapacity) {
        this.set = new StringBuilder(initialCapacity);
        this.counts = new StringBuilder(initialCapacity);
    }

    public int addLocation(MapLocation tile) {
        int prevBytecode = Clock.getBytecodeNum();
        int ret = _add(encodeTile(tile));
        // System.out.println("COUNTSET ADD: " + (Clock.getBytecodeNum() - prevBytecode));
        return ret;
    }
    public boolean containsLocation(MapLocation tile) {
        return _contains(encodeTile(tile));
    }
    public int getCountOfLocation(MapLocation tile) {
        return _getCount(encodeTile(tile));
    }
    public void setCountOfLocation(MapLocation tile, int count) {
        _setCount(encodeTile(tile), count);
    }
    public int removeLocation(MapLocation tile) {
        return _remove(encodeTile(tile));
    }
    public void clear() {
        this.set = new StringBuilder();
        this.counts = new StringBuilder();
    }

    private int _add(char encoded) {
        String asStr = String.valueOf(encoded);

        int index = set.indexOf(asStr);
        if (index == -1) { // NEW
            set.append(asStr);
            counts.append((char) 1);
            return 1;
        } else { // already in here, add 1 to count
            int prevCount = counts.charAt(index);
            counts.replace(index, index+1, String.valueOf((char) (prevCount + 1)));
            return prevCount + 1;
        }
    }
    private boolean _contains(char encoded) {
        return set.indexOf(String.valueOf(encoded)) != -1;
    }
    private int _getCount(char encoded) {
        int index = set.indexOf(String.valueOf(encoded));
        if (index == -1) return 0;
        return counts.charAt(index);
    }
    private void _setCount(char encoded, int count) {
        int index = set.indexOf(String.valueOf(encoded));
        if (index == -1) {
            MapLocation faultyLoc = decodeTile(encoded);
            throw new RuntimeException("setCount on nonexistent key (tried setting " + faultyLoc + ")");
        }
        counts.replace(index, index+1, String.valueOf((char) count));
    }
    private int _remove(char encoded) {
        // remove completely and return old count
        int index = set.indexOf(String.valueOf(encoded));
        if (index == -1) return 0;

        int count = counts.charAt(index);
        set.deleteCharAt(index);
        counts.deleteCharAt(index);
        return count;
    }

    public char encodeTile(MapLocation tile) {
        return (char) ((tile.x << 6) | tile.y);
    }

    public MapLocation decodeTile(char encoded) {
        return new MapLocation(encoded >> 6, encoded & 0b111111);
    }
}
