package ir.ramin.maks.core

import kotlin.random.Random

/** Shuffled-bag picker: every message is shown once before any repeats, never twice in a row. */
object MessagePicker {
    data class Result(val index: Int, val bag: String)

    fun next(size: Int, bag: String?, last: Int, random: Random = Random.Default): Result {
        require(size > 0) { "size must be > 0" }
        var queue = bag.orEmpty().split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0 until size }
            .distinct()
            .toMutableList()
        if (queue.isEmpty()) {
            queue = (0 until size).shuffled(random).toMutableList()
            if (size > 1 && queue[0] == last) {
                val j = 1 + random.nextInt(size - 1)
                val t = queue[0]
                queue[0] = queue[j]
                queue[j] = t
            }
        }
        val idx = queue.removeAt(0)
        return Result(idx, queue.joinToString(","))
    }
}
