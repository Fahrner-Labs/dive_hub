// Lint rules (research note 2026-10-22-agent-guardrails): typescript-eslint's recommended rules and a cognitive
// complexity budget of 15 per function. Problems that existed on 2026-10-22 are in eslint-suppressions.json; only
// new ones fail. That file may only shrink (ADR 0023, amendment of 2026-10-22): after fixing one, run
// `pnpm lint --prune-suppressions`. Don't raise the budget to make something pass.
import js from '@eslint/js';
import sonarjs from 'eslint-plugin-sonarjs';
import tseslint from 'typescript-eslint';

export default tseslint.config(
  { ignores: ['**/node_modules/', '**/dist/', 'apps/web/test-results/', 'apps/web/review-output/', 'apps/web/e2e/.state/', 'apps/server/drizzle/', 'data/', 'samples/'] },
  {
    files: ['apps/*/src/**/*.{ts,tsx}', 'apps/*/test/**/*.{ts,tsx}', 'apps/web/e2e/**/*.ts', 'packages/*/src/**/*.ts'],
    extends: [js.configs.recommended, ...tseslint.configs.recommended],
    plugins: { sonarjs },
    rules: {
      'sonarjs/cognitive-complexity': ['error', 15],
      // TypeScript checks these itself (the typecheck step).
      'no-undef': 'off',
      'no-redeclare': 'off',
      // `_` marks a value that is deliberately unused.
      '@typescript-eslint/no-unused-vars': ['error', { argsIgnorePattern: '^_', varsIgnorePattern: '^_', caughtErrors: 'none' }],
    },
  },
  {
    // Web design gate (FAH-797): pages use the kit in apps/web/src/ui/, not raw controls, raw svg or font literals.
    // Fonts come from design/tokens.css; a CSS `font-family` literal is checked by scripts/check-web-gate.mjs.
    files: ['apps/web/src/**/*.tsx'],
    ignores: ['apps/web/src/ui/**'],
    rules: {
      'no-restricted-syntax': ['error',
        { selector: "JSXOpeningElement[name.name=/^(button|input|select|textarea|dialog)$/]", message: 'Use the kit component from apps/web/src/ui/ instead of a raw form control.' },
        { selector: "JSXOpeningElement[name.name='svg']", message: 'Use Icon from apps/web/src/ui/ (or put the data graphic in ui/) instead of a raw <svg>.' },
        { selector: "JSXOpeningElement[name.name='a']:not(:has(JSXAttribute[name.name='href'], JSXSpreadAttribute))", message: 'An <a> without href is a button: use the kit Button.' },
        { selector: "JSXOpeningElement[name.name='a']:has(JSXAttribute[name.name='role'][value.value='button'])", message: 'An <a role="button"> is a button: use the kit Button.' },
        { selector: "Property:matches([key.name='fontFamily'], [key.value=/^(fontFamily|font-family)$/]):not([value.value=/^var\\(--font-/])", message: 'Use a font token (var(--font-…)) from design/tokens.css.' },
        // The `font` shorthand as a string (a chart library's `font` option holding a variable is not CSS and passes).
        { selector: "Property:matches([key.name='font'], [key.value='font'])[value.type='Literal']:not([value.value=/var\\(--font-|^inherit$/])", message: 'Use a font token (var(--font-…)) from design/tokens.css.' },
      ],
    },
  },
);
