import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ESLint } from 'eslint';
import { fontFamilyLiterals, webCssProblems } from './check-web-gate.mjs';

test('a font-family literal fails, a token reference does not', () => {
  assert.deepEqual(fontFamilyLiterals('a { font-family: Arial; }\nb { font-family: var(--font-sans); }\nc{font-family:"X",serif}'),
    [{ line: 1, value: 'Arial' }, { line: 3, value: '"X",serif' }]);
  assert.deepEqual(fontFamilyLiterals('a { --font-family-x: 1; }'), []);
});

test('the real CSS has no font-family literal outside tokens.css', () => {
  assert.deepEqual(webCssProblems(), []);
});

const lint = async (path, code) => {
  const [result] = await new ESLint().lintText(code, { filePath: path });
  return result.messages.filter((m) => m.ruleId === 'no-restricted-syntax').length;
};
const page = 'apps/web/src/NewPage.tsx';

test('raw controls, svg and a-as-button fail in a page file', async () => {
  for (const jsx of ['<button />', '<input />', '<select />', '<textarea />', '<dialog />', '<svg />', '<a onClick={f}>x</a>', '<a href="#" role="button">x</a>']) {
    assert.equal(await lint(page, `export const X = () => ${jsx};`), 1, jsx);
  }
});

test('real links, ui/ files and font tokens pass; a fontFamily literal fails', async () => {
  assert.equal(await lint(page, 'export const X = () => <a href="/x" onClick={f}>x</a>;'), 0);
  assert.equal(await lint('apps/web/src/ui/Button.tsx', 'export const X = () => <button />;'), 0);
  assert.equal(await lint(page, 'export const X = () => <p style={{ fontFamily: "var(--font-sans)" }} />;'), 0);
  assert.equal(await lint(page, 'export const X = () => <p style={{ fontFamily: "Arial" }} />;'), 1);
});
