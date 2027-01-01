// Adapted from https://github.com/danysantiago/room-web-demo (Apache-2.0), the reference worker for
// androidx.sqlite's WebWorkerSQLiteDriver: runs SQLite WASM in a Web Worker and stores the database in OPFS
// through the opfs-sahpool VFS, which is much faster than the default OPFS VFS and needs no COOP/COEP headers.
import sqlite3InitModule from '@sqlite.org/sqlite-wasm';

let sqlite3 = null;
let sahPool = null;

// Maps to track of active database connections and prepared statements by their unique IDs.
const databases = new Map(); // stores databaseId -> SQLiteDbObject
const statements = new Map(); // stores statementId -> SQLiteStatementObject

// Counters to generate unique IDs for new database connections and statements.
let nextDatabaseId = 0;
let nextStatementId = 0;

function openRequest(id, requestData) {
    try {
        if (!sahPool) {
            throw new Error('the database could not be set up in this browser');
        }
        const newDatabaseId = nextDatabaseId++;
        const newDatabase = new sahPool.OpfsSAHPoolDb(toPoolPath(requestData.fileName));
        databases.set(newDatabaseId, newDatabase);
        postMessage({'id': id, data: {'databaseId': newDatabaseId}});
    } catch (error) {
        postMessage({'id': id, error: error.message});
    }
}

function prepareRequest(id, requestData) {
    try {
        const newStatementId = nextStatementId++;
        const resultData = {
            'statementId': newStatementId,
            'parameterCount': 0,
            'columnNames': []
        };
        const database = databases.get(requestData.databaseId);
        if (!database) {
            postMessage({'id': id, error: "Invalid database ID: " + requestData.databaseId});
            return;
        }
        const statement = database.prepare(requestData.sql);
        statements.set(newStatementId, statement);
        resultData.parameterCount = sqlite3.capi.sqlite3_bind_parameter_count(statement);
        for (let i = 0; i < statement.columnCount; i++) {
            resultData.columnNames.push(sqlite3.capi.sqlite3_column_name(statement, i));
        }
        postMessage({'id': id, data: resultData});
    } catch (error) {
        postMessage({'id': id, error: error.message});
    }
}

function stepRequest(id, requestData) {
    const statement = statements.get(requestData.statementId);
    if (!statement) {
        postMessage({'id': id, error: "Invalid statement ID: " + requestData.statementId});
        return;
    }
    try {
        const resultData = {
            'rows': [],
            'columnTypes': []
        };
        statement.reset()
        statement.clearBindings()
        for (let i = 0; i < requestData.bindings.length; i++) {
            statement.bind(i + 1, requestData.bindings[i]);
        }
        while (statement.step()) {
            if (!resultData.columnTypes.length) {
                for (let i = 0; i < statement.columnCount; i++) {
                    resultData.columnTypes.push(sqlite3.capi.sqlite3_column_type(statement, i));
                }
            }
            resultData.rows.push(statement.get([]));
        }
        postMessage({'id': id, data: resultData});
    } catch (error) {
        postMessage({'id': id, error: error.message});
    }
}

function closeRequest(id, requestData) {
    if (requestData.statementId) {
        const statement = statements.get(requestData.statementId);
        if (!statement) {
            postMessage({'id': id, error: "Invalid statement ID: " + requestData.statementId});
            return;
        }
        try {
            statement.finalize();
            statements.delete(requestData.statementId);
        } catch (error) {
            postMessage({'id': id, error: error.message});
        }
    }

    if (requestData.databaseId) {
        const database = databases.get(requestData.databaseId);
        if (!database) {
            postMessage({'id': id, error: "Invalid database ID: " + requestData.databaseId});
            return;
        }
        try {
            database.close();
            databases.delete(requestData.databaseId);
        } catch (error) {
            postMessage({'id': id, error: error.message});
        }
    }
}

// A map that links command names (strings) to their respective handler functions.
const commandMap = {
    'open': openRequest,
    'prepare': prepareRequest,
    'step': stepRequest,
    'close': closeRequest,
};

function handleMessage(e) {
    const requestMsg = e.data;
    if (!Object.hasOwn(requestMsg, 'data') && requestMsg.data == null) {
        postMessage(
            {'id': requestMsg.id, 'error': "Invalid request, missing 'data'."}
        );
        return;
    }
    if (!Object.hasOwn(requestMsg.data, 'cmd') && requestMsg.data.cmd == null) {
        postMessage(
            {'id': requestMsg.id, 'error': "Invalid request, missing 'cmd'."}
        );
        return;
    }
    const command = requestMsg.data.cmd;
    const requestHandler = commandMap[command];
    if (requestHandler) {
        requestHandler(requestMsg.id, requestMsg.data);
    } else {
        postMessage(
            {'id': requestMsg.id, 'error': "Invalid request, unknown command: '" + command + "'."}
        );
    }
}

const messageQueue = [];
onmessage = (e) => {
    if (!sqlite3) {
        messageQueue.push(e);
    } else {
        handleMessage(e);
    }
};

function toPoolPath(fileName) {
    return fileName.startsWith('/') ? fileName : '/' + fileName;
}

// The SAH pool holds exclusive OPFS handles, so only one page can have it at a time. The page this one replaced
// (the one that left for the sign-in provider, or the tab this one took the app over from) may still be letting go of
// it, so the pool is waited for before it is installed: a failed install deletes the pool's folder, database included,
// if the other page lets go meanwhile. There is no other storage to fall back to: a second database would diverge.
const POOL_NAME = 'bibleplanner-sahpool';
const POOL_RETRY_MS = 50;

// Resolves with the lock's release. Unreleased, the lock is held until the worker dies, which wakes the next page
// waiting for it.
function holdPoolLock() {
    return new Promise((resolve, reject) => {
        navigator.locks
            .request(POOL_NAME, () => new Promise(release => resolve(release)))
            .catch(reject);
    });
}

// Opening every file of the pool and closing it again tells whether another page still holds them.
async function isPoolFree() {
    const handles = [];
    try {
        const root = await navigator.storage.getDirectory();
        const pool = await root.getDirectoryHandle('.' + POOL_NAME);
        const files = await pool.getDirectoryHandle('.opaque');
        for await (const [, file] of files) {
            handles.push(await file.createSyncAccessHandle());
        }
        return true;
    } catch (error) {
        // Chrome names a held file NoModificationAllowedError and WebKit InvalidStateError. Anything else (no
        // pool yet, no OPFS) is for the install to report.
        return !['NoModificationAllowedError', 'InvalidStateError'].includes(error.name);
    } finally {
        handles.forEach(handle => handle.close());
    }
}

// Only the page that installs the pool keeps the lock: one that fails must not keep the next ones waiting.
async function installPool(instance) {
    const releaseLock = navigator.locks ? await holdPoolLock() : () => {};
    try {
        while (!(await isPoolFree())) {
            await new Promise(resolve => setTimeout(resolve, POOL_RETRY_MS));
        }
        return await instance.installOpfsSAHPoolVfs({ name: POOL_NAME });
    } catch (error) {
        releaseLock();
        throw error;
    }
}

// sqlite3 is only published once the pool is installed (or can't be), so no request is handled before it.
sqlite3InitModule().then(async instance => {
    try {
        sahPool = await installPool(instance);
    } catch (error) {
        console.warn('opfs-sahpool unavailable: ' + error.message);
    }
    sqlite3 = instance;
    while (messageQueue.length > 0) {
        handleMessage(messageQueue.shift());
    }
});
