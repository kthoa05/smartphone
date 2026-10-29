---
name: Violet Reserve
colors:
  surface: '#faf8ff'
  surface-dim: '#d2d9f4'
  surface-bright: '#faf8ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f2f3ff'
  surface-container: '#eaedff'
  surface-container-high: '#e2e7ff'
  surface-container-highest: '#dae2fd'
  on-surface: '#131b2e'
  on-surface-variant: '#4a4455'
  inverse-surface: '#283044'
  inverse-on-surface: '#eef0ff'
  outline: '#7b7487'
  outline-variant: '#ccc3d8'
  surface-tint: '#732ee4'
  primary: '#630ed4'
  on-primary: '#ffffff'
  primary-container: '#7c3aed'
  on-primary-container: '#ede0ff'
  inverse-primary: '#d2bbff'
  secondary: '#5d5d67'
  on-secondary: '#ffffff'
  secondary-container: '#e3e1ed'
  on-secondary-container: '#64636d'
  tertiary: '#4f4d5e'
  on-tertiary: '#ffffff'
  tertiary-container: '#676577'
  on-tertiary-container: '#e7e4f8'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#eaddff'
  primary-fixed-dim: '#d2bbff'
  on-primary-fixed: '#25005a'
  on-primary-fixed-variant: '#5a00c6'
  secondary-fixed: '#e3e1ed'
  secondary-fixed-dim: '#c7c5d1'
  on-secondary-fixed: '#1a1b23'
  on-secondary-fixed-variant: '#46464f'
  tertiary-fixed: '#e4e0f5'
  tertiary-fixed-dim: '#c7c4d8'
  on-tertiary-fixed: '#1b1a29'
  on-tertiary-fixed-variant: '#464555'
  background: '#faf8ff'
  on-background: '#131b2e'
  surface-variant: '#dae2fd'
typography:
  display-hero:
    fontFamily: Inter
    fontSize: 34px
    fontWeight: '800'
    lineHeight: 40px
    letterSpacing: -0.03em
  headline-lg:
    fontFamily: Inter
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 34px
    letterSpacing: -0.025em
  headline-md:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '700'
    lineHeight: 28px
    letterSpacing: -0.02em
  headline-sm:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
    letterSpacing: -0.015em
  body-lg:
    fontFamily: Inter
    fontSize: 17px
    fontWeight: '400'
    lineHeight: 24px
    letterSpacing: -0.01em
  body-md:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '400'
    lineHeight: 21px
    letterSpacing: -0.005em
  body-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
    letterSpacing: 0em
  label-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 22px
    letterSpacing: -0.01em
  label-md:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '600'
    lineHeight: 18px
    letterSpacing: 0.01em
  label-caps:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '700'
    lineHeight: 14px
    letterSpacing: 0.06em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1.25rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style

This design system embodies the polished restraint and tactile delight of Apple's Human Interface Guidelines, tailored specifically for high-conversion native subscription flows and premium paywalls. Designed natively for a 390px mobile viewport, it conveys clarity, effortless luxury, and immediate value perception.

The design movement combines **HIG-Inspired Native Modernism** with subtle **Glassmorphism**:
- Generous breathing room with deliberate vertical pacing.
- Crisp separation of tiers through pure white floating surfaces over soft tinted backdrops.
- Vibrant, energetic purple accents serving exclusively as high-signal conversion drivers, badges, and selected states.
- High-fidelity haptic feedback metaphors paired with fluid motion curves.

## Colors

The palette balances clinical precision with an energetic royal violet accent:

- **Primary (`#7C3AED`)**: Electric Royal Purple. Reserved strictly for primary call-to-actions, active plan checkmarks, selected tier borders, and premium value tags.
- **Secondary (`#F5F3FF`)**: Soft Lilac Tint. Used for full-bleed page backgrounds, subtle card highlight fills, and active button underlays.
- **Tertiary (`#EDE9FE`)**: Lavender Border Tint. Serves as the high-affinity divider and border color for active or highlighted subscription tiers.
- **Neutral (`#0F172A`)**: Deep Slate. Provides high-contrast, razor-sharp legibility for headlines, body copy, and iconography without the starkness of pure black.

Supporting Functional Roles:
- **Surface Canvas**: `#F8FAFC` to `#F5F3FF` soft vertical wash.
- **Card Base**: `#FFFFFF` (Pure White) with 100% opacity to pop off the container.
- **Muted Text / Secondary Labels**: `#64748B` (Slate 500) and `#94A3B8` (Slate 400).
- **Success / Best Value Fill**: `#10B981` (Emerald) or `#7C3AED` with pure white contrast text.

## Typography

Typography relies on **Inter** configured with tight Apple-inspired optical tracking. 

