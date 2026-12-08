# FLOW design system

## Visual identity
Futuristic holographic blue/cyan on deep navy surfaces. Use restrained glow, strong contrast, and a clear hierarchy rather than dense decorative HUD elements.

## Core tokens
- Background: `#070B16`
- Surface: `#101A2B`
- Raised surface: `#16243A`
- Electric blue: `#168BFF`
- Holographic cyan: `#00E5FF`
- Soft cyan: `#80F0FF`
- Primary text: `#F2F7FF`
- Secondary text: `#91A6C2`

## Assistant states (future behavior)
Idle: subtle cyan; Listening: pulsing rings; Thinking: flowing/rotating light; Speaking: gentle synchronized animation; Offline: muted blue; Approval required: amber.

## Accessibility
Maintain readable contrast, scalable text, descriptive labels, and avoid motion that is required to understand state.

## Holographic assistant orb

The assistant orb is rendered with a custom Java `View` rather than a bitmap. Its live visual layers include a radial plasma core, rotating segmented energy arcs, orbital satellite lights, a moving scan line, and a centered FLOW wordmark. The animation runs only while the view is attached and visible, and is stopped when detached or hidden.
