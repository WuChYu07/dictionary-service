# Dictionary Service — Multithreaded Client/Server (Java Sockets)

A university distributed systems project.

A concurrent dictionary lookup/edit system built on raw TCP sockets. Multiple
clients connect to a single server and issue SEARCH / ADD / REMOVE / UPDATE /
ADDMEANING commands over a simple line-based text protocol. Each client
connection is handled on its own thread, and shared access to the in-memory
dictionary is coordinated with a `ReentrantReadWriteLock` so concurrent reads
don't block each other while writes stay exclusive.

## Architecture

- **`ServerGUI`** — Swing dashboard that starts/stops the `ServerSocket`,
  shows active connection count, and streams a live log of every operation
  each worker thread performs (lock acquisition, timing, results).
- **`ClientHandler`** — one instance per connected client, running on its own
  thread. Parses the wire protocol and dispatches to `DictionaryManager`.
- **`DictionaryManager`** — owns the dictionary data and the
  `ReentrantReadWriteLock`. Reads (`SEARCH`) take the read lock so they can
  run concurrently; writes (`ADD`/`REMOVE`/`UPDATE`/`ADDMEANING`) take the
  write lock and persist the dictionary back to disk after every change.
- **`DictionaryClientGUI`** — Swing client for connecting to the server and
  issuing operations without hand-typing the protocol.

## Wire protocol

Plain text over a socket, one command per line, fields separated by `:`:

```
SEARCH:<word>:<simulatedDelayMs>
ADD:<word>:<meaning1>|<meaning2>:<simulatedDelayMs>
REMOVE:<word>:<simulatedDelayMs>
UPDATE:<word>:<existingMeaning>:<newMeaning>:<simulatedDelayMs>
ADDMEANING:<word>:<newMeaning>:<simulatedDelayMs>
```

The artificial delay parameter was used to test and demonstrate concurrent
access behaviour (interleaving reads/writes from multiple clients).

## Data format

`data/dict.txt` — one entry per line: `word:meaning1|meaning2|...`. Because `:`
and `|` are separators, they cannot appear inside a word or a meaning.

## Run

```bash
javac -d out src/*.java
java -cp out ServerGUI 5000 data/dict.txt           # then click "Start Server"
java -cp out DictionaryClientGUI localhost 5000 0   # in a second terminal
```

The client's last argument is the sleep duration used for the simulated delay.
