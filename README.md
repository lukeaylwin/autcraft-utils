# Autcraft Utils

**Quality-of-life tools for playing on Autcraft.**

A small, friendly set of client-side tools: a name chime, a quick reply key (with join greetings), a chat calculator, timers, a HUD hider, a warp menu, break reminders, and an Autcraft-themed title screen. Every feature can be switched off.

> **Unofficial.** This is a fan-made mod. It is not made by, affiliated with, or endorsed by the Autcraft server team, Mojang or Microsoft. Before using it on Autcraft, please check the server's rules and its approved mods page.

**Client-side only.** Nothing needs to be installed on the server.

---

## Features

### Name chime
Plays a sound when your name is mentioned in chat.
- Whole words only, ignoring upper and lower case
- Choose the sound: note block pling, bell or chime, XP orb, or amethyst chime
- Adjustable volume and cooldown
- Add extra names, like nicknames
- Understands Autcraft's chat format, so your own messages never ping you

### Reply & greeting key
Press **R** and chat opens with `/msg <name> ` filled in for the last person you chatted with. **Shift + R** opens a blank `/msg `. 
- Press **Ctrl + R** to greet the most recent player who joined the server (`wb <name>` for returning players, or `Welcome to Autcraft <name>` for first-time players)

### Chat calculator
Type `= 117-64` and press Enter. You get the answer privately, and nothing is sent to the server. Supports `+ - * / ^ %`, brackets and decimals.

### Timers
Type `timer=5:00 pizza` to set a private timer. You get a chat message, a sound and a pop-up when it finishes. Use `timer=list` to see your timers and `timer=cancel` to stop them.

### HUD hider
Press **N** to hide chat, the sidebar or boss bars. Your choices are saved, and a small teal square shows while anything is hidden.

### Warp menu
Press **U** for a grid of `/warp` buttons, with `/spawn` pinned at the top. Only opens on Autcraft by default.

### Break reminder
After 45 minutes of play (you can change this), a gentle screen asks if you want a short break. Say no and it waits 15 minutes. Say yes and you can go AFK, leave the server, or carry on. It waits until you are out of menus and not in the middle of a fight.

### Title screen
- A teal **Autcraft** button showing the live player count, which connects to the server in one click
- Small **SP**, **MP**, and **M** buttons in the bottom left for Singleplayer, Multiplayer, and the Mods menu
- An Autcraft-themed panorama and logo, with Realms and clutter hidden

### Settings screen
Change everything in game from the Mods screen (via the **M** button on the title screen or from the pause menu; requires Mod Menu and Cloth Config).

---

## Controls

All keys can be changed in **Options → Controls → Key Binds → Autcraft Utils**.

| Key | Action |
|---|---|
| R | Reply to the last person you chatted with |
| Shift + R | Open `/msg` with no name |
| Ctrl + R | Greet the latest player to join (`wb` or `Welcome to Autcraft`) |
| N | HUD hider menu |
| U | Warp menu |

---

## FAQ

**Does it work on servers other than Autcraft?**
Yes. The chat tools, timers, HUD hider and break reminder work anywhere. The warp menu only opens on Autcraft unless you turn that off in the settings. The title screen's Autcraft button always connects to Autcraft.

**Does the server see anything I type into the calculator or timers?**
No. Those messages are stopped before they are sent.

**Can I add more warps?**
Yes. The warp list is in one clearly marked place in the source code. See the GitHub page for how.

**Something is broken.**
Please open an issue on GitHub and include your game log.

---

## AI Disclosure
The mod contains zero AI generated code. AI was only used during the creation of the mod to add comments so it is easier for people to go over in the source code.

## Links

- **Source code:** https://github.com/lukeaylwin/autcraft-utils
- **Report a problem:** https://github.com/lukeaylwin/autcraft-utils/issues

---

Made by **ElectricLMA**. Licensed under CC0 1.0. Minecraft is a trademark of Mojang AB.
