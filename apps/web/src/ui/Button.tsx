import { useId, type ReactNode, type Ref } from 'react';
import { Button as AriaButton, Link as AriaLink, type ButtonProps as AriaButtonProps } from 'react-aria-components';
import { Icon, type IconName } from './Icon.tsx';

export interface ButtonProps extends Omit<AriaButtonProps, 'className'> {
  /** primary: the one main action of a form or panel; quiet: inline, text-like; danger: destructive. */
  variant?: 'primary' | 'secondary' | 'quiet' | 'danger' | undefined;
  /** To move focus back to the button, e.g. after a form it opened closes. */
  ref?: Ref<HTMLButtonElement>;
  /** An icon before the label (ADR 0018); the label stays. */
  icon?: IconName | undefined;
  /** small: an action inside a row or list item (still 32 px tall). */
  size?: 'small' | undefined;
  /** Why the button is disabled, as text next to it (at most two lines), where that is not obvious. Shown only while `isDisabled`. */
  disabledReason?: string | undefined;
}

/**
 * While its action runs, pass `isPending` (not `isDisabled`): the button keeps focus, ignores presses,
 * and screen readers hear that it's busy. A disabled button would drop keyboard focus to the page.
 */
export function Button({ variant = 'secondary', size, className, icon, children, disabledReason, ...props }: ButtonProps & { className?: string }) {
  const reasonId = useId();
  const reason = props.isDisabled && disabledReason ? disabledReason : undefined;
  const describedBy = [props['aria-describedby'], reason && reasonId].filter(Boolean).join(' ') || undefined;
  return (
    <>
      <AriaButton {...props} {...(describedBy && { 'aria-describedby': describedBy })} className={['btn', `btn-${variant}`, size && `btn-${size}`, className].filter(Boolean).join(' ')}>
        {(state) => (
          <>
            {icon && <Icon name={icon} />}
            {typeof children === 'function' ? children(state) : children}
          </>
        )}
      </AriaButton>
      {reason && <span id={reasonId} className="btn-reason">{reason}</span>}
    </>
  );
}

/** A link that looks like a button: it goes somewhere (`href`) instead of doing something. */
export function LinkButton({ href, variant = 'secondary', size, icon, children }: {
  href: string; variant?: ButtonProps['variant']; size?: 'small' | undefined; icon?: IconName | undefined; children: ReactNode;
}) {
  return (
    <AriaLink href={href} className={['btn', `btn-${variant}`, size && `btn-${size}`].filter(Boolean).join(' ')}>
      {icon && <Icon name={icon} />}
      {children}
    </AriaLink>
  );
}
