package com.seekerpulse.app

import com.seekerpulse.app.util.Base58
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Base58Test {

    @Test
    fun `encode and decode roundtrip preserves bytes and leading zeros`() {
        val original = byteArrayOf(0, 0, 1, 42, -12, 99, 127, 0, 15)
        val encoded = Base58.encode(original)
        assertTrue(encoded.startsWith("11"))
        val decoded = Base58.decode(encoded)
        assertArrayEquals(original, decoded)
    }

    @Test
    fun `validates canonical solana 32-byte mint addresses`() {
        val jupMint = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN"
        val bonkMint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
        assertTrue(Base58.isValidSolanaAddress(jupMint))
        assertTrue(Base58.isValidSolanaAddress(bonkMint))
        assertEquals(32, Base58.decode(jupMint).size)

        assertFalse(Base58.isValidSolanaAddress("not_a_valid_0OIl_address"))
        assertFalse(Base58.isValidSolanaAddress("12345"))
    }
}
