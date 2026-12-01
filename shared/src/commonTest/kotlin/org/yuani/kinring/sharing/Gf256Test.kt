package org.yuani.kinring.sharing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class Gf256Test {
    @Test
    fun multiplicationMatchesFips197Examples() {
        // FIPS-197, section 4.2: {57} x {83} = {c1} and {57} x {13} = {fe}.
        assertEquals(0xC1, Gf256.mul(0x57, 0x83))
        assertEquals(0xFE, Gf256.mul(0x57, 0x13))
    }

    @Test
    fun inverseMatchesKnownAesValue() {
        // {53} and {ca} are inverses in the AES field.
        assertEquals(0xCA, Gf256.inv(0x53))
        assertEquals(0x53, Gf256.inv(0xCA))
    }

    @Test
    fun everyNonZeroElementTimesItsInverseIsOne() {
        for (a in 1..255) {
            assertEquals(1, Gf256.mul(a, Gf256.inv(a)), "a = $a")
        }
    }

    @Test
    fun zeroHasNoInverse() {
        assertFailsWith<IllegalArgumentException> { Gf256.inv(0) }
    }

    @Test
    fun multiplicationHasIdentityAndZero() {
        for (a in 0..255) {
            assertEquals(a, Gf256.mul(a, 1))
            assertEquals(0, Gf256.mul(a, 0))
        }
    }

    @Test
    fun multiplicationIsCommutativeAndStaysInField() {
        for (a in 0..255) {
            for (b in a..255) {
                val product = Gf256.mul(a, b)
                assertEquals(product, Gf256.mul(b, a), "a = $a, b = $b")
                assertEquals(product, product and 0xFF)
            }
        }
    }

    @Test
    fun multiplicationDistributesOverAddition() {
        for (a in 0..255 step 7) {
            for (b in 0..255 step 5) {
                for (c in 0..255 step 3) {
                    assertEquals(
                        Gf256.mul(a, Gf256.add(b, c)),
                        Gf256.add(Gf256.mul(a, b), Gf256.mul(a, c)),
                    )
                }
            }
        }
    }

    @Test
    fun divisionUndoesMultiplication() {
        for (a in 0..255) {
            for (b in 1..255) {
                assertEquals(a, Gf256.div(Gf256.mul(a, b), b), "a = $a, b = $b")
            }
        }
    }
}
