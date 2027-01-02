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
import kotlin.concurrent.thread

private const val ALGORITHM = "BiblePlannerWindows"
private const val JAVA_ALGORITHM = "PKIX"

/*
 * Why: an antivirus or a company that reads HTTPS signs it with a certificate it installs in Windows, which every browser
 * then trusts and Java, with a list of its own, doesn't. The HTTP client takes the default factory. Java's own connections, as
 * Sentry's, give that factory Java's list, so their context is made with it here.
 */
@Suppress("ktlint:quare:named-arguments-required") // Why: a method of Java has no names to give.
internal fun trustWindowsCertificates() {
    Security.addProvider(WindowsCertificatesProvider())
    Security.setProperty("ssl.TrustManagerFactory.algorithm", ALGORITHM)
    // Why: aside, since reading the certificates would hold the first screen, and nothing of Java's own connects before it.
    thread(isDaemon = true) {
        SSLContext.setDefault(SSLContext.getInstance("TLS").apply { init(null, null, null) })
    }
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
        factory.init(keyStore ?: JoinedKeyStore.keyStoreOrNull)
    }

    override fun engineInit(parameters: ManagerFactoryParameters?) {
        factory.init(parameters)
    }

    override fun engineGetTrustManagers(): Array<TrustManager> = factory.trustManagers
}

/*
 * Why: read once. The HTTP client makes a factory for each connection it opens, and reading Windows' certificates and
 * joining them with Java's each time would slow every one of them down.
 */
private object JoinedKeyStore {
    // Why: null is Java's own list, which is what there is when Windows' can't be read.
    val keyStoreOrNull: KeyStore? by lazy { createJoinedKeyStoreOrNull() }

    private fun createJoinedKeyStoreOrNull(): KeyStore? = runCatching {
        joinWithJavaCertificates(KeyStore.getInstance("Windows-ROOT").apply { load(null, null) })
    }.onFailure { throwable ->
        Logger.w(throwable) { "Windows' certificates weren't read" }
    }.getOrNull()
}

internal fun joinWithJavaCertificates(keyStore: KeyStore): KeyStore {
    val java = TrustManagerFactory.getInstance(JAVA_ALGORITHM).apply { init(null as KeyStore?) }
    val javaCertificates = java.trustManagers
        .filterIsInstance<X509TrustManager>()
        .flatMap { manager -> manager.acceptedIssuers.toList() }
    val otherCertificates = keyStore
        .aliases()
        .toList()
        .mapNotNull(keyStore::getCertificate)
    return KeyStore.getInstance("PKCS12").apply {
        load(null, null)
        (javaCertificates + otherCertificates).distinct().forEachIndexed { index, certificate ->
            setCertificateEntry("$index", certificate)
        }
    }
}
