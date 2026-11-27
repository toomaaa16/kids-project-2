# PeerMarket

This version follows the KiDS exercise 9 structure: `app`, `cli`, `servent`, `servent.message` and a Chord-style state. It demonstrates a distributed PeerMarket with Chord-like neighbors, item listing/search, subscriptions, backup copies, heartbeat checks and Lamport-style mutual exclusion for buying.

## Compile

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

## Start

Start bootstrap first:

```powershell
java -cp out app.BootstrapServer 2000
```

Start servents in separate terminals:

```powershell
java -cp out app.ServentMain config/servent0.properties
java -cp out app.ServentMain config/servent1.properties
java -cp out app.ServentMain config/servent2.properties
```

## Commands

```text
list_item [item_id] [name] [quantity]
search [name]
subscribe [ip:port]
buy [item_id] [quantity]
info
pause [ms]
stop
```

Use `-` as item id if you want the servent to generate one.

`info` prints all known members and current Chord neighbors.

## Manual test

On servent 0:

```text
list_item p1 Phone 3
```

On servent 1:

```text
search Phone
buy p1 1
```

On servent 2:

```text
subscribe localhost:1100
```

Then on servent 0:

```text
list_item p2 Laptop 2
```

Servent 2 should print `[MARKET-NOTIFICATION]`.

## Failure test

Close one servent terminal without `stop`. After the weak timeout, neighbors should print `[SYS-WEAK-FAIL]`. After the strong timeout and confirmation, they should print `[SYS-STRONG-FAIL]`. If the failed servent owned an item that was backed up, the backup servent should print `[SYS-BACKUP-TAKEOVER]`.

## Scripted local tests

The project also has `input`, `output` and `error` folders:

- `input` contains ready-made command files for basic, double-buy and failure scenarios.
- `output` is used for redirected standard output.
- `error` is used for redirected error output.

See `RUN_TESTS.md` for exact commands.
