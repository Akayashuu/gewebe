export type Good = { item: string; name: string; kind: string; stock: number; price: number };

export const kinds = ["food", "tools", "stone", "odd"];

const good = (kind: string, stock: number, price: number, id: string, family = "item"): Good => ({
  item: `minecraft:${id}`,
  name: `${family}.minecraft.${id}`,
  kind,
  stock,
  price,
});

export const goods = [
  good("food", 32, 4, "apple"),
  good("food", 8, 12, "honey_bottle"),
  good("food", 6, 9, "pumpkin_pie"),
  good("food", 2, 40, "golden_apple"),
  good("food", 20, 3, "glow_berries"),
  good("tools", 3, 70, "iron_pickaxe"),
  good("tools", 1, 180, "diamond_sword"),
  good("tools", 4, 35, "spyglass"),
  good("tools", 2, 55, "crossbow"),
  good("tools", 5, 24, "shears"),
  good("stone", 64, 6, "polished_andesite", "block"),
  good("stone", 12, 22, "amethyst_shard"),
  good("stone", 4, 90, "lapis_block", "block"),
  good("odd", 9, 28, "lantern", "block"),
  good("odd", 1, 130, "music_disc_cat"),
  good("odd", 3, 48, "clock"),
];
