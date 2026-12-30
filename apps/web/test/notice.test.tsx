// The web Notice (FAH-1062, docs/design/components.md row 10): four levels, each with its own icon shape; only danger is
// an alert, the others are read politely through the page's live region.
import { render } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Notice } from '../src/ui/index.ts';

const LEVELS = [
  ['info', 'lucide-info', null],
  ['success', 'lucide-circle-check', null],
  ['warning', 'lucide-triangle-alert', null],
  ['danger', 'lucide-octagon-alert', 'alert'],
] as const;

describe('Notice', () => {
  for (const [tone, icon, role] of LEVELS) {
    it(`${tone} shows ${icon} and ${role ? `has role ${role}` : 'has no alert role'}`, () => {
      const { container } = render(<Notice tone={tone}>Something happened</Notice>);
      const notice = container.querySelector(`.notice-${tone}`)!;
      expect(notice).toBeTruthy();
      expect(notice.querySelector('svg')!.classList.contains(icon)).toBe(true);
      expect(notice.getAttribute('role')).toBe(role);
    });
  }
});
