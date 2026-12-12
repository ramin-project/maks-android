package ir.ramin.maks.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import kotlin.random.Random
import org.junit.Test

class MessagePickerTest {
    @Test fun fullCycleWithoutRepeats() {
        var bag: String? = null
        var last = -1
        val seen = HashSet<Int>()
        repeat(10) {
            val r = MessagePicker.next(10, bag, last, Random(42))
            seen.add(r.index); bag = r.bag; last = r.index
        }
        assertEquals(10, seen.size)
    }

    @Test fun neverTwiceInARow() {
        var bag: String? = null
        var last = -1
        val rnd = Random(7)
        repeat(500) {
            val r = MessagePicker.next(5, bag, last, rnd)
            assertNotEquals(last, r.index)
            bag = r.bag; last = r.index
        }
    }

    @Test fun shrinkingListIsSafe() {
        val r = MessagePicker.next(3, "9,8,2", -1)
        assertEquals(2, r.index)
    }
}
