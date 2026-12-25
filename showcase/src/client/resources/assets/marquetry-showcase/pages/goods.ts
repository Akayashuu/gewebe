export type Good = { item: string; name: string; kind: string; price: number };

export const kinds = ["food", "tools", "stone"];

const good = (kind: string, price: number, id: string, family = "item"): Good => ({
  item: `minecraft:${id}`,
  name: `${family}.minecraft.${id}`,
  kind,
  price,
});

export const goods = [
  good("food", 4, "apple"),
  good("food", 12, "honey_bottle"),
  good("food", 9, "pumpkin_pie"),
  good("food", 40, "golden_apple"),
  good("tools", 70, "iron_pickaxe"),
  good("tools", 180, "diamond_sword"),
  good("tools", 35, "spyglass"),
  good("tools", 28, "lantern", "block"),
  good("tools", 55, "crossbow"),
  good("stone", 6, "polished_andesite", "block"),
  good("stone", 22, "amethyst_shard"),
  good("stone", 90, "lapis_block", "block"),
  good("stone", 120, "emerald_block", "block"),
];
