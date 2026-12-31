// A disabled control says why, as text (FAH-1065, docs/design/components.md rows 2 and 7).
import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Button, PasswordField, TextField } from '../src/ui/index.ts';

describe('Button disabledReason', () => {
  it('a disabled button shows the reason and links it with aria-describedby', () => {
    render(<Button isDisabled disabledReason="Nothing to send.">Send</Button>);
    const reason = screen.getByText('Nothing to send.');
    const button = screen.getByRole('button', { name: 'Send' });
    expect(button.getAttribute('aria-describedby')).toBe(reason.id);
    expect(reason.id).not.toBe('');
  });

  it('an enabled button shows no reason and no link', () => {
    render(<Button disabledReason="Nothing to send.">Send</Button>);
    expect(screen.queryByText('Nothing to send.')).toBeNull();
    expect(screen.getByRole('button', { name: 'Send' }).getAttribute('aria-describedby')).toBeNull();
  });

  it('a disabled button without a reason adds nothing', () => {
    render(<Button isDisabled>Send</Button>);
    expect(screen.getByRole('button', { name: 'Send' }).getAttribute('aria-describedby')).toBeNull();
  });
});

describe('TextField disabledReason', () => {
  it('a disabled field shows the reason as its description; an enabled one does not', () => {
    const { rerender } = render(<TextField label="Name" isDisabled disabledReason="Pick a source first." />);
    const input = screen.getByRole('textbox', { name: 'Name' });
    expect(screen.getByText('Pick a source first.').id).toBe(input.getAttribute('aria-describedby'));
    rerender(<TextField label="Name" disabledReason="Pick a source first." />);
    expect(screen.queryByText('Pick a source first.')).toBeNull();
  });
});

describe('PasswordField disabledReason', () => {
  it('a disabled password field shows the reason as its description; an enabled one does not', () => {
    const { rerender } = render(<PasswordField label="Key" buttonItem="key" isDisabled disabledReason="Pick a source first." />);
    const input = document.querySelector('input')!;
    expect(screen.getByText('Pick a source first.').id).toBe(input.getAttribute('aria-describedby'));
    rerender(<PasswordField label="Key" buttonItem="key" disabledReason="Pick a source first." />);
    expect(screen.queryByText('Pick a source first.')).toBeNull();
  });
});
