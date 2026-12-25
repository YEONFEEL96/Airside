package dev.badalab.airside

object MessageOrdering {
    /**
     * Returns the insertion index that keeps messages sorted by ascending [timestamp],
     * preserving arrival order when timestamps are equal (stable append for equal timestamps).
     */
    fun insertionIndex(existingTimestamps: List<Long>, newTimestamp: Long): Int {
        if (existingTimestamps.isEmpty() || newTimestamp >= existingTimestamps.last()) {
            return existingTimestamps.size
        }
        var idx = existingTimestamps.size
        while (idx > 0 && existingTimestamps[idx - 1] > newTimestamp) {
            idx--
        }
        return idx
    }
}
