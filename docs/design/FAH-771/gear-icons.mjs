// Drawn for FAH-771 (F8): the Gear categories Lucide has no icon for. 24 x 24 grid, stroke 2 (set by the sheet), round caps and joins, no fill,
// 2 px padding, like Lucide. Proposal until the owner approves; compare with Lucide side by side (the "gearicons" screen of mockup.html).
// Each value is the SVG inner markup. Licence: the same as the repository (our own drawings, not copied from Lucide).
export const GEAR_ICONS = {
  'gear-regulator': '<circle cx="13" cy="12" r="8"/><ellipse cx="13" cy="12" rx="4.5" ry="2.2"/><path d="M5.2 9.5H3a1 1 0 0 0-1 1v3a1 1 0 0 0 1 1h2.2"/>',
  'gear-bcd': '<path d="M8 3 6 6v13a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V6l-2-3"/><path d="M8 3a4 4 0 0 0 8 0"/><path d="M12 10v11"/>',
  'gear-fins': '<path d="M9 3h6l.5 8 3 8.2a1 1 0 0 1-.9 1.3H6.4a1 1 0 0 1-.9-1.3L8.5 11z"/><path d="M10.5 13v6"/><path d="M13.5 13v6"/>',
  'gear-tank': '<path d="M8 21V10a4 4 0 0 1 8 0v11z"/><path d="M10.5 6.4V4.5h3v1.9"/><path d="M12 4.5V2.5"/><path d="M8 14h8"/>',
  'gear-wetsuit': '<path d="M15 2l5 3-2 4-2-1v14h-3.5v-8h-1v8H8V8L6 9 4 5l5-3a3 3 0 0 0 6 0z"/>',
  'gear-drysuit': '<path d="M15 2l5 3-2 4-2-1v14h-3.5v-8h-1v8H8V8L6 9 4 5l5-3a3 3 0 0 0 6 0z"/><path d="M8 10l8 3"/>'
};
