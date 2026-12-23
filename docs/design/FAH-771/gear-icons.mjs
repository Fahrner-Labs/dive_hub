// Drawn for FAH-771 (F8): the Gear categories Lucide has no icon for. 24 x 24 grid, stroke 2 (set by the sheet), round caps and joins, no fill,
// 2 px padding, like Lucide. Proposal until the owner approves; compare with Lucide side by side (the "gearicons" screen of mockup.html).
// Each value is the SVG inner markup. Licence: the same as the repository (our own drawings, not copied from Lucide).
export const GEAR_ICONS = {
  'gear-regulator': '<rect x="3" y="3" width="6" height="9" rx="2"/><path d="M9 7h3a4 4 0 0 1 4 4"/><circle cx="16" cy="16" r="5"/><circle cx="16" cy="16" r="1.5"/>',
  'gear-bcd': '<path d="M8 3 6 6v13a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V6l-2-3"/><path d="M8 3a4 4 0 0 0 8 0"/><path d="M12 10v11"/>',
  'gear-wing': '<path d="M5 3a1 1 0 0 0-1 1v8a8 8 0 0 0 16 0V4a1 1 0 0 0-1-1h-3a1 1 0 0 0-1 1v8a3 3 0 0 1-6 0V4a1 1 0 0 0-1-1z"/>',
  'gear-backplate': '<path d="M8 3h8l2 4v11a3 3 0 0 1-3 3H9a3 3 0 0 1-3-3V7z"/><circle cx="12" cy="9" r="1"/><circle cx="12" cy="15" r="1"/>',
  'gear-tank': '<path d="M8 21V10a4 4 0 0 1 8 0v11z"/><path d="M10.5 6.4V4.5h3v1.9"/><path d="M12 4.5V2.5"/><path d="M8 14h8"/>',
  'gear-wetsuit': '<path d="M15 2l5 3-2 4-2-1v14h-3.5v-8h-1v8H8V8L6 9 4 5l5-3a3 3 0 0 0 6 0z"/>',
  'gear-drysuit': '<path d="M15 2l5 3-2 4-2-1v14h-3.5v-8h-1v8H8V8L6 9 4 5l5-3a3 3 0 0 0 6 0z"/><path d="M8 10l8 3"/>'
};
