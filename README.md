## ![Version](https://img.shields.io/badge/version-1.0-blue.svg) ![Minecraft](https://img.shields.io/badge/minecraft-1.21-green.svg) ![Java](https://img.shields.io/badge/java-21-orange.svg)



<img width="1536" height="1024" alt="sah" src="https://github.com/user-attachments/assets/e09b1eef-8421-47a3-8361-cc13106628e3" />


Super light auctionhouse with an advanced watchlist and superior QoL

## Why This One

- **Watchlist** | Filter by price range, enchantments, lore, seller. Get pinged when a match lists.
- **Price intelligence** | Lists show current median so you're not guessing.
- **Trending** | See what's moving based on real transaction data.

## The Rest

- Toggle notifications
- Shorter pages for easier browsing
- Shift click buy (no confirmation)
- Anvil GUI for searching for listings
- Payments queue if seller offline
- Expired items go to mailbox

## Quick Start

[**REQUIRES VAULT**](https://www.spigotmc.org/resources/vault.34315/)

1. Drop in `/plugins`, restart
2. `/ah` — marketplace
3. Hold item, `/ah sell 1000`

## Commands

| Command | |
|---------|--|
| `/ah` | Open marketplace |
| `/ah sell <price> [hours]` | List held item |
| `/ah quicksell [price]` | List at median if omitted |
| `/ah claim` | Collect expired items |
| `/ah relist <id> [price]` | Re-list expired |
| `/ah cancel <id>` | Cancel listing |

**Admin:**

| | |
|--|--|
| `/ah admin returns <player>` | View player mailbox |
| `/ah reload` | Reload config |

Shift-Right-Click listing to force-remove (perm required).

## Hooks

- **Vault** — Required
- **LuckPerms** — Optional. Listing limits, tax brackets.
- **PlaceholderAPI** — Optional. Market stats.
