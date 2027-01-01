package com.quare.bibleplanner.windows.bridge.network

import co.touchlab.kermit.Logger
import java.security.KeyStore
import java.security.Provider
import java.security.Security
import javax.net.ssl.ManagerFactoryParameters
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.TrustManagerFactorySpi
import javax.net.ssl.X509TrustManager

private const val ALGORITHM = "BiblePlannerWindows"

/*
 * Why: an antivirus or a company that reads HTTPS signs it with a certificate it installs in Windows, which every browser
 * then trusts and Java, with a list of its own, doesn't. The HTTP client takes the default factory. Java's own connections, as
 * Sentry's, give that factory Java's list, so their context is made with it here.
 */
@Suppress("ktlint:quare:named-arguments-required") // Why: a method of Java has no names to give.
internal fun trustWindowsCertificates() {
    Security.addProvider(WindowsCertificatesProvider())
    Security.setProperty("ssl.TrustManagerFactory.algorithm", ALGORITHM)
    SSLContext.setDefault(SSLContext.getInstance("TLS").apply { init(null, null, null) })
}

internal class WindowsCertificatesProvider : Provider("BiblePlanner", "1", "Java's certificates and Windows' own") {
    init {
        put("TrustManagerFactory.$ALGORITHM", JavaAndWindowsTrustManagerFactory::class.java.name)
    }
}

// Why: public, with no parameters, as Java makes it by its name.
class JavaAndWindowsTrustManagerFactory : TrustManagerFactorySpi() {
    private val factory: TrustManagerFactory = TrustManagerFactory.getInstance(JAVA_ALGORITHM)

    override fun engineInit(keyStore: KeyStore?) {
        factory.init(keyStore ?: createJoinedKeyStoreOrNull())
    }

    override fun engineInit(parameters: ManagerFactoryParameters?) {
        factory.init(parameters)
    }

    override fun engineGetTrustManagers(): Array<TrustManager> = factory.trustManagers

    // Why: null is Java's own list, which is what there is when Windows' can't be read.
    private fun createJoinedKeyStoreOrNull(): KeyStore? = runCatching {
        val java = TrustManagerFactory.getInstance(JAVA_ALGORITHM).apply { init(null as KeyStore?) }
        val windows = KeyStore.getInstance("Windows-ROOT").apply { load(null, null) }
        val joined = KeyStore.getInstance("PKCS12").apply { load(null, null) }
        val javaCertificates = java.trustManagers
            .filterIsInstance<X509TrustManager>()
            .flatMap { manager -> manager.acceptedIssuers.toList() }
        val windowsCertificates = windows
            .aliases()
            .toList()
            .mapNotNull(windows::getCertificate)
        (javaCertificates + windowsCertificates).distinct().forEachIndexed { index, certificate ->
            joined.setCertificateEntry("$index", certificate)
        }
        joined
    }.onFailure { throwable ->
        Logger.w(throwable) { "Windows' certificates weren't read" }
    }.getOrNull()

    private companion object {
        const val JAVA_ALGORITHM = "PKIX"
    }
}
