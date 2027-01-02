import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ESLint } from 'eslint';
import { fontFamilyLiterals, webCssProblems } from './check-web-gate.mjs';

test('a font-family literal fails, a token reference does not', () => {
  assert.deepEqual(fontFamilyLiterals('a { font-family: Arial; }\nb { font-family: var(--font-sans); }\nc{font-family:"X",serif}'),
    [{ line: 1, value: 'Arial', property: 'font-family' }, { line: 3, value: '"X",serif', property: 'font-family' }]);
  assert.deepEqual(fontFamilyLiterals('a { --font-family-x: 1; }'), []);
});

test('a font shorthand naming a family fails, inherit and tokens do not (FAH-1100)', () => {
  assert.deepEqual(fontFamilyLiterals('a { font: 16px Arial; }\nb { font: inherit; }\nc { font: 1rem var(--font-sans); }\nd { font-size: 1px; }\ne { --font: x; }'),
    [{ line: 1, value: '16px Arial', property: 'font' }]);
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

test('quoted and shorthand font keys fail, tokens and inherit pass (FAH-1100)', async () => {
  for (const style of ["{ 'fontFamily': 'Arial' }", "{ 'font-family': 'Arial' }", "{ font: '16px Arial' }", "{ 'font': '16px Arial' }"]) {
    assert.equal(await lint(page, `export const X = () => <p style={${style}} />;`), 1, style);
  }
  for (const style of ["{ 'font-family': 'var(--font-sans)' }", "{ font: 'inherit' }", "{ font: '1rem var(--font-sans)' }", "{ fontSize: 12 }"]) {
    assert.equal(await lint(page, `export const X = () => <p style={${style}} />;`), 0, style);
  }
});

test('<a> with a spread may carry href; role=button and no href still fail (FAH-1100)', async () => {
  assert.equal(await lint(page, 'export const X = (p) => <a {...p}>x</a>;'), 0);
  assert.equal(await lint(page, 'export const X = (p) => <a {...p} role="button">x</a>;'), 1);
  assert.equal(await lint(page, 'export const X = () => <a>x</a>;'), 1);
});
