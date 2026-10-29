---
name: AATT Mobile Design System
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
  on-surface-variant: '#3f4850'
  inverse-surface: '#2d3133'
  inverse-on-surface: '#eff1f3'
  outline: '#707881'
  outline-variant: '#bfc7d2'
  surface-tint: '#006398'
  primary: '#006194'
  on-primary: '#ffffff'
  primary-container: '#007bb9'
  on-primary-container: '#fdfcff'
  inverse-primary: '#93ccff'
  secondary: '#565e74'
  on-secondary: '#ffffff'
  secondary-container: '#dae2fd'
  on-secondary-container: '#5c647a'
  tertiary: '#825100'
  on-tertiary: '#ffffff'
  tertiary-container: '#a36700'
  on-tertiary-container: '#fffbff'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#cce5ff'
  primary-fixed-dim: '#93ccff'
  on-primary-fixed: '#001d31'
  on-primary-fixed-variant: '#004b73'
  secondary-fixed: '#dae2fd'
  secondary-fixed-dim: '#bec6e0'
  on-secondary-fixed: '#131b2e'
  on-secondary-fixed-variant: '#3f465c'
  tertiary-fixed: '#ffddb8'
  tertiary-fixed-dim: '#ffb95f'
  on-tertiary-fixed: '#2a1700'
  on-tertiary-fixed-variant: '#653e00'
  background: '#f7f9fb'
  on-background: '#191c1e'
  surface-variant: '#e0e3e5'
typography:
  display-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 56px
    fontWeight: '800'
    lineHeight: 64px
    letterSpacing: -0.03em
  display-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 44px
    fontWeight: '700'
    lineHeight: 52px
    letterSpacing: -0.025em
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
    letterSpacing: -0.015em
  headline-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 28px
    letterSpacing: -0.01em
  title-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 24px
    letterSpacing: -0.005em
  body-lg:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '400'
    lineHeight: 28px
    letterSpacing: 0em
  body-md:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '400'
    lineHeight: 22px
    letterSpacing: 0em
  body-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
    letterSpacing: 0.005em
  label-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '500'
    lineHeight: 20px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.02em
  spec-num:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '500'
    lineHeight: 20px
    letterSpacing: 0em
  price-hero:
    fontFamily: Plus Jakarta Sans
    fontSize: 36px
    fontWeight: '700'
    lineHeight: 44px
    letterSpacing: -0.02em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1.5rem
  margin: 2.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.5rem
---

## Brand & Style

The design system establishes a high-precision, tech-forward, and premium digital storefront for flagship smartphones and accessories. It combines the clean, architectural restraint of modern Scandinavian consumer tech with the kinetic vibrancy of modern digital commerce. 

The aesthetic is characterized by:
- **Atmospheric Clarity:** Crisp white viewports, subtle cool slate structural surfaces, and luminous sky-blue optical accents that project an airy, state-of-the-art atmosphere.
- **Precision Commerce:** Strict typographic hierarchy, tabular numeric data for technical specs, and calibrated micro-interactions that communicate reliability, performance, and immediate responsiveness.
- **Tactile Softness:** Fluid transitions, softly curved modules (16px–24px radii), and delicate ambient shadows that evoke smooth glass hardware finishes and ergonomic smartphone chassis.

## Colors

The color architecture is built for extreme readability, intuitive feedback, and subtle high-tech radiance.

### Functional Roles
- **Primary Electric Range (`#0284C7` & `#38BDF8`):** Used for focal interactive points, selected configuration pills, progress rings, and focused input indicators. Soft pastel blue (`#AEE2FF`) provides airy tint backgrounds for system highlights and promotional tag fills.
- **Secondary Base (`#0F172A` & `#1E293B`):** Acts as the foundational typography color and the default high-contrast fill for primary transactional buttons ("Buy Now", "Pre-order"), anchoring conversion elements with authoritative presence.
- **Accent & Badging (`#F59E0B`, `#FEF08A`, `#FFEF91`):** Reserved exclusively for rating metrics, VIP tiers, trade-in values, and student/carrier incentive tags. Always balanced with `#78350F` text to pass strict WCAG AAA contrast requirements.
- **Surfaces & Borders:** Baseline canvas sits on `#FFFFFF`, layered with structural card containers in `#F8FAFC`, inactive states in `#F1F5F9`, and borders calibrated at hairline `#E2E8F0`.

## Typography

The type scale pairs **Plus Jakarta Sans** for expressive, modern headings with **Inter** for dense technical body and tabular specification details.

- **Tabular Numerics:** All currency, installment rates, RAM/storage capacities, battery milliampere-hours, and camera sensor measurements must explicitly enable OpenType features `font-feature-settings: "tnum" 1, "cv05" 1` to guarantee rigid vertical alignment across comparison tables and spec cards.
- **Optical Kerning:** Display and hero headline roles use tight, negative tracking (`-0.02em` to `-0.03em`) to deliver modern gadget branding presence. Small labels and badging tokens use open letter-spacing (`+0.01em` to `+0.02em`) for legibility against pastel backings.

## Layout & Spacing

The layout is built for high-density desktop browsing with an expansive 12-column grid capped at a maximum width of `1440px`.

