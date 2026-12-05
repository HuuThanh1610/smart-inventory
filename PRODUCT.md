# Product

## Register

product

## Users

Warehouse operators working at a desk or on the floor: SUPER_ADMIN (company-wide), WAREHOUSE_MANAGER (one or more assigned warehouses), and WAREHOUSE_STAFF (assigned warehouses, day-to-day lookup). They switch warehouse context constantly and need to trust that they only see the sites they are allowed to work.

## Product Purpose

Smart Inventory is a multi-warehouse WMS. Phase 1 is the operating shell. Phase 2 adds inbound: draft/confirm purchase orders, receive into a RECEIVING dock (GRN + batch), then put away into STORAGE with suggested bins. Success is a manager receiving a PO at WH-HCM without leaking WH-HN stock.

## Brand Personality

Precise, industrial, unhurried. The interface should feel like a well-labeled warehouse aisle — high contrast, obvious actions, no decoration competing with the task.

## Anti-references

Generic SaaS cream dashboards, navy-and-gold “enterprise” skins, hero-metric marketing cards, and novelty form controls. This is an operations tool, not a landing page.

## Design Principles

- The selected warehouse is always visible and one click away.
- Tables and forms carry the work; chrome stays quiet.
- Permission boundaries are enforced, not merely hinted.
- Empty and error states tell the operator what to do next.
- Density over drama: more rows, fewer panels.

## Accessibility & Inclusion

WCAG AA contrast for body and form text, visible focus, keyboard-reachable tables and modals, and `prefers-reduced-motion` respected on transitions.
