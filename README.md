# Case Opener (Fabric 1.21.1)

Press **F** to open the Case Shop. There is one case for each mod that adds items.
A case costs 5 emeralds (free in creative).

## Get the .jar

Option A, on GitHub (nothing to install):
1. Make a new repository on github.com.
2. Upload everything inside this folder, including the `.github` folder.
3. Open the Actions tab, wait for "build" to finish, and download `caseopener-jar`.

Option B, on your PC:
1. Install JDK 25 (https://adoptium.net).
2. Open a terminal in this folder and run `gradlew.bat build` (Windows) or `sh gradlew build`.
3. The jar appears in `build/libs`.

## Install
Install Fabric Loader for 1.21.1, then put `caseopener-1.0.0.jar` and Fabric API in your `mods` folder.
On a server, the server and every player need the mod.

## Settings
`config/caseopener.json` is created the first time you open a world.
Change `price`, `currency`, `modPrices`, `disabledMods` or `blacklist`, then restart.

## Note about F
Minecraft normally uses F to swap hands. This mod moves swap hands to G.
