package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.InterProcessCoordinator
import androidx.datastore.core.ReadScope
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.WebLocalStorage
import kotlinx.browser.localStorage
import okio.Buffer
import okio.ByteString.Companion.toByteString
import okio.IOException

/*
 * Why: DataStore 1.3.0 encodes what it writes with a base64() of okio that, since okio 3.18, answers an empty text for
 * 4 KB or more: the browser lost every preference once they grew past it. Written here from an array, which okio
 * encodes whole, in the same format and under the same lock, so WebLocalStorage still reads it.
 */
internal class LocalStorage<T>(
    private val serializer: OkioSerializer<T>,
    private val name: String,
) : Storage<T> {
    private val delegate = WebLocalStorage(
        serializer = serializer,
        name = name,
    )

    override fun createConnection(): StorageConnection<T> {
        val connection = delegate.createConnection()
        val connectionCoordinator = connection.coordinator
        return object : StorageConnection<T> by connection {
            // Why: DataStore counts each write in an entry of its own, which a full storage refuses too.
            override val coordinator = object : InterProcessCoordinator by connectionCoordinator {
                override suspend fun incrementAndGetVersion(): Int = runWrite {
                    connectionCoordinator.incrementAndGetVersion()
                }
            }

            override suspend fun writeScope(block: suspend WriteScope<T>.() -> Unit) {
                connection.writeScope {
                    block(createWriteScope(this))
                }
            }
        }
    }

    // Why: a full storage throws a DOMException, no Kotlin Exception, which would pass every handler of a failed write.
    private inline fun <R> runWrite(write: () -> R): R = try {
        write()
    } catch (exception: Exception) {
        throw exception
    } catch (throwable: Throwable) {
        throw IOException("Could not write $name to the browser's storage", throwable)
    }

    private fun createWriteScope(scope: ReadScope<T>): WriteScope<T> = object : WriteScope<T>, ReadScope<T> by scope {
        override suspend fun writeData(value: T) {
            val buffer = Buffer()
            serializer.writeTo(
                t = value,
                sink = buffer,
            )
            runWrite { localStorage.setItem(name, buffer.readByteArray().toByteString().base64()) }
        }
    }
}
