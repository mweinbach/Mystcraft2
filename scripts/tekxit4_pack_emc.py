#!/usr/bin/env python3
"""Generate the ProjectE port's corrections to Tekxit 4's own EMC table.

The ProjectE Fabric port's PackEMCMapper gives items of mods without ProjectE data the value in the pack's Item Alchemy
table (config/itemalchemy/emc_config.json), but only where ProjectE cannot value the item itself. Tekxit's table is not
self-consistent: machine recipes ProjectE never sees make some items for far less than the table says (Create's
precision mechanism at 275,691 from about 2,000 EMC of parts), so a player could make them and burn them for profit.

This tool reads the table and the pack's recipes and tags, which were exported from the Tekxit 4 (20.0.4) mods folder
into scripts/emc/tekxit4-pack-*.json, and prices every item the way ProjectE's graph would if it saw every recipe:

- Base values: ProjectE's own vanilla values, ProjectE's metals.json prices for the ingot tags it bridges, and the
  hand-checked values in scripts/emc/tekxit4-pack-manual.json. Ores and raw ores have no value, as in ProjectE.
- Every other table item is worth the cheaper of its table value and its cheapest recipe, over every recipe type the
  export could read (crafting, smelting, Create, Tech Reborn, AE2, Spectrum, ...), with chance outputs at their expected
  count. Where a recipe's outputs are worth more than its inputs, its table-valued outputs are scaled down together.
  Recipes are never used to raise a value: the table's cheap items stay cheap unless the manual file says otherwise.
  Recipes whose inputs cost nothing (usually a fluid the export could not price) are ignored.
- A recipe that still makes a fixed-value item (a metal, a vanilla item, a manual value) for less than it is worth drops
  the table values it was priced from, as PackValueFiller does in game.
- Values below one are dropped (no pack value).

It writes mods/projecte/src/main/resources/data/projecte/pe_pack_emc/tekxit4.json with every table value it changes and
why. ``--check`` fails if that file is stale, and ``--report`` lists any recipe that still makes more than it costs.
"""
import argparse
import json
import re
import sys
from fractions import Fraction  # vanilla values such as "3/8"
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "scripts" / "emc"
TABLE = DATA / "tekxit4-pack-emc.json"
RECIPES = DATA / "tekxit4-pack-recipes.json"
TAGS = DATA / "tekxit4-pack-tags.json"
MANUAL = DATA / "tekxit4-pack-manual.json"
VANILLA = DATA / "projecte-vanilla.json"
OUTPUT = ROOT / "mods" / "projecte" / "src" / "main" / "resources" / "data" / "projecte" / "pe_pack_emc" / "tekxit4.json"

# Recipes that are random rolls or trades, not a way to make the output.
SKIPPED_TYPES = {"techreborn:scrapbox", "ad_astra:lunarian_trade"}
# Fluids with a sensible price per mB: water is free, lava is a lava bucket less the bucket.
FLUIDS = {"fluid:minecraft:water": 0.0, "fluid:minecraft:lava": 64 / 1000}
# ProjectE 1.1.0 metals.json, through the port's c: tag bridges: ingot tag -> price.
METALS = {"iron": 256, "gold": 2048, "copper": 128, "tin": 256, "silver": 512, "lead": 512, "osmium": 512,
          "nickel": 1024, "aluminum": 128, "platinum": 4096, "bronze": 160}
ORE_TAG = re.compile(r"^(c|forge):(.+_ores|ores/.+|ores|raw_(?!beef|chicken|fish|fishes|meat|mutton|pork|rabbit|cod|salmon)[a-z_]+|[a-z_]+_raw_materials|raw_materials(/.+)?)$")
NEVER = ("minecraft:", "projecte:", "itemalchemy:")


