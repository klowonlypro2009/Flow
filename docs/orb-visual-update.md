# Holographic Orb Visual Update

The previous orb relied mainly on static concentric strokes and a very subtle pulse. The updated `AnimatedOrbView` draws the orb at runtime using Android Canvas and shader primitives.

- Continuously rotating segmented energy arcs at different speeds and directions.
- Independent orbital light points to make movement perceptible at a glance.
- A layered radial-gradient plasma core and atmospheric halo.
- A moving scan line and a crisp centered FLOW wordmark.
- Density-independent drawing; no low-resolution raster orb asset.
- Animation lifecycle is tied to view attachment and window visibility to avoid animating while hidden.

The animation is visual only; it does not imply that voice or AI services are connected.
