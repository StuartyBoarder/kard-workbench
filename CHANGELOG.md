# Changelog

## [3.4.0](https://github.com/StuartyBoarder/kard-workbench/compare/v3.3.0...v3.4.0) (2026-12-29)


### Features

* **itso:** implement Naptan parsing ([#229](https://github.com/StuartyBoarder/kard-workbench/issues/229)) ([0994217](https://github.com/StuartyBoarder/kard-workbench/commit/099421796e8c92112153236336f2b073536d915c))
* **itso:** read and show the transient ticket log ([#226](https://github.com/StuartyBoarder/kard-workbench/issues/226)) ([d921e3b](https://github.com/StuartyBoarder/kard-workbench/commit/d921e3b99610c58cd2fdac28d5608193fd49bac7))


### Bug Fixes

* handle ITSO date zero as never expires and simplify date display ([#227](https://github.com/StuartyBoarder/kard-workbench/issues/227)) ([d6d54b4](https://github.com/StuartyBoarder/kard-workbench/commit/d6d54b4987c632e82743a3d8c5958840759c0256))

## [3.3.0](https://github.com/StuartyBoarder/kard-workbench/compare/v3.2.0...v3.3.0) (2026-12-28)


### Features

* **simulator:** hold every supported IPE type on the simulated ITSO cards ([#222](https://github.com/StuartyBoarder/kard-workbench/issues/222)) ([673a570](https://github.com/StuartyBoarder/kard-workbench/commit/673a5705b3d9505f6cfb309200bbea1800e2b5b2))


### Bug Fixes

* fix crash on commands tab ([#223](https://github.com/StuartyBoarder/kard-workbench/issues/223)) ([c4dddd8](https://github.com/StuartyBoarder/kard-workbench/commit/c4dddd8c7fcb550a72f872a012834dff4c69fc18))

## [3.2.0](https://github.com/StuartyBoarder/kard-workbench/compare/v3.1.0...v3.2.0) (2026-12-27)


### Features

* **itso:** decode complex capping value group extensions ([#219](https://github.com/StuartyBoarder/kard-workbench/issues/219)) ([f263027](https://github.com/StuartyBoarder/kard-workbench/commit/f263027ea5049d9c6f5ec8c2b2b11b73adad7dc1))
* **ui:** show IPE details as cards ([#220](https://github.com/StuartyBoarder/kard-workbench/issues/220)) ([e1c11c6](https://github.com/StuartyBoarder/kard-workbench/commit/e1c11c6df289124b0d1eee89bd57834d4a350cc2))

## [3.1.0](https://github.com/StuartyBoarder/kard-workbench/compare/v3.0.0...v3.1.0) (2026-12-26)


### Features

* **android:** add log settings ([#218](https://github.com/StuartyBoarder/kard-workbench/issues/218)) ([734a2ac](https://github.com/StuartyBoarder/kard-workbench/commit/734a2acb0675edd751ff83921d9c404ef335ba54))
* **ui:** replace Android tab pager with bottom navigation ([#214](https://github.com/StuartyBoarder/kard-workbench/issues/214)) ([1977bc4](https://github.com/StuartyBoarder/kard-workbench/commit/1977bc4e86bc6d7dfaf6c213c9bcf363d4595355))


### Bug Fixes

* allow live log text to be selected and copied ([#213](https://github.com/StuartyBoarder/kard-workbench/issues/213)) ([76e94ce](https://github.com/StuartyBoarder/kard-workbench/commit/76e94ce91008132ce7b2c770764b004fe4ce221f))
* end binary file reads on the right status words ([#216](https://github.com/StuartyBoarder/kard-workbench/issues/216)) ([73d79f6](https://github.com/StuartyBoarder/kard-workbench/commit/73d79f6b8f5ea32d5c0b43db42710ff02f2e6210))
* ignore new actions while one is running ([#217](https://github.com/StuartyBoarder/kard-workbench/issues/217)) ([a5bccff](https://github.com/StuartyBoarder/kard-workbench/commit/a5bccffafe0843e2390306ce8f5262ad3c68127b))

## [3.0.0](https://github.com/StuartyBoarder/kard-workbench/compare/v2.3.0...v3.0.0) (2026-12-26)


### ⚠ BREAKING CHANGES

* **api:** ReaderManager.getReaderList/getReaderWithCard and ReaderOperations.readerList/readerWithCard now return ReaderListResult and ReaderWithCardResult.

### Features

* **api:** report when PC/SC is unavailable from reader lookups ([#209](https://github.com/StuartyBoarder/kard-workbench/issues/209)) ([4d9da57](https://github.com/StuartyBoarder/kard-workbench/commit/4d9da579ecd692d3c33fe529b504f809e2ee05b8))
* **ui:** show focused details when a card panel is clicked ([#212](https://github.com/StuartyBoarder/kard-workbench/issues/212)) ([822ac09](https://github.com/StuartyBoarder/kard-workbench/commit/822ac092ca3c737fa156c96dfc064be5ad0bbaed))


### Bug Fixes

* **itso:** tighten value record data group parsing ([#211](https://github.com/StuartyBoarder/kard-workbench/issues/211)) ([703148c](https://github.com/StuartyBoarder/kard-workbench/commit/703148cad10e9a7d4a0e1bec715ab79b73452334)), refs [#69](https://github.com/StuartyBoarder/kard-workbench/issues/69)
* **ui:** drop the PC/SC library path override ([#208](https://github.com/StuartyBoarder/kard-workbench/issues/208)) ([f397d1d](https://github.com/StuartyBoarder/kard-workbench/commit/f397d1d74c81b4ed8e59a0434aaedb62497e7ed9))

## [2.3.0](https://github.com/StuartyBoarder/kard-workbench/compare/v2.2.1...v2.3.0) (2026-12-25)


### Features

* **itso:** implement param EF reading ([#202](https://github.com/StuartyBoarder/kard-workbench/issues/202)) ([7a9fa78](https://github.com/StuartyBoarder/kard-workbench/commit/7a9fa7827ca0469ef8c1321a23ab57152a8dbc8e))


### Bug Fixes

* keep card reads and details with the reader mode they started in ([#204](https://github.com/StuartyBoarder/kard-workbench/issues/204)) ([51f3f36](https://github.com/StuartyBoarder/kard-workbench/commit/51f3f36c67a7d8f4bb541e3bbfce3a6b12b25dd0))
* keep other IPEs when one sector chain is incomplete or malformed ([#206](https://github.com/StuartyBoarder/kard-workbench/issues/206)) ([7545b53](https://github.com/StuartyBoarder/kard-workbench/commit/7545b53378e2786b6833d61a7feb726f89c47aeb))
* **ui:** cap hex and decimal field lengths ([#205](https://github.com/StuartyBoarder/kard-workbench/issues/205)) ([aee902f](https://github.com/StuartyBoarder/kard-workbench/commit/aee902fc30f62f88b7941b8c575bc91601fc4f35))

## [2.2.1](https://github.com/StuartyBoarder/kard-workbench/compare/v2.2.0...v2.2.1) (2026-12-24)


### Bug Fixes

* **android:** use a white launcher icon on purple ([#200](https://github.com/StuartyBoarder/kard-workbench/issues/200)) ([fb7cc8c](https://github.com/StuartyBoarder/kard-workbench/commit/fb7cc8c19cfc0cac89f246893287bff3c0fa1a32))

## [2.2.0](https://github.com/StuartyBoarder/kard-workbench/compare/v2.1.1...v2.2.0) (2026-12-24)


### Features

* **android:** simplify android topbar icons ([#198](https://github.com/StuartyBoarder/kard-workbench/issues/198)) ([e27ac5a](https://github.com/StuartyBoarder/kard-workbench/commit/e27ac5ad82c03307fa974a157dc4788fc898e7a1))

## [2.1.1](https://github.com/StuartyBoarder/kard-workbench/compare/v2.1.0...v2.1.1) (2026-12-23)


### Bug Fixes

* **android:** follow the system light or dark theme ([#195](https://github.com/StuartyBoarder/kard-workbench/issues/195)) ([5eb3967](https://github.com/StuartyBoarder/kard-workbench/commit/5eb3967f549636af4aeded72fd7b209b72cf3cfa))


### Documentation

* correct the macOS install steps ([#193](https://github.com/StuartyBoarder/kard-workbench/issues/193)) ([ada2a61](https://github.com/StuartyBoarder/kard-workbench/commit/ada2a6169df7cacc21c29c4377d78f1363f5026e))

## [2.1.0](https://github.com/StuartyBoarder/kard-workbench/compare/v2.0.0...v2.1.0) (2026-12-23)


### Features

* auto-detect the card type by default ([#190](https://github.com/StuartyBoarder/kard-workbench/issues/190)) ([218f92a](https://github.com/StuartyBoarder/kard-workbench/commit/218f92ac84ac5bba081f1590ac16389f31a257d8))

## [2.0.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.10.0...v2.0.0) (2026-12-23)


### ⚠ BREAKING CHANGES

* ReaderMode and the mode parameter are removed, and readerManager is now required by all operation factories.

### Features

* inject the reader instead of selecting a reader mode ([#186](https://github.com/StuartyBoarder/kard-workbench/issues/186)) ([0d9f905](https://github.com/StuartyBoarder/kard-workbench/commit/0d9f905f5644d2046b04dd09b97fa0af8ed5d6ae))


### Bug Fixes

* **android:** only list the NFC reader when NFC is available and on ([#189](https://github.com/StuartyBoarder/kard-workbench/issues/189)) ([ba88e06](https://github.com/StuartyBoarder/kard-workbench/commit/ba88e065e976e4f9cbf71539014e866c764947c3))

## [1.10.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.9.3...v1.10.0) (2026-12-23)


### Features

* **android:** automatically read card on card details tab ([#183](https://github.com/StuartyBoarder/kard-workbench/issues/183)) ([24c711e](https://github.com/StuartyBoarder/kard-workbench/commit/24c711e8bcb1a11447b164d3ef0e8fcf79fe92b7))

## [1.9.3](https://github.com/StuartyBoarder/kard-workbench/compare/v1.9.2...v1.9.3) (2026-12-23)


### Bug Fixes

* **android:** only release to internal track automatically ([#181](https://github.com/StuartyBoarder/kard-workbench/issues/181)) ([772fa76](https://github.com/StuartyBoarder/kard-workbench/commit/772fa76b6c4d7a78aae387e2b81d6593b9b4c4e7))

## [1.9.2](https://github.com/StuartyBoarder/kard-workbench/compare/v1.9.1...v1.9.2) (2026-12-23)


### Bug Fixes

* **android:** play store release notes ([#179](https://github.com/StuartyBoarder/kard-workbench/issues/179)) ([798b476](https://github.com/StuartyBoarder/kard-workbench/commit/798b4767f76ad874ed5322c3f4bf74bba66ebea2))

## [1.9.1](https://github.com/StuartyBoarder/kard-workbench/compare/v1.9.0...v1.9.1) (2026-12-22)


### Bug Fixes

* **android:** add obfuscation ([#175](https://github.com/StuartyBoarder/kard-workbench/issues/175)) ([514b71b](https://github.com/StuartyBoarder/kard-workbench/commit/514b71b8bfbe04f5c9c03664ae7872ce0dc887ca))

## [1.9.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.8.0...v1.9.0) (2026-12-22)


### Features

* **android:** add about dialog ([#174](https://github.com/StuartyBoarder/kard-workbench/issues/174)) ([283fdac](https://github.com/StuartyBoarder/kard-workbench/commit/283fdac9d3b09a78f8e1974dd11961feadfe4a36))


### Bug Fixes

* **android:** add an app icon ([#172](https://github.com/StuartyBoarder/kard-workbench/issues/172)) ([e000a1f](https://github.com/StuartyBoarder/kard-workbench/commit/e000a1fa1ab877e5ca26383628352fee8e36c3b2))
* **android:** fix details display on Android devices ([#173](https://github.com/StuartyBoarder/kard-workbench/issues/173)) ([4bf9000](https://github.com/StuartyBoarder/kard-workbench/commit/4bf900058f0ba57ffd537c0b6c5524c263462574))
* **ci:** produce app bundle release artifact ([#169](https://github.com/StuartyBoarder/kard-workbench/issues/169)) ([ad2c3a0](https://github.com/StuartyBoarder/kard-workbench/commit/ad2c3a035345d070adf5d90819f697b6b3f1defb))

## [1.8.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.7.0...v1.8.0) (2026-12-21)


### Features

* **android:** add notification center ([#166](https://github.com/StuartyBoarder/kard-workbench/issues/166)) ([d5e2be7](https://github.com/StuartyBoarder/kard-workbench/commit/d5e2be73efd23564123bb8b8629c7d2a7525e346))
* **ci:** publish libs to maven central ([#168](https://github.com/StuartyBoarder/kard-workbench/issues/168)) ([a963416](https://github.com/StuartyBoarder/kard-workbench/commit/a963416ec8056a0d5813451936a84f29a8d1bf43))

## [1.7.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.6.1...v1.7.0) (2026-12-20)


### Features

* **android:** add a hex keypad to simplify input ([#160](https://github.com/StuartyBoarder/kard-workbench/issues/160)) ([4e4fed6](https://github.com/StuartyBoarder/kard-workbench/commit/4e4fed6b5df1e5076e2ba172d95c77d44e8f8d75))
* **android:** add an Android variant ([#154](https://github.com/StuartyBoarder/kard-workbench/issues/154)) ([b845146](https://github.com/StuartyBoarder/kard-workbench/commit/b845146216b3b76bcb88db023bc364220c403a9e))
* **release:** build Android APK in release workflow ([#164](https://github.com/StuartyBoarder/kard-workbench/issues/164)) ([8bbeb1a](https://github.com/StuartyBoarder/kard-workbench/commit/8bbeb1a657996eb58078629a74d098f4edbf77ba))


### Bug Fixes

* **coverage:** add coverage reporting for common and android modules ([#156](https://github.com/StuartyBoarder/kard-workbench/issues/156)) ([809b87c](https://github.com/StuartyBoarder/kard-workbench/commit/809b87cfba098ac7063cf44dd95dfbbec264bfd2))
* **reader:** remove use of lateinit in SmartCardIOReaderManager ([#150](https://github.com/StuartyBoarder/kard-workbench/issues/150)) ([31835ae](https://github.com/StuartyBoarder/kard-workbench/commit/31835ae09d46220239199cb841de2b05c2a54a78))

## [1.6.1](https://github.com/StuartyBoarder/kard-workbench/compare/v1.6.0...v1.6.1) (2026-12-15)


### Bug Fixes

* **log:** make log settings thread safe ([#149](https://github.com/StuartyBoarder/kard-workbench/issues/149)) ([5542785](https://github.com/StuartyBoarder/kard-workbench/commit/55427858b6347218b81852e27287d6d832f98516))
* **log:** stop logging at DEBUG level in release ([#146](https://github.com/StuartyBoarder/kard-workbench/issues/146)) ([e101519](https://github.com/StuartyBoarder/kard-workbench/commit/e1015197908e89c0d72350d8d33008826603f63c))
* **reader:** improve APDU construction validation ([#148](https://github.com/StuartyBoarder/kard-workbench/issues/148)) ([0b76c9c](https://github.com/StuartyBoarder/kard-workbench/commit/0b76c9c4733d41d1b084f87ad1c4780a74d4c818))
* **script:** improve failed script load handling ([#145](https://github.com/StuartyBoarder/kard-workbench/issues/145)) ([d68b699](https://github.com/StuartyBoarder/kard-workbench/commit/d68b6992564c8366a6a7a004483a557574f2ef64))

## [1.6.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.5.0...v1.6.0) (2026-12-15)


### Features

* **ui:** add light theme ([#139](https://github.com/StuartyBoarder/kard-workbench/issues/139)) ([ece4424](https://github.com/StuartyBoarder/kard-workbench/commit/ece4424fa2ae22ea26d6f363bec285a78d37b46f))
* **ui:** migrate to material 3 ([#143](https://github.com/StuartyBoarder/kard-workbench/issues/143)) ([70d3cff](https://github.com/StuartyBoarder/kard-workbench/commit/70d3cff93cb201adaadb7de407d9da5c3cd75b1b))


### Bug Fixes

* **iso7816:** Returned typed response when reading records to explicitly indicate a record that could not be read ([aa7be4f](https://github.com/StuartyBoarder/kard-workbench/commit/aa7be4f5b76dd796bb882dee1df79001a6702753))
* **itso:** correct Annex A.24 language table ([#134](https://github.com/StuartyBoarder/kard-workbench/issues/134)) ([932a78a](https://github.com/StuartyBoarder/kard-workbench/commit/932a78a2e0c4f17662b26f431c2a4b92b0760a91))
* **itso:** decode ID flags by spec bit mapping ([#133](https://github.com/StuartyBoarder/kard-workbench/issues/133)) ([c71688a](https://github.com/StuartyBoarder/kard-workbench/commit/c71688aeb1de3fb64bbf389f16ea4cd8f0e0e1f9)), closes [#118](https://github.com/StuartyBoarder/kard-workbench/issues/118)
* **itso:** Log stack trace rather just swallowing exceptions when IPE parsing ([ee966f9](https://github.com/StuartyBoarder/kard-workbench/commit/ee966f9a53a133dd5a145eb443dce0c75eb1a556))
* **itso:** treat only 91AF as a DESFire additional frame ([#131](https://github.com/StuartyBoarder/kard-workbench/issues/131)) ([fb59509](https://github.com/StuartyBoarder/kard-workbench/commit/fb5950927607a3800ec70de20daef4ce284412e0))
* **script:** surface APDU responses and stop runs on failure ([#138](https://github.com/StuartyBoarder/kard-workbench/issues/138)) ([5c8c2b4](https://github.com/StuartyBoarder/kard-workbench/commit/5c8c2b4ad8af3b64fe090eed0acbb527bb303c88))
* **test:** Apply JaCoCo to app and raise low thresholds ([#136](https://github.com/StuartyBoarder/kard-workbench/issues/136)) ([fc9657d](https://github.com/StuartyBoarder/kard-workbench/commit/fc9657ddb4ca1ca6f22373e28b0873a8df8af732))


### Performance Improvements

* **itso:** read only chained sectors after the directory ([#135](https://github.com/StuartyBoarder/kard-workbench/issues/135)) ([2888128](https://github.com/StuartyBoarder/kard-workbench/commit/2888128fb989e6d73aebd24e2f30e05375f192f8))

## [1.5.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.4.0...v1.5.0) (2026-12-09)


### Features

* **itso:** Add station name translation ([#130](https://github.com/StuartyBoarder/kard-workbench/issues/130)) ([f5a0890](https://github.com/StuartyBoarder/kard-workbench/commit/f5a089037e49ee8abe71110132a9a5e93142adf8))
* **itso:** implement typ14 entitlement ipe parsing ([#101](https://github.com/StuartyBoarder/kard-workbench/issues/101)) ([b21dc43](https://github.com/StuartyBoarder/kard-workbench/commit/b21dc436cf8363a0878f3a6c2001577e624995df))


### Bug Fixes

* **emv:** return a masked EmvCardSummary instead of EmvCard ([#125](https://github.com/StuartyBoarder/kard-workbench/issues/125)) ([07bbc40](https://github.com/StuartyBoarder/kard-workbench/commit/07bbc40c5cbdcaef508c80840de6b7e5e0c400c8))


### Documentation

* **readme:** clarify EMV terminal profile and quarantine command ([#128](https://github.com/StuartyBoarder/kard-workbench/issues/128)) ([21f09be](https://github.com/StuartyBoarder/kard-workbench/commit/21f09be598358e182f66fea81fa32f4219122d67)), closes [#124](https://github.com/StuartyBoarder/kard-workbench/issues/124)

## [1.4.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.3.0...v1.4.0) (2026-12-08)


### Features

* **itso:** expose TYP 23 value records newest first ([#93](https://github.com/StuartyBoarder/kard-workbench/issues/93)) ([76f47f8](https://github.com/StuartyBoarder/kard-workbench/commit/76f47f82459ffeca1424203061c65218ebfd4d09))
* **itso:** implement typ2 ipe parsing ([#95](https://github.com/StuartyBoarder/kard-workbench/issues/95)) ([dff3d9d](https://github.com/StuartyBoarder/kard-workbench/commit/dff3d9dc4ffe005768664bd28ca290b912964d0c))
* **itso:** Implement typ22 ipe parsing ([#94](https://github.com/StuartyBoarder/kard-workbench/issues/94)) ([b88d992](https://github.com/StuartyBoarder/kard-workbench/commit/b88d992537b53731ffbed2672ea64a62acc06c20))


### Bug Fixes

* **emv:** make EMV logging conditional ([#96](https://github.com/StuartyBoarder/kard-workbench/issues/96)) ([fdd05b3](https://github.com/StuartyBoarder/kard-workbench/commit/fdd05b3b306510b954b5751d2a4d568318bdb0d4))
* **itso:** fix simulated itso data ([#97](https://github.com/StuartyBoarder/kard-workbench/issues/97)) ([c441b6e](https://github.com/StuartyBoarder/kard-workbench/commit/c441b6e5cdf5b59a40ab6a79c70ee52a16e31c36))
* **itso:** log ITSO read failures ([#90](https://github.com/StuartyBoarder/kard-workbench/issues/90)) ([c9477b8](https://github.com/StuartyBoarder/kard-workbench/commit/c9477b89864a3f04d4d67931aea00e6437476146))

## [1.3.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.2.0...v1.3.0) (2026-12-07)


### Features

* **itso:** Improve ITSO shell reading diagnostics ([#87](https://github.com/StuartyBoarder/kard-workbench/issues/87)) ([ed9a0e2](https://github.com/StuartyBoarder/kard-workbench/commit/ed9a0e292a88a674d8175357a70bd4711139a3cd))
* **ui:** add dismissible user notification centre ([#85](https://github.com/StuartyBoarder/kard-workbench/issues/85)) ([27a46da](https://github.com/StuartyBoarder/kard-workbench/commit/27a46da5dce25e1e8089b4faa5762c927d7a1d70))
* **ui:** add ITSO details dialog ([#81](https://github.com/StuartyBoarder/kard-workbench/issues/81)) ([071c6b2](https://github.com/StuartyBoarder/kard-workbench/commit/071c6b21d12b96a6a5381185cc937ecb8c6a85ee))
* **ui:** improve shell and ipe display ([#83](https://github.com/StuartyBoarder/kard-workbench/issues/83)) ([bf77c81](https://github.com/StuartyBoarder/kard-workbench/commit/bf77c81ede2f03c95207b98b4c6423b06754c8a6))
* **ui:** make reader mode runtime state ([#73](https://github.com/StuartyBoarder/kard-workbench/issues/73)) ([7e7b3a1](https://github.com/StuartyBoarder/kard-workbench/commit/7e7b3a1e72a02749537b2c685abf3a651d7426a1)), closes [#71](https://github.com/StuartyBoarder/kard-workbench/issues/71)
* **ui:** show EMV card details ([#84](https://github.com/StuartyBoarder/kard-workbench/issues/84)) ([6967197](https://github.com/StuartyBoarder/kard-workbench/commit/696719790cbd53e9981dd3836ec1b037e9b781e9))


### Bug Fixes

* **core:** avoid duplicate lc calculation when building apdu bytes/hex ([#88](https://github.com/StuartyBoarder/kard-workbench/issues/88)) ([1dd051d](https://github.com/StuartyBoarder/kard-workbench/commit/1dd051da70223cf5f71ac1ba18f73dba09a3c91d))
* **script:** guard run and step before a script is loaded ([#86](https://github.com/StuartyBoarder/kard-workbench/issues/86)) ([0832900](https://github.com/StuartyBoarder/kard-workbench/commit/0832900d4ed22d0b0a191048ef247ad68125ecee))
* **ui:** batch log appends to avoid quadratic copying ([#82](https://github.com/StuartyBoarder/kard-workbench/issues/82)) ([2428c84](https://github.com/StuartyBoarder/kard-workbench/commit/2428c84f224945eb9626c81744106485e8ee755b)), closes [#23](https://github.com/StuartyBoarder/kard-workbench/issues/23)

## [1.2.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.1.0...v1.2.0) (2026-12-03)


### Features

* **itso:** implement TYP23 value record data group parsing ([#70](https://github.com/StuartyBoarder/kard-workbench/issues/70)) ([6d34dd4](https://github.com/StuartyBoarder/kard-workbench/commit/6d34dd46f9ec57489f1559be31395027b849f761))
* **itso:** introduce PaymentAmount in place of individual fields ([#67](https://github.com/StuartyBoarder/kard-workbench/issues/67)) ([23ae4e8](https://github.com/StuartyBoarder/kard-workbench/commit/23ae4e8881884ff30e6d264e18c80f9cc1b9dd4b))
* **itso:** parse TYP 23 IPE data group ([#64](https://github.com/StuartyBoarder/kard-workbench/issues/64)) ([b5e278e](https://github.com/StuartyBoarder/kard-workbench/commit/b5e278e11d17e9d523ec20214044c08b937d8125))

## [1.1.0](https://github.com/StuartyBoarder/kard-workbench/compare/v1.0.0...v1.1.0) (2026-12-01)


### Features

* **itso:** implement limited Loc1 parsing ([#63](https://github.com/StuartyBoarder/kard-workbench/issues/63)) ([57b6cc1](https://github.com/StuartyBoarder/kard-workbench/commit/57b6cc1a574842ff7dd221a6affd6c3ed9f5ff59))
* **itso:** parse TYP 16 ITSO ID and entitlement IPEs ([#57](https://github.com/StuartyBoarder/kard-workbench/issues/57)) ([13f418f](https://github.com/StuartyBoarder/kard-workbench/commit/13f418f9a231ccf578a93033ba1f8382c7273c07))


### Bug Fixes

* **itso:** parse TYP 16 optional elements at variable offsets ([#60](https://github.com/StuartyBoarder/kard-workbench/issues/60)) ([6665f58](https://github.com/StuartyBoarder/kard-workbench/commit/6665f582ed75ddc10948c4b541f7a1f199cf10ff))
* **test:** keep builds headless on macOS ([#62](https://github.com/StuartyBoarder/kard-workbench/issues/62)) ([16e7d42](https://github.com/StuartyBoarder/kard-workbench/commit/16e7d42a175b665fa29e02d03ab0f93b52eb9409)), closes [#61](https://github.com/StuartyBoarder/kard-workbench/issues/61)


### Documentation

* clarify macOS quarantine workaround ([#54](https://github.com/StuartyBoarder/kard-workbench/issues/54)) ([d971999](https://github.com/StuartyBoarder/kard-workbench/commit/d9719997bd8d86cf04d07cfe42e190a7dac8269f))

## 1.0.0 (2026-11-29)


### Features

* **itso:** decode compact date fields into typed values ([#47](https://github.com/StuartyBoarder/kard-workbench/issues/47)) ([660d133](https://github.com/StuartyBoarder/kard-workbench/commit/660d133adf629de254875468dea81bffe21b5e2c))
* **ui:** add About / Licenses action rail view ([#44](https://github.com/StuartyBoarder/kard-workbench/issues/44)) ([fe39b24](https://github.com/StuartyBoarder/kard-workbench/commit/fe39b24fc29064c6c94bb1977a8f764249fd0a6a))
* **ui:** show ITSO card details in UI ([#43](https://github.com/StuartyBoarder/kard-workbench/issues/43)) ([2f9446a](https://github.com/StuartyBoarder/kard-workbench/commit/2f9446a8ce853fa347302a2869da14eb364fa92f))


### Bug Fixes

* **ui:** tolerate invalid stored APDU files ([#27](https://github.com/StuartyBoarder/kard-workbench/issues/27)) ([22b476d](https://github.com/StuartyBoarder/kard-workbench/commit/22b476df3c5f3dacc592737acc4f52868ff93b6f)), closes [#17](https://github.com/StuartyBoarder/kard-workbench/issues/17)
* **ui:** wrap long ITSO card detail values ([#49](https://github.com/StuartyBoarder/kard-workbench/issues/49)) ([c7e4c45](https://github.com/StuartyBoarder/kard-workbench/commit/c7e4c45411a086f6a13149cf269e3fb7d909bd0a))


### Documentation

* add security vulnerability reporting policy ([#13](https://github.com/StuartyBoarder/kard-workbench/issues/13)) ([9296b79](https://github.com/StuartyBoarder/kard-workbench/commit/9296b799f6b830fd36f5d74a484481c83f6fa8ee))
