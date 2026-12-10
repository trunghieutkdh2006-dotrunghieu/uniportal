---
name: Academic SaaS
colors:
  surface: '#f7f9fb'
  surface-dim: '#d8dadc'
  surface-bright: '#f7f9fb'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f2f4f6'
  surface-container: '#eceef0'
  surface-container-high: '#e6e8ea'
  surface-container-highest: '#e0e3e5'
  on-surface: '#191c1e'
  on-surface-variant: '#45464f'
  inverse-surface: '#2d3133'
  inverse-on-surface: '#eff1f3'
  outline: '#767680'
  outline-variant: '#c6c5d0'
  surface-tint: '#4f5c8e'
  primary: '#000f3f'
  on-primary: '#ffffff'
  primary-container: '#172554'
  on-primary-container: '#808dc2'
  inverse-primary: '#b7c4fd'
  secondary: '#0051d5'
  on-secondary: '#ffffff'
  secondary-container: '#316bf3'
  on-secondary-container: '#fefcff'
  tertiary: '#121515'
  on-tertiary: '#ffffff'
  tertiary-container: '#272929'
  on-tertiary-container: '#8f9090'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#dce1ff'
  primary-fixed-dim: '#b7c4fd'
  on-primary-fixed: '#071747'
  on-primary-fixed-variant: '#374475'
  secondary-fixed: '#dbe1ff'
  secondary-fixed-dim: '#b4c5ff'
  on-secondary-fixed: '#00174b'
  on-secondary-fixed-variant: '#003ea8'
  tertiary-fixed: '#e2e2e2'
  tertiary-fixed-dim: '#c6c6c7'
  on-tertiary-fixed: '#1a1c1c'
  on-tertiary-fixed-variant: '#454747'
  background: '#f7f9fb'
  on-background: '#191c1e'
  surface-variant: '#e0e3e5'
typography:
  headline-lg:
    fontFamily: Inter
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg-mobile:
    fontFamily: Inter
    fontSize: 26px
    fontWeight: '700'
    lineHeight: 32px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Inter
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
    letterSpacing: -0.01em
  headline-sm:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 28px
  title-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 24px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '500'
    lineHeight: 20px
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1.5rem
  margin: 2rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.5rem
---

## Brand & Style

This design system establishes a refined, authoritative digital workspace tailored for higher education course registration. The brand personality balances administrative precision with student-centric approachability, evoking trust, clarity, and intellectual focus. 

Adopting a Corporate / Modern design approach, the interface emphasizes systematic organization, high scannability, and frictionless navigation. The visual hierarchy utilizes crisp surfaces and controlled contrast to minimize cognitive load during high-stakes academic planning.

## Colors

The color palette is anchored by deep navy (`#172554`) to convey institutional stability and authority. Vibrant royal blue (`#2563EB`) acts as the active functional accent, guiding user focus toward primary actions and interactive states. 

Surfaces are built upon a foundation of clean white (`#FFFFFF`) cards floating atop a pale, cool neutral background (`#F8FAFC`). This ensures optimal contrast and scannability for dense course catalogs and tabular schedules. Semantic colors utilize muted tones of amber, emerald, and crimson for registration statuses, capacity warnings, and prerequisite alerts.

## Typography

Typography relies on a clean, neutral sans-serif foundation optimized for readability across both dense data tables and expansive dashboards. Headings utilize tighter tracking and heavier weights to establish clear hierarchy, while body text maintains a generous x-height and comfortable line spacing to support extended reading sessions during course selection. 

Ensure line lengths for tabular data and descriptive text do not exceed 80 characters to maintain legibility.

## Layout & Spacing

The layout utilizes a structured 12-column fluid grid system paired with fixed maximum widths for desktop viewports, ensuring content remains anchored and readable on ultra-wide displays. 

Responsive adaptations:
- **Desktop (1024px+):** 2rem outer margins, 1.5rem gutters. Complex views utilize multi-pane layouts (e.g., catalog search on left, schedule builder on right).
- **Tablet (768px - 1023px):** 1.5rem outer margins, 1rem gutters. Secondary panes collapse into toggleable drawers or stack vertically.
- **Mobile (< 768px):** 1rem outer margins, 1rem gutters. Multi-column tables transform into stacked card layouts to preserve touch targets and prevent horizontal scrolling.

## Elevation & Depth

Visual hierarchy is established primarily through tonal layering and ambient shadows, reinforcing the interactive state of cards, modals, and sticky navigation bars. 

Surfaces are divided into three distinct elevation tiers:
- **Base:** The pale background canvas (`#F8FAFC`).
- **Surface Layer (Cards):** Pure white cards (`#FFFFFF`) elevated with subtle, diffused shadows (`0 1px 3px rgba(23, 37, 84, 0.08), 0 1px 2px rgba(23, 37, 84, 0.04)`) to lift interactive items off the canvas.
- **Overlay Layer (Modals, Dropdowns):** Prominent elevation using layered shadows (`0 10px 25px -3px rgba(23, 37, 84, 0.1), 0 4px 6px -2px rgba(23, 37, 84, 0.05)`) paired with a light backdrop blur to maintain contextual awareness.

## Shapes

A rounded shape language with a moderate radius (`0.5rem` for base elements, `1rem` for cards, and `1.5rem` for containers) softens the corporate structure of the application. This friendly geometry reduces visual rigidity while maintaining the professional precision required for academic administration. Interactive controls, form inputs, and buttons share a consistent radius to create a unified component ecosystem.

## Components

- **Buttons:** Primary actions utilize the vibrant blue fill (`#2563EB`) with white text and a rounded shape, transitioning to deep navy (`#172554`) on hover. Secondary buttons use transparent backgrounds with clean borders and dark navy text.
- **Chips & Badges:** Compact, pill-shaped indicators used for course attributes (e.g., "Prerequisite Required", "Gen Ed", "Waitlisted"). They feature soft background tints paired with high-contrast text.
- **Lists & Data Tables:** Structured with alternating row tints or clean dividers. Table headers use sticky positioning with bold, small-caps labels for scannability.
- **Checkboxes & Radio Buttons:** Custom-styled with deep navy check states and smooth focus rings to ensure accessibility during rapid course selection.
- **Input Fields:** Rounded containers with high-contrast placeholder text, featuring clear active states with vibrant blue focus borders and subtle shadow elevation.
- **Cards:** White surfaces featuring course details, meeting times, and credit weights. Cards elevate slightly on hover to indicate clickability.
- **Schedule Grid (Specialized):** A calendar-based component featuring color-coded time blocks for enrolled courses, conflict warnings, and open time slots.