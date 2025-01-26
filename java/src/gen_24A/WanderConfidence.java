package gen_24A;

/** Keeps track of how "confident" a unit is in their wanderTarget being promising.
 * The general idea is that randomly generated ones are unreliable and should be overruled
 * with any information we can get, but seeing a huge body of enemy paint is a very good indicator
 * that we are at a frontier or at least somewhere we should stay and work on converting. */
public enum WanderConfidence {
    NULL(-1),
    RANDOMLY_GENERATED(0), // low prio
    FROM_COMMS(1), // moderately trustworthy
    SAW_WITH_MY_OWN_EYES(2), // pretty good evidence
    ATTACK_EVAL_WAS_HIGH_HERE(3), // pretty good evidence v2
    DIVINE_CALLING(4); // just go here fk it we ball

    final int priorityLevel;

    WanderConfidence(int priorityLevel) {
        this.priorityLevel = priorityLevel;
    }

    public boolean strictlyLessThan(WanderConfidence other) {
        return this.priorityLevel < other.priorityLevel;
    }
    public boolean strictlyGreaterThan(WanderConfidence other) {
        return this.priorityLevel > other.priorityLevel;
    }
    public boolean lessOrEqualTo(WanderConfidence other) {
        return this.priorityLevel <= other.priorityLevel;
    }
    public boolean greaterOrEqualTo(WanderConfidence other) {
        return this.priorityLevel >= other.priorityLevel;
    }
}
