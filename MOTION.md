# Viaggio motion language

## Design system

The studies share Material 3 Expressive motion. The shape, type and route treatments vary. These are observations from the prototype, not ratified product rules.

## Specs

### Follow the gate

- **Intent**: Keep the new gate recognisable while moving from an itinerary to the boarding details. Reverse the journey on return. Let the surrounding page recede rather than sliding a second landmark across the first.
- **Binding**: `Modifier.gateTransition`, `MaterialTheme.motionScheme.defaultEffectsSpec()` for bounds without overshoot, `MaterialTheme.motionScheme.fastEffectsSpec()` for opacity.
- **Tag**: `OBSERVED`

### Respond to pressure

- **Intent**: A touched surface gives a little, with the digits still upright. Release or cancel returns control immediately.
- **Binding**: `MaterialTheme.motionScheme.fastSpatialSpec()`
- **Tag**: `OBSERVED`

## Fallback

The standard controls and sheets use their Material defaults. Paired panes already show both ends of the route, so they omit the travelling gate. Opening the full-size gate board draws a route below the stationary digits as the artwork settles into place. The plane finishes at the edge of the rule and does not indicate live flight progress.

## Frequency map

Repeated tasks use press feedback or a local state change. Selected cover designs make one entrance. Nothing loops while a traveller reads.

## Gestures and haptics

Compose handles clicks, scrolling, toggle semantics and sheet dismissal. The app has no separate haptics setting.

## Reduced motion

Timed Compose transitions inherit the system duration scale. Scale disables its scroll-linked fold when system motion is off. Gate, boarding and tracking have static text cues. There is no in-app motion setting.
