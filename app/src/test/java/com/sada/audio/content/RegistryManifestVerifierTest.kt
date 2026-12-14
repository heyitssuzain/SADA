package com.sada.audio.content

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64

class RegistryManifestVerifierTest {

    private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.public.encoded)

    private fun sign(bytes: ByteArray): String {
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(keyPair.private)
        signature.update(bytes)
        return Base64.getEncoder().encodeToString(signature.sign())
    }

    @Test
    fun `a correctly signed manifest verifies`() {
        val payload = """{"schemaVersion":1,"catalogVersion":2,"entries":[]}""".toByteArray()
        assertTrue(RegistryManifestVerifier.verify(payload, sign(payload), publicKeyBase64))
    }

    @Test
    fun `tampering with one byte invalidates the manifest`() {
        val payload = """{"schemaVersion":1,"catalogVersion":2,"entries":[]}""".toByteArray()
        val signature = sign(payload)
        val tampered = payload.copyOf().also { it[it.lastIndex] = '1'.code.toByte() }
        assertFalse(RegistryManifestVerifier.verify(tampered, signature, publicKeyBase64))
    }

    @Test
    fun `a bad signature is rejected`() {
        val payload = "{}".toByteArray()
        assertFalse(
            RegistryManifestVerifier.verify(
                payload,
                Base64.getEncoder().encodeToString(ByteArray(256)),
                publicKeyBase64
            )
        )
    }

    @Test
    fun `an invalid public key fails closed`() {
        val payload = "{}".toByteArray()
        assertFalse(RegistryManifestVerifier.verify(payload, sign(payload), "not-a-key"))
    }
}
