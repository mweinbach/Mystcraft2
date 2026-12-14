# Gridwright contributor instructions

Read [DESIGN.md](DESIGN.md) before adding or changing blocks, items, textures, models,
animations or screens. It records the approved visual direction and how to extend it.

- Use original native 128x128 textures and compact 3D forms where they explain the block's function.
  Reuse the shared materials and symbols in the design guide when extending a family.
- A model change must account for selection, collision, support, interaction and light occlusion.
  A resource-pack preview alone does not implement those behaviors.
- **Fabric only.** Gridwright is a Fabric mod; Forge support was removed. Do not add Forge source
  sets, builds or adapters. Build, test and verify on Fabric.
- Keep gameplay and assets in `src/main` behind `Platform`. Follow the repository's clean-room
  rules, attribution requirements and Gridwright verification commands in the root `AGENTS.md`.
- Keep proposed art distinct from installed assets. Update the design guide when a new family
  establishes a reusable pattern, and keep the preview's implementation status accurate.