- **Display & Headlines**: Heavyweights (Bold / ExtraBold) command instant attention in the top 30% of the screen. Tight letter-spacing prevents awkward line-breaks on compact 390px screens.
- **Body & Value Props**: Optimized for quick scanning during evaluation. `body-lg` at 17pt matches the iOS standard body scale for native parity.
- **Pricing & Callouts**: Numerical pricing figures utilize tabular figures (`tnum`) to keep digits aligned across monthly and annual comparison tiers.
- **Micro-labels**: `label-caps` is utilized for "MOST POPULAR", "SAVE 50%", and trial countdown badges.

## Layout & Spacing

Built strictly around an **8pt spatial cadence** (4pt half-steps for micro-alignments):

- **Target Viewport**: Optimized baseline for standard iOS devices (390px × 844px), scaling gracefully across 375px through 430px devices.
- **Margins & Safe Areas**: 20px (`1.25rem`) fixed outer margins ensure comfortable thumb reach and prevent edge collisions. Top and bottom margins dynamically clear iOS status bars and home indicator bars (44pt top safe area, 34pt bottom safe area).
- **Vertical Stack**: Paywalls use a disciplined single-column vertical stack:
  1. Header dismiss / restore bar (height: 48px).
  2. Hero graphic or illustrative value reel (max-height: 240px).
  3. Feature entitlement checklist (vertical gap: `space-sm` / 8px).
  4. Plan selector cluster (vertical gap: `space-md` / 16px).
  5. Sticky bottom bar anchoring CTA, trial terms, and Apple App Store legal links.

## Elevation & Depth

Visual hierarchy uses **tonal layer separation** paired with **ambient, color-tinted shadows**:

- **Canvas Base (Level 0)**: `#F5F3FF` soft lavender ground.
- **Unselected Cards (Level 1)**: Pure `#FFFFFF` resting on canvas with a whisper-light ambient drop: `0px 4px 16px -2px rgba(15, 23, 42, 0.04)`. Border: 1.5px solid `rgba(226, 232, 240, 0.8)`.
- **Selected Plan Tier (Level 2)**: Elevated pure `#FFFFFF` with a violet-cast glow: `0px 12px 28px -4px rgba(124, 58, 237, 0.16)`. Border: 2px solid `#7C3AED`.
- **Floating Bottom Bar / Dismiss Icons**: Backdrop-filter blur `16px` with `rgba(255, 255, 255, 0.82)` background, separated by a crisp 0.5px hairline border (`rgba(15, 23, 42, 0.08)`).
- **Primary CTA Button**: Subtle diffused shadow matching the button fill: `0px 8px 20px -2px rgba(124, 58, 237, 0.35)`.

## Shapes

The system relies on generous, continuous iOS squircle-style corner radiuses:

- **Subscription Cards**: 20px (`1.25rem`) corner radius for high tactile friendliness and prominent containment.
- **Primary Buttons**: 16px (`1rem`) corner radius, creating a comfortable thumb target without becoming fully pill-shaped.
- **Feature Icons & Badges**: 12px (`0.75rem`) for feature glyph containers; full pill (`9999px`) for contextual micro-badges (e.g., "SAVE 65%").
- **Modal Sheets**: 28px top corner radius when paywall is presented as an interactive sheet.

## Components

### Plan Selector Cards
- **Base Style**: Pure white surface, 20px radius, 16px padding.
- **Selected State**: Outlined in 2px `#7C3AED`, background includes a 3% `#7C3AED` tint. Contains a radio checkmark on the right edge filled with `#7C3AED` and a white check icon.
- **Unselected State**: 1.5px border `#E2E8F0`, neutral slate text, radio circle hollow with 1.5px `#CBD5E1` stroke.
- **Badges**: Floating pill overlapping the top-right card border, filled with `#7C3AED` text in pure white `label-caps`.

### Primary Action Button (CTA)
- **Height**: 54px min-height to guarantee an accessible hit state.
- **Background**: `#7C3AED`. Active/pressed state scales slightly down (`transform: scale(0.98)`) with background darkening to `#6D28D9`.
- **Typography**: `label-lg`, pure white text, centered.
- **Secondary Subtitle**: Optional 12pt line underneath CTA ("7 days free, then $49.99/yr. Cancel anytime.") in `#64748B`.

### Feature Checklist
- **Row Architecture**: Horizontal row, 12px gap, 10px vertical padding.
- **Leading Element**: 24px circular container with `#EDE9FE` background enclosing a `#7C3AED` 14px checkmark icon.
- **Typography**: `body-md` in `#0F172A` with key benefits highlighted in SemiBold weight.

### Close & Restore Header
- **Dismiss Button**: 32px circular button placed 16px from top-trailing corner. Background `rgba(15, 23, 42, 0.05)`, housing a `#64748B` cross icon.
- **Restore Purchases**: Plain text button in leading or trailing navigation slot, `body-sm` in `#64748B`, active opacity `0.6`.

### Terms & Legal Footer
- Center-aligned text block at screen bottom, 11px font size, `#94A3B8`.
- Hyperlinks ("Terms of Service", "Privacy Policy") underline or bolded in `#64748B` with a minimum 44pt touchable bounding box.