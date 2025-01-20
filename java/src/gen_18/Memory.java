package gen_18;

import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.RobotInfo;
import gen_17.Global;

import java.util.Arrays;

/** deals with stuff that bots remember (e.g. frontier location, where paint towers are at, etc. */
public class Memory {

    /** How many frontier locations a tower can remember b4 overwriting the oldest ones */
    public static final int TOWER_FRONTIER_MEMORY_CAPACITY = 12;

    /** split the map into chunks and continue updating what has been explored and what hasn't so that wander target is better
     * initialized in robot player bruther
     * */
    public static FastSet toExplore;


    /** stores the current "message" (SNAPSHOT) that HASN'T BEEN SENT OUT YET,
     * but we will once we can, or until it gets replaced by one we deem better. */
    public static FrontierSnapshot currentStoredSnapshot;

    /** cached PERSONAL EVAL (.getEvalForSelf) of `currentStoredSnapshot` */
    public static int currentSnapshotEval = Integer.MIN_VALUE;

    /** contains the snapshot that this robot is currently responding to. null if not responding to any */
    public static FrontierSnapshot currentDuty;

    /** If another message is received while we are fulfilling the current duty,
     * but the new duty has higher eval,* then we respond to the new one instead. */
    public static int currentDutyEval = Integer.MIN_VALUE;

    /** Stores the last round on which construct frontier snapshot function returned a
     * good snapshot (doesnt count if it returned 0, which is when there was nothing useful
     * nearby to take a snapshot of). */
    public static int lastRoundOnWhichFrontierSnapshotTaken = 0;

    static MapLocation nearbyRefillTowerLocation;
    static MapLocation fallbackPaintRefillTowerLocation;

    // need not be synced all the time!
    static RobotInfo nearbyRefillTower;
    static RobotInfo fallbackPaintRefillTower;

    /** for towers only (maybe have robots memorize this stuff too eventually)
     * <br>
     * Stores an array of locations that are "active", so either frontiers, or empty/help-needed locations
     */
    public static MapLocation[] activeLocations = new MapLocation[TOWER_FRONTIER_MEMORY_CAPACITY];

    /** each index of this is the round# on which the corresponding MapLocation in <code>activeLocations</code>
     * was marked by some robot as a frontier (e.g. a splasher retreating)
     */
    public static int[] activeLocationCreationRoundNums = new int[TOWER_FRONTIER_MEMORY_CAPACITY];

    /** the index at which the next entry to <code>activeLocations</code> will get placed. Should ALWAYS be in
     * the range <code>[0, Memory.TOWER_FRONTIER_MEMORY_CAPACITY]</code> or else badddddd */
    public static int activeLocationsPointer = 0;

    /** index of "last" null in <code>activeLocations</code>. For use in the random sampler.
     * Technically, last refers to the last null in the CONSECUTIVE NULL CHAIN. activeLocations'
     * nulls will ALWAYS be consecutive (wrapping allowed), this stores the last index in that consecutive chain.
     * <br>
     * <b>NOTE!!!</b> this MIGHT NOT BE FULLY UPDATED: this only updates on purges (since thats how more nulls get added)
     * */
    public static int lastNullInActiveLocations = activeLocations.length - 1;

    /** call this upon finding something to do.
     * This function just sets `currentlyRespondingTo` to null. */
    public static void abandonCurrentDuty() {
        currentDuty = null;
        currentDutyEval = Integer.MIN_VALUE;
    }

    /** Adds the pair to <code>activeLocations</code>. Also handles pointer increment stuff */
    public static void addLocationAndAgeToTowerMemory(MapLocation loc, int birthRound) {
        System.out.println("adding to activeLocs mem!!!! @" + activeLocationsPointer);
        activeLocations[activeLocationsPointer] = loc;
        activeLocationCreationRoundNums[activeLocationsPointer] = birthRound;
        incrementActiveLocationsPtr();
    }

    /** scans thru <code>activeLocations</code> and removes every entry
     * w/ age > frontierReport.rounds_till_expiration or something */
    public static int purgeOutdatedActiveLocations(int currRound) {
        int totalPurged = 0; // only for telemetry purposes, REMOVE IF LOW ON BYTECODE

        // start at the curr pointer, since its guaranteed to be
        // the oldest item
        int i = activeLocationsPointer;
        do {
            int age = currRound - activeLocationCreationRoundNums[i];
            if (age > gen_17.FrontierSnapshot.ROUNDS_TILL_EXPIRATION && activeLocations[i] != null) {
                activeLocations[i] = null;
                lastNullInActiveLocations = i;
                totalPurged++;
            }
            i = (i + 1) % gen_17.Memory.TOWER_FRONTIER_MEMORY_CAPACITY;
        }
        while (i != activeLocationsPointer); // while not looped all the way back ground

        // NOTE
        // we dont even need to update the pointer!
        // cuz it was already pointing to the oldest one.
        // this func should have removed a consecutive chain of outdated msgs, making the
        // curr pointer guaranteed to be pointing to either an empty cell, or the oldest memory still.

        return totalPurged;
    }
    public static void incrementActiveLocationsPtr() {
        activeLocationsPointer = (activeLocationsPointer + 1) % gen_17.Memory.TOWER_FRONTIER_MEMORY_CAPACITY;
    }
    /** returns a random nonNull element from getRandomActiveLocation (unless there are none) */
    public static MapLocation getRandomActiveLocation() {

        int startIdx = (lastNullInActiveLocations + 1) % activeLocations.length;

        int randomNonnullIndex = Global.rng.nextInt(startIdx, activeLocationsPointer + (startIdx >= activeLocationsPointer? activeLocations.length : 0));
        int moddedIndex = randomNonnullIndex % activeLocations.length;

        // checking
        System.out.println("activeLocs: " + Arrays.toString(activeLocations) + " last/start/end/final: " + lastNullInActiveLocations + "/" + startIdx + "/" + (activeLocationsPointer + (startIdx >= activeLocationsPointer? activeLocations.length : 0)) + "/" + moddedIndex);

        return activeLocations[moddedIndex];
    }

    /**
     * Construct a Snapshot using lastCachedSurroundings detailing information.
     * <br>
     * MAKE SURE cachedSurroundings has been updated (if u want); this func does not check/do anything if its outdated
     * <br>
     * @return true if the curr snapshot was replaced w/ a better one, false if curr one stays
     */
    public static boolean updateFrontierSnapshotIfBetter(RobotController rc, MapLocation intendedRetreatTowerLoc) throws GameActionException {

        int msg = FrontierSnapshot.generate(rc, intendedRetreatTowerLoc);

        if (MessageType.decodeMessageType(msg) == MessageType.NULL_MESSAGE) {
            return false;
        }

        FrontierSnapshot newSnapshot = new FrontierSnapshot(msg, rc.getRoundNum());
        int newSnapshotEval = newSnapshot.getEvalForSelf(rc);

        if (newSnapshotEval > currentSnapshotEval) {
            // replace
            currentStoredSnapshot = newSnapshot;
            currentSnapshotEval = newSnapshotEval;
            lastRoundOnWhichFrontierSnapshotTaken = rc.getRoundNum();
            return true;
        }
        return false;
    }
}