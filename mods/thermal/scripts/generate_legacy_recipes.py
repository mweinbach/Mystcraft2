#!/usr/bin/env python3
"""Write the recipes of the Thermal Expansion / Thermal Foundation 1.12 legacy modules.

Each part of the port keeps its recipes in its own module under ``scripts/legacy_recipes/`` (one file per part, so
parts can be added without touching each other); every module defines ``generate(r)`` and adds recipes through the
``Recipes`` helper below. 1.12 ore dictionary names become ``forge:`` tags; PARITY.md lists every substitution.

    python3 mods/thermal/scripts/generate_legacy_recipes.py          # write
    python3 mods/thermal/scripts/generate_legacy_recipes.py --check  # verify the committed files are current
"""
from pathlib import Path
import importlib.util
import json
import sys

MOD = Path(__file__).resolve().parents[1]
DATA = MOD / 'src/main/resources/data'
MODULES = Path(__file__).resolve().parent / 'legacy_recipes'
NAMESPACES = ('thermalexpansion', 'thermalfoundation')


def tag(name):
    """A forge: tag ingredient ('ingots/lead')."""
    return {'tag': name if ':' in name else 'forge:' + name}


def item(name, namespace='thermalexpansion'):
    return {'item': name if ':' in name else f'{namespace}:{name}'}


def stack(name, count=1, nbt=None, namespace='thermalexpansion'):
    out = {'item': name if ':' in name else f'{namespace}:{name}'}
    if count != 1:
        out['count'] = count
    if nbt:
        out['nbt'] = nbt
    return out


def config(option, namespace='thermalexpansion'):
    """A load condition on a boolean legacy config option (TEConfig.addCondition)."""
    return {'condition': f'{namespace}:config', 'option': option}


def mod_loaded(mod_id):
    return {'condition': 'fabric:all_mods_loaded', 'values': [mod_id]}


def negate(condition):
    return {'condition': 'fabric:not', 'value': condition}


class Recipes:

    def __init__(self):
        self.recipes = {}

    def add(self, namespace, name, recipe, conditions=None):
        key = (namespace, name)
        if key in self.recipes:
            raise ValueError(f'Duplicate legacy recipe {namespace}:{name}')
        if conditions:
            recipe = {'fabric:load_conditions': list(conditions), **recipe}
        self.recipes[key] = recipe

    def shaped(self, namespace, name, result, pattern, key, conditions=None):
        self.add(namespace, name, {'type': 'minecraft:crafting_shaped', 'pattern': pattern, 'key': key, 'result': result}, conditions)

    def shapeless(self, namespace, name, result, *ingredients, conditions=None):
        self.add(namespace, name, {'type': 'minecraft:crafting_shapeless', 'ingredients': list(ingredients), 'result': result}, conditions)

    def bottler(self, namespace, name, ingredient, fluid, amount, result, energy, conditions=None):
        """A 1.12 Fluid Transposer fill as a Fluid Encapsulator (thermal:bottler) recipe."""
        self.add(namespace, name, {'type': 'thermal:bottler', 'ingredients': [ingredient, {'fluid': fluid, 'amount': amount}],
                                   'result': [result], 'energy': energy}, conditions)

    def raw(self, namespace, name, recipe, conditions=None):
        self.add(namespace, name, recipe, conditions)


def load_modules():
    modules = []
    for path in sorted(MODULES.glob('*.py')):
        if path.name.startswith('_'):
            continue
        spec = importlib.util.spec_from_file_location(f'legacy_recipes.{path.stem}', path)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        modules.append(module)
    return modules


def main():
    check = '--check' in sys.argv
    r = Recipes()
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    for module in load_modules():
        module.generate(r)
    status = 0
    for namespace in NAMESPACES:
        out = DATA / namespace / 'recipes'
        expected = {f'{name}.json': json.dumps(recipe, indent=2) + '\n' for (ns, name), recipe in sorted(r.recipes.items()) if ns == namespace}
        stale = [n for n, text in expected.items() if not (out / n).exists() or (out / n).read_text() != text]
        extra = sorted(p.name for p in out.glob('*.json') if p.name not in expected) if out.exists() else []
        if check:
            if stale or extra:
                print(f'{namespace} legacy recipes out of date: {stale + extra}. Run {Path(__file__).name}.', file=sys.stderr)
                status = 1
            else:
                print(f'PASS: {len(expected)} {namespace} legacy recipes current.')
            continue
        out.mkdir(parents=True, exist_ok=True)
        for n in stale:
            (out / n).write_text(expected[n])
        for n in extra:
            (out / n).unlink()
        print(f'{namespace}: wrote {len(stale)} of {len(expected)} recipes; removed {len(extra)}.')
    return status


if __name__ == '__main__':
    sys.exit(main())
