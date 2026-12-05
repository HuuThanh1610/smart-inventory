# Design System — Smart Inventory WMS

## Visual Theme
Industrial operations desk. Fluorescent morning light, labeled aisles, high-contrast ink on paper-white. Color is for status and the current warehouse — never decoration.

## Color Palette & Roles (OKLCH)

Strategy: **Restrained**. Brand hue from seed 13.5° (signal red) as primary action only.

```css
:root {
  --bg: oklch(1.000 0.000 0);
  --surface: oklch(0.970 0.006 13.5);
  --ink: oklch(0.220 0.020 13.5);
  --muted: oklch(0.470 0.015 13.5);
  --primary: oklch(0.500 0.185 13.5);
  --primary-ink: oklch(1.000 0.000 0);
  --accent: oklch(0.400 0.080 245);
  --success: oklch(0.450 0.110 150);
  --warning: oklch(0.720 0.140 75);
  --danger: oklch(0.500 0.185 13.5);
  --sidebar: oklch(0.180 0.018 13.5);
  --sidebar-ink: oklch(0.960 0.010 13.5);
  --border: oklch(0.900 0.010 13.5);
}
```

Body text on `--bg` uses `--ink` (≥7:1). Primary buttons use white text on `--primary`.

## Typography
IBM Plex Sans (UI) + IBM Plex Mono (SKU, codes, bins). Fixed rem scale, ratio ~1.125. No display fonts in labels.

## Layout
App shell: 240px dark sidebar + topbar (warehouse switcher + user) + content. Tables first; modals only for create/edit. Density: compact Ant Design tables.

## Elevation
No nested cards. Surfaces separate by 1px `--border` and `--surface` fill. Modals sit above a dim overlay; dropdowns portal out of overflow containers.

## Components
Ant Design 5 for Table, Form, Modal, Select, Button. Custom: WarehouseSwitcher, PageHeader, StatusTag. Same button shape and form vocabulary on every screen.

## Motion
150–200ms opacity/translate on modal and switcher. Respect `prefers-reduced-motion`. No page-load choreography.