def load():
    table = json.loads(TABLE.read_text(encoding="utf-8"))
    recipes = json.loads(RECIPES.read_text(encoding="utf-8"))
    tags = json.loads(TAGS.read_text(encoding="utf-8"))
    manual = json.loads(MANUAL.read_text(encoding="utf-8"))
    vanilla = {item: float(Fraction(value)) for item, value in json.loads(VANILLA.read_text(encoding="utf-8")).items()}
    return table, recipes, tags, manual, vanilla


def fixed_values(table, tags, manual, vanilla):
    """Values the recipes may not change, with the reason for each pack item among them."""
    fixed = dict(vanilla)
    reasons = {}
    for metal, price in METALS.items():
        for tag in (f"c:{metal}_ingots", f"forge:ingots/{metal}"):
            for item in tags.get(tag, []):
                if not item.startswith(NEVER):
                    fixed[item] = float(price)
                    reasons[item] = f"ProjectE prices #{tag} at {price} (metals.json)"
    no_value = set()
    for tag, items in tags.items():
        if ORE_TAG.match(tag):
            for item in items:
                if not item.startswith(NEVER) and item not in fixed:
                    no_value.add(item)
    for item, entry in manual.items():
        fixed[item] = float(entry["emc"])
        reasons[item] = entry["why"]
        no_value.discard(item)
    for item in no_value:
        fixed[item] = 0.0
        reasons[item] = "an ore or raw ore: ProjectE's ore blacklists give it no value"
    return fixed, reasons


def ingredient_price(ingredient, values, tags):
    best = None
    for alternative in ingredient.split("|"):
        if alternative.startswith("#"):
            prices = [values[i] for i in tags.get(alternative[1:], []) if values.get(i, 0) > 0]
            price = min(prices) if prices else None
        elif alternative.startswith("fluid:"):
            price = FLUIDS.get(alternative)
        else:
            price = values.get(alternative)
            if price is not None and price <= 0:
                price = None
        if price is not None and (best is None or price < best):
            best = price
    return best


def recipe_cost(recipe, values, tags):
    cost = 0.0
    for ingredient, count in recipe["in"]:
        if count <= 0:
            continue
        price = ingredient_price(ingredient, values, tags)
        if price is None:
            return None
        cost += price * float(count)
    return cost


def outputs(recipe):
    found = []
    entries = recipe["out"]
    if recipe["type"] == "create:sequenced_assembly":
        # The export keeps Create's result weights as chances; only the weighted entries are results.
        weighted = [output for output in entries if len(output) > 2]
        total = sum(output[2] for output in weighted)
        entries = [[output[0], output[1], output[2] / total] for output in weighted] if total > 0 else []
    for output in entries:
        item, count = output[0], output[1]
        chance = min(output[2], 1) if len(output) > 2 else 1
        if item.startswith("fluid:") or count <= 0 or chance <= 0:
            continue
        found.append((item, float(count) * float(chance)))
    return found


