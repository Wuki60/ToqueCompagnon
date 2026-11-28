# core

This folder is a copy of `core/` from [Toque](https://github.com/Wuki60/MrCuisineVibeConnect) at
commit `6fc62271d7a6b500228ed7d9969735cac2eeabba` (Toque 0.13.0), plus the two commits of
[Toque #140](https://github.com/Wuki60/MrCuisineVibeConnect/pull/140) (`machine.standby`, and a waiting
phone described as it is after the wait). It holds the pure Kotlin code shared
with the robot app: the link protocol, the safety rules, the recipes, the translations helper.
`src/demo` is the demo robot that runs on a PC.

- It is edited in the Toque repository, never here.
- To refresh it, copy `core/src/main` and `core/src/demo` from Toque again.
- Its tests run in the Toque repository.
