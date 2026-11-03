# Cross-module consumption gate

`consumer.ktproj` references the built `DotKtX.AtomicFU.dll` via `<ProjectReference>` and drives its
API from a *separate* assembly (`app.kt`) — the way a downstream module (e.g. a kotlinx-coroutines
port) consumes it. It is an **asserted gate** in `../../scripts/verify.sh`.

**Status on 0.9.6-rc4: the full API runs end-to-end.** atomics (incl. the generic factories
`atomic<String?>(null)` and `atomicArrayOfNulls<T>`), the inline extension helpers
`update`/`getAndUpdate`, direct `value` get **and** set, `compareAndSet`, the atomic arrays,
`synchronized`, and `withLock` all resolve and execute from another assembly through the round-trip
(Kotlin-consuming-Kotlin) path. Every issue this port surfaced (#16–#19, #25) is fixed — no residual
gaps.
