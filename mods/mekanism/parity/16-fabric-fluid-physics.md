## Fabric: entity physics in Mekanism fluids

Forge applies each fluid's `FluidType` to entities: swimming, drowning, current pushing, the fall distance modifier,
extinguishing, boating and the path types. Vanilla Fabric only does this for water and lava. On Fabric, Mekanism's
fluids are `mekanism.common.fluid.MekanismFlowingFluid`s whose properties are a Mekanism-owned
`FluidDeferredRegister.MekanismFluidType` (no Forge `FluidType` and no fluid type registry). Nothing in vanilla or
Fabric API applies those properties to entities, so on its own an entity walked through brine, heavy water or any
other Mekanism fluid as if it were air.

The Fabric JAR now bundles the workspace's [Fluid Physics](../../fluidphysics/README.md) library (mod id
`fluidphysics`, MIT) jar-in-jar and depends on it. After registration, `ports.mekanism.fabric.FabricFluids`
registers every `MekanismFlowingFluid` source of the loaded Mekanism modules, with its flowing form, using the values of
its `MekanismFluidType`: the properties upstream's `FluidDeferredRegister` gave Forge. That covers the
core fluids and Generators' bioethanol, deuterium, fusion fuel and tritium; Tools and Additions register no fluids.
The same pass registers each fluid's name, fill and empty sounds, light level, temperature, viscosity (Forge's 1000 for
water scaled to Fabric's `FluidConstants.WATER_VISCOSITY`) and lighter-than-air flag with Fabric's
`FluidVariantAttributes`, where Mekanism's own code and other Fabric mods read them.

| Property | Every Mekanism fluid (the defaults of Forge's `FluidType.Properties`, kept by `MekanismFluidType.Properties`) |
| --- | --- |
| `canSwim` | true |
| `canDrown` | true |
| `canPushEntity` | true |
| `motionScale` | 0.014 |
| `fallDistanceModifier` | 0.5 |
| `canExtinguish` | false |
| `supportsBoating` | false |
| `pathType` | `WATER` |
| `adjacentPathType` | `WATER_BORDER` |

`canDrown` defaults to true, as in Forge 1.19.2. `IForgeEntity`'s per-type queries (still on the Forge API mirror until
step 8 of the native rewrite) measure non-vanilla fluids in the entity's bounding box, so the hydrostatic repulsor's
swim boost sees Mekanism fluids. The MekaSuit breathing unit and geothermal generator group the fluids around the player
by source fluid instead of fluid type, read water as `Fluids.WATER`, and read temperatures from `FluidVariantAttributes`.

Tests: `FluidEntityGameTests` runs on both loaders. A cow under brine loses air and, sprinting, takes the swimming
pose; the fluid at its feet and its eyes is brine and it does not count as in water or lava; flowing brine pushes a zombie; brine scales
the fall distance by 0.5; and brine has the `WATER` path type. `FabricFluidPhysicsGameTests` is Fabric only: every
core and Generators fluid, still and flowing, is registered with its type's physics and Fabric fluid attributes, and a development-only fluid whose
type turns swimming, drowning and pushing off does not drown, swim or push and has the path type its type gives.

Limits, from the library: Forge's `canHydrate` and item bobbing are not applied on Fabric (`canConvertToSource` is
applied by `MekanismFlowingFluid` and the bucket sounds through `FluidVariantAttributes`), `canExtinguish` only puts out entities, and the path types do not depend on the entity or on whether the
block can be fluid-logged. See the library's README for the full list.
