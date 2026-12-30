// Icons follow the approved mapping of docs/design/icons.md: the glyph a name draws is the Lucide icon the table names.
import { Book, Download, EllipsisVertical } from 'lucide-react';
import { renderToStaticMarkup } from 'react-dom/server';
import { describe, expect, it } from 'vitest';
import { Icon, type IconName } from '../src/ui/Icon.tsx';

const paths = (markup: string) => [...markup.matchAll(/<(?:path|line|circle|rect|polyline) [^>]*>/g)].map((m) => m[0]);

describe('Icon mapping', () => {
  it.each<[IconName, typeof Book]>([
    ['logbook', Book],
    ['more', EllipsisVertical],
    ['download', Download],
  ])('%s draws the approved glyph', (name, Glyph) => {
    expect(paths(renderToStaticMarkup(<Icon name={name} />))).toEqual(paths(renderToStaticMarkup(<Glyph />)));
  });
});
