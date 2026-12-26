[English](#atm10-spoof) | [Русский](#atm10-spoof-на-русском)

# ATM10 Spoof

A Fabric client mod for Minecraft 26.3 that lets you join modded servers without installing the
server's mods. It supports NeoForge 1.21.1 packs such as **All the Mods 10** and
**All the Mods 10: To the Sky**, NeoForge 26.1.2 packs such as **All the Mods 11**, and Forge
1.7.10 packs such as **GregTech: New Horizons**. It can learn unknown packs too, though not every server will work.

On other servers (vanilla, Paper and so on) its hooks stay off, so you don't need to remove the jar.

You can walk around, but modded content will be missing or broken. Modded blocks show as stone or
air, modded items/entities usually don't work, and custom dimensions may not load. The point is to
get into the world at all.

## Install

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.3.
2. Put these in `mods`:
   - `atm10-spoof-0.1.0.jar`
   - [Fabric API](https://modrinth.com/mod/fabric-api)
   - [ViaFabricPlus](https://modrinth.com/mod/viafabricplus)
3. Join the server. For a server that advertises 1.21.1, 26.1.x or 1.7.10, the mod switches ViaFabricPlus to that version; for any other server it puts your previous version back. You can override this with `-Datm10spoof.vfpVersion=...` (see [Options](#options)).
   version (1.21.1 for ATM10, 26.1.2 for ATM11, 1.7.10 for GTNH). You can override it with
   `-Datm10spoof.vfpVersion=...` (see [Options](#options)).

Build from source with JDK 25+:

```sh
./gradlew build
# jar: build/libs/atm10-spoof-0.1.0.jar
```

## How it works

- The mod switches on only when the server starts a NeoForge (`neoforge:register`) or Forge (`fml:hs`) handshake, and switches off on the next connection. Packet dropping, channel faking and registry workarounds apply only while it is on.
- Fakes NeoForge's configuration handshake (`neoforge:register`, `neoforge:network`,
  registry sync, data maps, extensible enums and feature flags) for both 21.1 (1.21.1) and
  26.1 (26.1.2).
- Fakes Forge 1.7.10's legacy FML handshake (`FML|HS` / `fml:hs`) for GregTech: New Horizons.
  When the server replies with `Mod rejections [...]`, the mod remembers the exact server mod
  ids and versions and echoes them back on the next connection.
- Ships channel manifests collected from real ATM10/ATM10 Sky and ATM11 servers. Servers hide
  optional channels, so a client without the mods has no other way to know their names.
- Learns any remaining channel versions/flows from the server's `modded_network_setup_failed` reply
  and saves them per server in `config/atm10spoof/<server address>.json`. The FML mod list is saved
  in `config/atm10spoof/fml-<server address>.json`.
- Drops packets that ViaFabricPlus or the client can't decode or handle instead of disconnecting.
- Uses the client's own registries if the server's modded registry data can't be loaded.
- If a mod's configuration task gets stuck, finishes the configuration phase itself.
- Works around ViaLegacy losing the third byte of FML's extended payload length, which otherwise
  makes large handshake packets (the server's world id map) unreadable.

## First join on an unknown pack

The first connection may be rejected while the mod learns that pack's channels. The log line to
watch for is:

```
[ATM10 Spoof] Server rejected the fake channel list (... problems, learned ...)
```

The mod also logs a summary of what it learned. When it says `Server accepted the fake mod list`,
you're through the handshake.

For NeoForge packs the mod reconnects automatically after learning (up to 20 times), so you normally
do not have to click anything. Each attempt learns more and the server kicks with
`Incompatible client! Please use NeoForge ...` until the versions match.

For GregTech: New Horizons the first connection is always rejected this way:

```
Mod rejections [FMLMod:BuildCraft|Factory{7.1.65}, ...]
```

The mod saves that list; reconnect once and the next connection gets through the mod check.
Usually two attempts are enough.

## Known limitations

- Modded **Fabric** servers are not supported. For example, a server running Better Combat kicks with `Network configuration task not supported: bettercombat:config`.
- The automatic on/off switching has not been tested in game yet, and the results under [Tested](#tested) are from before this change.

## Logs

Watch `logs/latest.log` for lines starting with `[ATM10 Spoof]`:

- `Dropped unreadable packet`: a modded packet was thrown away instead of disconnecting you.
- `Dropped tags for ... unknown registries`: modded registry tags were ignored.
- `Using local registries`: server registry data was incompatible, so client registries were used.
- `Configuration stalled`: a mod's config task never completed; the mod finished configuration itself.

## Options

- `-Datm10spoof.vfpVersion=1.21.1` - force the ViaFabricPlus target version. Normally the mod
  reads it from the server list entry. Use `1.7.10` for GTNH if auto-detection is not available
  (for example with `--quickPlayMultiplayer`).

## Tested

- All the Mods 10 5.5 (NeoForge 21.1.219, Minecraft 1.21.1)
- All the Mods 10: To the Sky 2.3.1 (NeoForge 21.1.250, Minecraft 1.21.1)
- All the Mods 11 0.14.0-beta (NeoForge 26.1.2.126, Minecraft 26.1.2)
- GregTech: New Horizons 2.9.0 (Forge 1.7.10)

All were tested with a Fabric client containing only Fabric API, ViaFabricPlus and this mod.
ATM10, ATM10 Sky, ATM11 and GTNH were tested on Minecraft 26.3 (Loader 0.20.1, ViaFabricPlus
5.1.3) with the same mod. ATM10 Sky was also tested on 26.2 earlier.

## Headless testing

`test/auto-test.sh` starts (or reuses) the local test server, runs the client under Xvfb, and
detects whether the client joined. It never opens a window on the desktop:

```sh
test/auto-test.sh atm10      # NeoForge 1.21.1
test/auto-test.sh atm10sky   # NeoForge 1.21.1, different pack version
test/auto-test.sh atm11      # NeoForge 26.1.2
test/auto-test.sh gtnh       # Forge 1.7.10
```

The script retries automatically when a handshake learned new data (FML mod lists or NeoForge
channels) and prints `PASS` or `FAIL`.

---

# ATM10 Spoof (на русском)

Клиентский Fabric-мод для Minecraft 26.3, который позволяет заходить на модовые серверы без их модов. Поддерживает сборки NeoForge 1.21.1 (All the Mods 10 и 10: To the Sky), NeoForge 26.1.2 (All the Mods 11) и Forge 1.7.10 (GregTech: New Horizons). Может изучать неизвестные сборки, но зайдёт не на каждый сервер.

Ходить по миру можно, но модовый контент отсутствует или сломан: блоки выглядят как камень или воздух, предметы и мобы обычно не работают, свои измерения могут не загрузиться.

На обычных серверах (ванильных, Paper и других) перехваты мода выключены, убирать jar не нужно.

## Установка

1. Поставьте Fabric Loader 0.20.1 или новее для Minecraft 26.3.
2. Положите в `mods`: `atm10-spoof-0.1.0.jar`, Fabric API и ViaFabricPlus.
3. Зайдите на сервер. Для 1.21.1, 26.1.x и 1.7.10 мод сам переключит версию ViaFabricPlus, для остальных вернёт вашу.

Сборка из исходников (нужен JDK 25+):

```
./gradlew build
# jar: build/libs/atm10-spoof-0.1.0.jar
```

## Как это работает

- Мод включается, только когда сервер начинает вход по NeoForge (`neoforge:register`) или Forge (`fml:hs`).
- Подделывает рукопожатие NeoForge 21.1 и 26.1, а также старое рукопожатие Forge 1.7.10.
- Содержит списки сетевых каналов с серверов ATM10 и ATM11.
- Недостающие каналы узнаёт из отказа сервера и сохраняет в `config/atm10spoof/<адрес сервера>.json` (список модов Forge: `fml-<адрес сервера>.json`).
- Отбрасывает нечитаемые пакеты вместо отключения.
- Если данные реестров сервера не загружаются, использует свои.
- Если настройка зависла из-за чужого мода, завершает её сам.
- Обходит потерю третьего байта длины в больших пакетах Forge 1.7.10.

## Первый вход на неизвестную сборку

Сервер может отклонить первое подключение, пока мод изучает каналы. На NeoForge мод переподключается сам (до 20 раз). На GregTech: New Horizons переподключитесь вручную, обычно хватает двух попыток.

## Известные ограничения

- Модовые **Fabric**-серверы не поддерживаются. Например, сервер с Better Combat отключает с сообщением `Network configuration task not supported: bettercombat:config`.
- Автоматическое включение и выключение ещё не проверено в игре, а результаты проверок получены до этого изменения.

## Логи

Ищите в `logs/latest.log` строки с `[ATM10 Spoof]`:

- `Dropped unreadable packet`: пакет отброшен вместо отключения.
- `Dropped tags for ... unknown registries`: модовые теги проигнорированы.
- `Using local registries`: использованы реестры клиента.
- `Configuration stalled`: мод завершил настройку сам.

## Параметры

- `-Datm10spoof.vfpVersion=1.21.1`: принудительно задать версию ViaFabricPlus. Укажите `1.7.10` для GTNH, если автоопределение недоступно (например, с `--quickPlayMultiplayer`).

## Проверено

- All the Mods 10 5.5 (NeoForge 21.1.219, Minecraft 1.21.1)
- All the Mods 10: To the Sky 2.3.1 (NeoForge 21.1.250, Minecraft 1.21.1)
- All the Mods 11 0.14.0-beta (NeoForge 26.1.2.126, Minecraft 26.1.2)
- GregTech: New Horizons 2.9.0 (Forge 1.7.10)

Проверяли на клиенте только с Fabric API, ViaFabricPlus и этим модом.

## Автотест

`test/auto-test.sh` запускает локальный тестовый сервер и клиент под Xvfb и выводит `PASS` или `FAIL`:

```
test/auto-test.sh atm10      # NeoForge 1.21.1
test/auto-test.sh atm10sky   # NeoForge 1.21.1, другая версия сборки
test/auto-test.sh atm11      # NeoForge 26.1.2
test/auto-test.sh gtnh       # Forge 1.7.10
```
