# Let Fish Love

**[English](README.md)** · **[Русский](README.ru.md)**

A **Minecraft 1.21.1** mod for **NeoForge**. Cod, salmon, pufferfish, and tropical fish can be fed, fall in love, and lay roe that hatches into more fish. This is a port of [Let Fish Love](https://github.com/Uraneptus/LetFishLove) by Uraneptus. The assets and the idea are by toomanykitkats. The license is [MIT](LICENSE). Kotlin for Forge is not inside the jar.

NeoForge **21.1.228** or newer. The mod id stays `letfishlove`, so the original datapack paths still match.

Feed a fish the item in its food tag:

- cod — beetroot
- salmon — sweet berries
- pufferfish — golden carrot
- tropical fish — melon slice

The fish stays in love for 30 seconds (600 ticks) and looks for a partner of the same kind. One parent then looks for open water and lays roe on the surface, the same way frogspawn sits on water. Roe hatches after 3 to 10 minutes. In a development instance the wait is a few seconds. Cod, salmon, and tropical fish hatch two or three young. Pufferfish hatch one. A tropical fish passes its pattern on when it lays the roe.

Roe can also be placed by hand on water, or eaten. Each piece restores one hunger point and stacks to 16. A shovel breaks the block and drops the piece. A falling block destroys roe.

The love timer counts down. The original stored 600 ticks and never decreased them, so a fish that missed its partner stayed in love. Roe is placed in the air above the water. The original replaced the water block itself, which disappears in water that is only one block deep. A tropical parent is remembered for that one roe. The original stored the parent on the shared block object, so a second fish could overwrite it.