class Solver:
    """ProjectE-style minimum-cost values over every exported recipe, updated incrementally."""

    def __init__(self, table, recipes, tags, fixed):
        self.table = table
        self.tags = tags
        # A fixed 0 drops the pack seed but does not blacklist the item: recipes can still price it, as they do in game.
        self.seedless = {item for item, value in fixed.items() if value <= 0}
        self.fixed = {item: value for item, value in fixed.items() if value > 0}
        fixed = self.fixed
        self.recipes = [r for r in recipes if r["type"] not in SKIPPED_TYPES and outputs(r)]
        self.values = dict(fixed)
        self.reasons = {}
        member_of = {}
        for tag, items in tags.items():
            for item in items:
                member_of.setdefault(item, []).append(tag)
        self.uses = {}
        for index, recipe in enumerate(self.recipes):
            for ingredient, _ in recipe["in"]:
                for alternative in ingredient.split("|"):
                    names = tags.get(alternative[1:], []) if alternative.startswith("#") else [alternative]
                    for name in names:
                        self.uses.setdefault(name, set()).add(index)

    def price(self, item):
        value = self.values.get(item)
        return value if value is not None and value > 0 else None

    def relax(self, index):
        recipe = self.recipes[index]
        cost = recipe_cost(recipe, self.values, self.tags)
        if cost is None or cost <= 0:
            return []
        outs = outputs(recipe)
        targets = [(item, amount) for item, amount in outs if item in self.table and item not in self.fixed]
        if not targets:
            return []
        fixed_part = sum(self.values[item] * amount for item, amount in outs if item not in dict(targets) and self.price(item) is not None)
        known = [(item, amount) for item, amount in targets if self.price(item) is not None]
        unknown = [(item, amount) for item, amount in targets if self.price(item) is None]
        budget = cost - fixed_part
        if budget <= 0:
            return []
        bounds = {}
        known_part = sum(self.values[item] * amount for item, amount in known)
        if unknown:
            # The first output nothing has priced yet takes what the priced outputs leave.
            remainder = budget - known_part
            if remainder > 0:
                item, amount = unknown[0]
                bounds[item] = remainder / amount
            budget = min(budget, known_part)
        if known and known_part > budget + 1e-9:
            # The priced outputs are worth more than the inputs: scale them down together.
            for item, amount in known:
                bounds[item] = self.values[item] * budget / known_part
        changed = []
        for item, bound in bounds.items():
            bound = bound if bound < 1 else float(int(bound + 1e-9))
            current = self.values.get(item)
            if bound <= 0 or (current is not None and bound >= current - 1e-9):
                continue
            self.values[item] = bound
            self.reasons[item] = recipe["id"]
            changed.append(item)
        return changed

    def propagate(self, changed):
        queue = list(changed)
        steps = 0
        while queue and steps < 2_000_000:
            item = queue.pop()
            for index in self.uses.get(item, ()):
                steps += 1
                queue.extend(self.relax(index))

    def solve(self):
        # Start every table item at its table value; recipes can only lower it (raising is for the manual file).
        for item, value in self.table.items():
            if item not in self.fixed and item not in self.seedless:
                self.values[item] = float(value)
        changed = []
        for index in range(len(self.recipes)):
            changed.extend(self.relax(index))
        self.propagate(changed)
        return self.values, self.reasons


def solve(table, recipes, tags, fixed):
    return Solver(table, recipes, tags, fixed).solve()


def rounding(recipe):
    """ProjectE floors every value of one or more, so n ingredients can cost up to n less than their output."""
    return max(1.0, float(sum(count for _, count in recipe["in"] if count > 0)))


def drop_loop_sources(recipes, tags, values, table, fixed, recipe_reasons):
    by_id = {recipe["id"]: recipe for recipe in recipes}
    dropped = {}
    for recipe in recipes:
        if recipe["type"] in SKIPPED_TYPES:
            continue
        cost = recipe_cost(recipe, values, tags)
        if cost is None or cost <= 0:
            continue
        priced = [(item, amount) for item, amount in outputs(recipe) if values.get(item, 0) > 0]
        if sum(values[item] * amount for item, amount in priced) - cost < rounding(recipe):
            continue
        queue = [i for ingredient, _ in recipe["in"] for i in ingredient.split("|") if not i.startswith(("#", "fluid:"))]
        for ingredient, _ in recipe["in"]:
            for alternative in ingredient.split("|"):
                if alternative.startswith("#"):
                    queue.extend(tags.get(alternative[1:], []))
        seen = set()
        while queue:
            item = queue.pop()
            if item in seen or item not in table or fixed.get(item, 0) > 0 or values.get(item, 0) <= 0:
                continue
            seen.add(item)
            if item not in fixed:
                dropped.setdefault(item, recipe["id"])
            source = by_id.get(recipe_reasons.get(item))
            if source:
                queue.extend(i for ingredient, _ in source["in"] for i in ingredient.split("|") if not i.startswith(("#", "fluid:")))
    return dropped


