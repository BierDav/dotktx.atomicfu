# dotktx.atomicfu — kotlinx-atomicfu for the CLR

A port of [kotlinx-atomicfu](https://github.com/Kotlin/kotlinx-atomicfu)'s runtime library to the
**kotlin/clr** toolchain (`~/labo/kotlin.net`, Kotlin 2.4.0 → CIL), built as a real **Kotlin
Multiplatform** library (`expect`/`actual`) via the **`DotKt.Sdk.Mpp`** SDK. Produces a single
assembly: **`dist/dotktx.atomicfu.dll`** (dll only — no klib).

## Why a runtime port (no compiler plugin)

On the JVM, atomicfu relies on a **compiler plugin** that rewrites boxed `atomic()` wrappers into
raw fields + `VarHandle`. kotlin/clr has no such plugin, so — exactly like atomicfu's own
**Kotlin/Native** source set — this is a *runtime* library: real `AtomicRef/Int/Long/Boolean`
wrapper classes. Each delegates to the CLR stdlib's `kotlin.concurrent.atomics.*` types, which are
already bound to `System.Threading.Interlocked` (lock-free Int/Long) / `System.Threading.Monitor`
(Boolean/Reference). No compiler special-casing — a plain *build-and-actualize over the stdlib*.

## MPP structure — one compilation, `expect` + `actual`, one dll

DotKt is single-target (CLR only), so MPP here is *one* compilation holding two source kinds:

- `src/common/**` — the platform-agnostic `expect` declarations + the concrete inline RMW helpers,
  atomic arrays, and `TraceBase`/`TraceFormat` (tagged as the common set via `-Xcommon-sources`).
- `src/clr/**` — the CLR `actual`s (the wrapper bodies, Monitor locks, `SemaphoreSlim` parking).

`DotKt.Sdk.Mpp` sets `DotKtMultiplatform=true`, which globs `common/**/*.kt` into the common
fragment; one `kotc` pass emits one fully-actualized dll. See
`~/labo/kotlin.net/docs/design-ktproj-mpp.md`.

## What's included (full parity + parking)

| Area | Types / functions | Backed by |
|------|-------------------|-----------|
| Atomics | `atomic(...)`, `AtomicRef<T>`, `AtomicInt`, `AtomicLong`, `AtomicBoolean` | `kotlin.concurrent.atomics.*` (Interlocked / Monitor) |
| RMW helpers | `loop`, `update`, `getAndUpdate`, `updateAndGet` (inline, common) | over `value`/`compareAndSet` |
| Arrays (deprecated) | `AtomicIntArray`, `AtomicLongArray`, `AtomicBooleanArray`, `AtomicArray<T>`, `atomicArrayOfNulls` | arrays of atomics |
| Trace | `TraceBase`/`None`, `TraceFormat`, `Trace()`, `named()`, `traceFormatDefault` | no-op (mirrors Native) |
| Locks | `SynchronizedObject`, `synchronized`, `ReentrantLock`, `reentrantLock`, `withLock` | `System.Threading.Monitor` |
| Mutex | `SynchronousMutex` + `withLock` | ported `NativeMutex` over `ParkingSupport` |
| Parking | `ParkingSupport`, `ParkingHandle`, `@ExperimentalThreadBlockingApi` | per-thread `System.Threading.SemaphoreSlim(0,1)` + `ThreadLocal` |

## Layout

```
global.json                            pins DotKt.Sdk.Mpp + DotKt.Sdk to 0.9.5 (msbuild-sdks)
NuGet.config                           local package feed (~/labo/kotlin.net/build/nuget-feed)
src/
  dotktx.atomicfu.ktproj               Sdk="DotKt.Sdk.Mpp", OutputType=Library → dotktx.atomicfu.dll
  common/kotlinx/atomicfu/             expect + platform-agnostic helpers/arrays/Trace
    AtomicFUCommon.kt  TraceCommon.kt  TraceFormat.kt        (dot-free names on purpose — see findings)
    locks/SynchronizedCommon.kt  locks/SynchronousMutex.kt  locks/ParkingSupportCommon.kt
  clr/kotlinx/atomicfu/                CLR actuals
    AtomicFU.kt  Trace.kt
    locks/Synchronized.kt  locks/SynchronousMutex.kt  locks/ParkingSupport.kt  locks/NativeMutex.kt
build.sh                               dotnet build (SDK) → dist/dotktx.atomicfu.dll
verify.sh                              build + functional gates
selftest/                             same-module MPP test: atomics + locks
selftest-parking/                     same-module MPP test: parking + SynchronousMutex (cross-thread)
test/                                 cross-module consumption demo (see test/README.md)
dist/dotktx.atomicfu.dll              build output
upstream/                             reference: the upstream kotlinx-atomicfu repo (untouched)
```

## Build & verify

Prereqs: .NET SDK 10, and the local package feed at `~/labo/kotlin.net/build/nuget-feed` containing
`DotKt.Sdk.Mpp`/`DotKt.Sdk`/`DotKt.Toolchain`/`DotKt.Stdlib` `0.9.5` (already present in that repo).

```bash
bash build.sh     # dotnet build src/dotktx.atomicfu.ktproj → dist/dotktx.atomicfu.dll
bash verify.sh    # build + three functional gates, asserting stdout
```

`verify.sh` runs three asserted gates: **atomics + locks** and **parking + SynchronousMutex** (both
same-module MPP, the latter incl. a genuine cross-thread `park`/`unpark` handshake), plus a
**cross-module** gate — `test/consumer.ktproj` references the built `dotktx.atomicfu.dll` as a
separate assembly and drives the full API through the round-trip (Kotlin-consuming-Kotlin) path. All
three print `PASS`.

IL soundness (optional): `ilverify` reports the **entire core surface clean** — atomics, factories,
Trace, `SynchronizedObject`/`synchronized`/`ReentrantLock`, `SynchronousMutex`, `ParkingSupport`/
`ParkingHandle`. The residual findings are the toolchain's documented strictness tail: `ReturnMissing`
on `while(true)`/`Nothing`-returning bodies (`loop`/`getAndUpdate`/`updateAndGet`, `NativeMutex`'s
loops) and one `DelegateCtor` on the deprecated `AtomicArray` init-lambda — all run correctly.

## Toolchain findings (kotlin/clr)

**Fixed across 0.9.6** (several credited "surfaced by the atomicfu CLR port"): cross-module re-import
`virtual` (#133); cross-module `inline` extension + lambda splice (#133); lambda→generic-`System.Func<T>`
(#133); external-generic `new` over a free type param (#123); the Library ilemit-reference gap; the
four issues this port filed — dotted-filename file-class round-trip (**#16**), direct property get/set
on a re-imported Kotlin type → `clrPropGet`/`clrPropSet` (**#17**), generic result member re-import
degrading to `Any?` (**#18**), and the lambda→delegate overload regression (**#19**, `Thread`/`Task.Run`).
As of 0.9.6-rc2 the **core cross-module consumption runs end-to-end** — atomics, the `update`/`getAndUpdate`
inline extensions, direct `value` get **and** set, `synchronized`, `withLock`, and cross-thread parking.

As of **0.9.6-rc4, cross-module consumption is complete — the *entire* public API runs end-to-end**
from a separate assembly (`test/consumer.ktproj`, an asserted gate): atomics, `update`/`getAndUpdate`,
`value` get+set, the generic factories `atomic<T?>(null)` **and** `atomicArrayOfNulls<T>`, the atomic
arrays, `synchronized`, and `withLock`. All the issues this port surfaced (#16–#19, #25) are fixed;
no residual toolchain gaps remain for the port.
