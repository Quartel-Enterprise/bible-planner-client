package com.quare.bibleplanner.windows.bridge.network

import java.security.KeyStore
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class WindowsCertificatesTest {
    private val originalAlgorithm = TrustManagerFactory.getDefaultAlgorithm()
    private val ownPem =
        """
        -----BEGIN CERTIFICATE-----
        MIIBcDCCARagAwIBAgIUfHjXNxn1UgIUKgqLRXWhc5GY7YkwCgYIKoZIzj0EAwIw
        HTEbMBkGA1UEAwwSQmlibGUgUGxhbm5lciB0ZXN0MCAXDTI3MDEwMjAwNTkxMVoY
        DzIxMjYxMjA5MDA1OTExWjAdMRswGQYDVQQDDBJCaWJsZSBQbGFubmVyIHRlc3Qw
        WTATBgcqhkjOPQIBBggqhkjOPQMBBwNCAAT5QExee1vTPkDZU1W8sV755vz131Rw
        ksLgFFKUNa6WJi6ASBPZQY84ADEGsrCUetEWK3yrbM7/nQGUOHoZdUnTozIwMDAd
        BgNVHQ4EFgQU+JucuDAjdPWnDINYdPyNZnQpV1MwDwYDVR0TAQH/BAUwAwEB/zAK
        BggqhkjOPQQDAgNIADBFAiEAyyyOUn5fxwfbP1lhotwycdnJStgvH9uNfngeTZc1
        3kICIE02QF1yO/lxjMtV4dhmUvkuxzEAul3n/GvytT10NYMm
        -----END CERTIFICATE-----
        """.trimIndent()

    @AfterTest
    fun tearDown() {
        Security.setProperty("ssl.TrustManagerFactory.algorithm", originalAlgorithm)
    }

    @Test
    fun `GIVEN a certificate Java does not have WHEN joining it THEN trusts it and the ones of Java once each`() {
        // Given
        val javaCertificates = TrustManagerFactory.getInstance("PKIX").apply { init(null as KeyStore?) }.getIssuers()
        val ownCertificate = CertificateFactory
            .getInstance("X.509")
            .generateCertificate(ownPem.byteInputStream())
        val keyStore = KeyStore.getInstance("PKCS12").apply {
            load(null, null)
            setCertificateEntry("own", ownCertificate)
            setCertificateEntry("java", javaCertificates.first())
        }

        // When
        val joined = joinWithJavaCertificates(keyStore)

        // Then
        val certificates = joined.aliases().toList().map(joined::getCertificate)
        assertEquals((javaCertificates + ownCertificate).toSet(), certificates.toSet())
        assertEquals(certificates.distinct().size, certificates.size)
    }

    @Test
    fun `GIVEN a new process WHEN trusting the certificates of Windows THEN every connection takes them by default`() {
        // Given
        Security.setProperty("ssl.TrustManagerFactory.algorithm", "PKIX")

        // When
        trustWindowsCertificates()

        // Then
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        assertIs<WindowsCertificatesProvider>(factory.provider)
    }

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