def remaining_gains(recipes, tags, values, table):
    gains = []
    for recipe in recipes:
        if recipe["type"] in SKIPPED_TYPES:
            continue
        cost = recipe_cost(recipe, values, tags)
        if cost is None or cost <= 0:
            continue
        priced = [(item, amount) for item, amount in outputs(recipe) if values.get(item, 0) > 0]
        if not any(item in table for item, _ in priced) and not any(i.split("|")[0] in table for i, _ in recipe["in"]):
            continue
        made = sum(values[item] * amount for item, amount in priced)
        if made - cost >= rounding(recipe):
            gains.append((recipe["id"], float(cost), float(made)))
    return gains


def build():
    table, recipes, tags, manual, vanilla = load()
    for item in manual:
        if item.startswith(NEVER):
            raise SystemExit(f"{MANUAL.name}: {item} is never imported")
    fixed, fixed_reasons = fixed_values(table, tags, manual, vanilla)
    values, recipe_reasons = solve(table, recipes, tags, fixed)
    # A recipe that still gains makes a fixed-value item (a metal, a vanilla item, a manual value) from table items worth
    # less. Drop those table values, and the table values they were priced from, as PackValueFiller does in game.
    for _ in range(50):
        dropped = drop_loop_sources(recipes, tags, values, table, fixed, recipe_reasons)
        if not dropped:
            break
        for item, recipe in dropped.items():
            fixed[item] = 0.0
            fixed_reasons[item] = f"makes a fixed-value item at a profit through {recipe} (Tekxit's table: {table[item]})"
        values, recipe_reasons = solve(table, recipes, tags, fixed)
    corrections = {}
    for item in sorted(set(table) | set(manual)):
        if item.startswith(NEVER):
            continue
        value = 0.0 if fixed.get(item, 1) <= 0 else values.get(item, 0.0)
        emc = int(value + 1e-9) if value >= 1 - 1e-9 else 0
        if table.get(item) == emc:
            continue
        if item in fixed_reasons:
            why = fixed_reasons[item]
        elif item in recipe_reasons:
            why = f"cheapest recipe {recipe_reasons[item]} (Tekxit's table: {table[item]})"
        else:
            why = f"below one EMC (Tekxit's table: {table.get(item)})"
        corrections[item] = {"emc": emc, "why": why}
    document = {
        "comment": "Generated by scripts/tekxit4_pack_emc.py from Tekxit 4's Item Alchemy table, recipes and tags, and "
                   "scripts/emc/tekxit4-pack-manual.json. emc 0 drops the pack value. Do not edit by hand.",
        "values": corrections,
    }
    return document, values, recipes, tags, table


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("--check", action="store_true", help="fail if the corrections file is stale")
    parser.add_argument("--report", action="store_true", help="list recipes that still make more than they cost")
    args = parser.parse_args(argv)
    document, values, recipes, tags, table = build()
    text = json.dumps(document, indent=1, sort_keys=False) + "\n"
    if args.report:
        gains = remaining_gains(recipes, tags, values, table)
        for recipe, cost, made in sorted(gains, key=lambda g: g[1] - g[2])[:200]:
            print(f"gain {made - cost:>12.0f}  {recipe}  cost {cost:.0f} makes {made:.0f}")
        print(f"{len(gains)} recipes still gain")
    if args.check:
        if not OUTPUT.is_file() or OUTPUT.read_text(encoding="utf-8") != text:
            print(f"{OUTPUT.relative_to(ROOT)} is stale: run python3 scripts/tekxit4_pack_emc.py", file=sys.stderr)
            return 1
        print(f"{OUTPUT.relative_to(ROOT)}: {len(document['values'])} corrections, up to date")
        return 0
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(text, encoding="utf-8")
    print(f"wrote {OUTPUT.relative_to(ROOT)}: {len(document['values'])} corrections")
    return 0


if __name__ == "__main__":
    sys.exit(main())