- **Layout Structure:** 12 columns with a fixed `1.5rem` (24px) gutter and a flexible outer viewport margin of `2.5rem` (40px) minimum.
- **Rhythm:** Multiples of 4px and 8px govern all layout flows. Inner component nesting uses `space-xs` (4px) and `space-sm` (8px), card container padding adheres strictly to `space-lg` (24px), and section block separation scales across `space-xl` (40px) through 80px intervals.
- **Specification Grids:** Product detail page (PDP) comparison rows lock strictly into uniform sub-grid columns allowing side-by-side spec alignment without vertical jitter.

## Elevation & Depth

Visual hierarchy is maintained through soft atmospheric tinting, ultra-low opacity slate shadows, and crisp surface borders.

- **Surface Level 0 (Canvas):** Pure `#FFFFFF` ground layer.
- **Surface Level 1 (Card & Module Foundation):** `#F8FAFC` fill coupled with a 1px solid border in `#E2E8F0`. Shadow: `0 1px 3px 0 rgba(15, 23, 42, 0.04), 0 1px 2px -1px rgba(15, 23, 42, 0.03)`.
- **Surface Level 2 (Floating Overlays & Cart Drawer):** Pure `#FFFFFF` fill with border `#E2E8F0`. Shadow: `0 10px 25px -5px rgba(15, 23, 42, 0.08), 0 8px 10px -6px rgba(15, 23, 42, 0.04)`.
- **Surface Level 3 (Active Focus & Device Comparison Docks):** Backdrop filter `blur(12px)` over `rgba(255, 255, 255, 0.88)` with a 1px stroke of `rgba(226, 232, 240, 0.8)` and deep soft projection: `0 20px 30px -10px rgba(2, 132, 199, 0.08), 0 1px 3px 0 rgba(15, 23, 42, 0.05)`.
- **Hover Transitions:** Interactive cards lift via `transform: translateY(-2px)` accompanied by an intensified dual shadow tinted with subtle sky blue (`rgba(56, 189, 248, 0.12)`). Transitions are set to `200ms cubic-bezier(0.16, 1, 0.3, 1)`.

## Shapes

The interface embraces a sleek, hyper-ergonomic curvature matching modern flagship hardware:

- **Pills & Selectors (`9999px`):** Applied to specification pills, trade-in selectors, filter buttons, search bars, and floating utility badges.
- **Containers & Product Cards (`1rem` to `1.5rem`):** Product summary cards, modal overlays, and spec comparison blocks use `rounded-xl` (16px) or `rounded-2xl` (24px) corners to provide clean architectural division without sharp boundaries.
- **Controls & Checkboxes (`0.375rem` to `0.5rem`):** Inputs and compact form controls retain a cohesive `rounded-lg` (8px) profile for geometric balance.

## Components

### Buttons
- **Primary (Transactional):** High-contrast deep navy fill (`#0F172A`), text `#FFFFFF`, font `label-md`. Rounded `9999px`. Hover shifts background to `#1E293B` with `transform: translateY(-1px)`.
- **Secondary (Action / Add-on):** Electric sky border (`#38BDF8`), fill `#FFFFFF`, text `#0284C7`. On hover, background shifts to `#F0F9FF`.
- **Tertiary / Soft Action:** Fill `#AEE2FF` at 35% opacity, text `#0284C7`, borderless. Hover elevates fill opacity to 60%.

### Product Cards
- Built on a base of `#FFFFFF` with a 1px `#E2E8F0` border and `rounded-2xl` (24px) corners.
- Contains an elevated photo staging well (`#F8FAFC`), an absolute-positioned top badge cluster (e.g., "5G", "Trade-in Offer"), a bold device title in `headline-sm`, tabular pricing with sub-tier carrier monthly breakdown, and a persistent inline swatch selector.
- On hover, the border transitions to `#38BDF8` with a 4px ambient blue card halo.

### Specification Chips & Configuration Pills
- **Storage/Memory Selectors:** Unselected states feature `#FFFFFF` background, `#E2E8F0` border, and `#1E293B` text. Selected states switch to a solid `#0284C7` border with a `#F0F9FF` surface fill, accompanied by a checkmark indicator.
- **Hardware Spec Chips:** Compact pill chips (`space-xs` vertical, `space-sm` horizontal) with `#F1F5F9` background, `#475569` text, and tabular font settings displaying chipset models, screen refresh rates (e.g., "120Hz LTPO"), and charging wattages.

### Input Fields & Search Bars
- Global search input utilizes an elongated pill shape (`rounded-full`), `#F8FAFC` fill, inset search icon in `#64748B`, and placeholder in `#94A3B8`.
- Focus state activates an outline with `2px solid #38BDF8` and an ambient glow of `0 0 0 4px rgba(56, 189, 248, 0.15)`, transitioning the background to pure `#FFFFFF`.

### Badges & Ratings
- **VIP & Promotional Badges:** Soft yellow gold fill (`#FEF08A`), text `#78350F`, `rounded-full` with `0.25rem` padding.
- **Review Rating Clusters:** Numeric value rendered in `spec-num` adjacent to star icons filled in `#F59E0B`.

### Device Comparison Widget
- Sticky dock floating at bottom-center of viewport. Frosted glass finish (`rgba(255, 255, 255, 0.85)` + `backdrop-filter: blur(16px)`), bounded by `rounded-2xl`, retaining thumbnail slots for up to 3 devices with animated clear/compare actions.