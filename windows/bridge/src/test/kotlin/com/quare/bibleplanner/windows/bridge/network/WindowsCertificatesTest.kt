package com.quare.bibleplanner.windows.bridge.network

import java.security.KeyStore
import java.security.cert.Certificate
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import kotlin.test.Test
import kotlin.test.assertTrue

internal class WindowsCertificatesTest {
    @Test
    fun `GIVEN the certificates of Windows WHEN making the default trust THEN has the ones of Java too`() {
        // Given
        val javaFactory = TrustManagerFactory.getInstance("PKIX").apply { init(null as KeyStore?) }
        val factory = TrustManagerFactory.getInstance("BiblePlannerWindows", WindowsCertificatesProvider())

        // When
        factory.init(null as KeyStore?)

        // Then
        val trusted = factory.getIssuers()
        assertTrue(trusted.containsAll(javaFactory.getIssuers()))
        if (System.getProperty("os.name").startsWith("Windows")) assertTrue(trusted.containsAll(getWindowsIssuers()))
    }

    private fun getWindowsIssuers(): List<Certificate> = KeyStore
        .getInstance("Windows-ROOT")
        .apply { load(null, null) }
        .let { store -> store.aliases().toList().mapNotNull(store::getCertificate) }

    private fun TrustManagerFactory.getIssuers(): List<Certificate> = trustManagers
        .filterIsInstance<X509TrustManager>()
        .flatMap { manager -> manager.acceptedIssuers.toList() }
}
