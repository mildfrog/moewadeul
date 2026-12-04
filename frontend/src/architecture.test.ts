/// <reference types="node" />
import fs from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';

const SRC = import.meta.dirname;

const IMPORT_PATTERN =
  /(?:import|export)\s[^'"]*?from\s*['"]([^'"]+)['"]|import\s*['"]([^'"]+)['"]|import\(\s*['"]([^'"]+)['"]\s*\)/g;
const BOTTOM_LAYERS = ['components', 'lib', 'api', 'map'];

function readSources(dir: string, prefix = ''): Sources {
  const result: Sources = {};
  for (const entry of fs.readdirSync(path.join(SRC, dir), { withFileTypes: true })) {
    const relative = `${prefix}${entry.name}`;
    if (entry.isDirectory()) Object.assign(result, readSources(path.join(dir, entry.name), `${relative}/`));
    else if (/\.tsx?$/.test(entry.name) && relative !== 'architecture.test.ts') {
      result[relative] = fs.readFileSync(path.join(SRC, dir, entry.name), 'utf8');
    }
  }
  return result;
}

type Sources = Record<string, string>;

function resolveImport(sources: Sources, from: string, specifier: string): string | undefined {
  if (!specifier.startsWith('.')) return undefined;
  const segments = from.split('/').slice(0, -1);
  for (const part of specifier.split('/')) {
    if (part === '..') segments.pop();
    else if (part !== '.') segments.push(part);
  }
  const base = segments.join('/');
  return [base, `${base}.ts`, `${base}.tsx`, `${base}/index.ts`, `${base}/index.tsx`].find((c) => c in sources);
}

function unitOf(file: string): string {
  const [top = '', second = '', third] = file.split('/');
  if (top === 'features' && third !== undefined) return `features/${second}`;
  return second === '' ? '(root)' : top;
}

type UnitEdge = { from: string; to: string; imports: string[] };

function buildEdges(sources: Sources): UnitEdge[] {
  const edges = new Map<string, UnitEdge>();
  for (const [file, source] of Object.entries(sources)) {
    for (const match of source.matchAll(IMPORT_PATTERN)) {
      const target = resolveImport(sources, file, match[1] ?? match[2] ?? match[3] ?? '');
      if (!target) continue;
      const from = unitOf(file);
      const to = unitOf(target);
      if (from === to) continue;
      const key = `${from} -> ${to}`;
      const edge = edges.get(key) ?? { from, to, imports: [] };
      edge.imports.push(`${file} -> ${target}`);
      edges.set(key, edge);
    }
  }
  return [...edges.values()];
}

function findCycles(adjacency: Map<string, string[]>): string[] {
  const cycles = new Set<string>();
  const visit = (node: string, stack: string[]) => {
    const at = stack.indexOf(node);
    if (at >= 0) {
      const cycle = stack.slice(at);
      const start = cycle.indexOf([...cycle].sort()[0] ?? '');
      const rotated = [...cycle.slice(start), ...cycle.slice(0, start)];
      cycles.add([...rotated, rotated[0]].join(' -> '));
      return;
    }
    for (const next of adjacency.get(node) ?? []) visit(next, [...stack, node]);
  };
  for (const node of adjacency.keys()) visit(node, []);
  return [...cycles].sort();
}

const isFeature = (unit: string) => unit.startsWith('features/');

function featureCycles(edges: UnitEdge[]): string[] {
  const adjacency = new Map<string, string[]>();
  for (const { from, to } of edges) {
    if (isFeature(from) && isFeature(to)) adjacency.set(from, [...(adjacency.get(from) ?? []), to]);
  }
  return findCycles(adjacency);
}

function bottomLayerFeatureImports(edges: UnitEdge[]): string[] {
  return edges
    .filter(({ from, to }) => BOTTOM_LAYERS.includes(from) && isFeature(to))
    .flatMap(({ imports }) => imports);
}

describe('모듈 의존 방향', () => {
  const edges = buildEdges(readSources(''));

  it('features/* 사이에 순환 import가 없다', () => {
    expect(featureCycles(edges)).toEqual([]);
  });

  it(`${BOTTOM_LAYERS.join(', ')}는 features를 import하지 않는다`, () => {
    expect(bottomLayerFeatureImports(edges)).toEqual([]);
  });
});

describe('모듈 의존 판정', () => {
  const edges = buildEdges({
    'features/a/A.tsx': "import { B } from '../b/B';",
    'features/b/B.tsx': "export { C } from '../c';",
    'features/c/index.ts': "export const load = () => import('../a/A');",
    'features/d/D.ts': "import '../e/E';",
    'features/e/E.ts': "import { D } from '../d/D';",
    'features/x/index.ts': 'export const x = 1;',
    'components/Card.tsx': "import { x } from '../features/x';",
    'lib/util.ts': "import { useState } from 'react';",
  });

  it('직접 순환과 index·동적 import를 거친 간접 순환을 찾는다', () => {
    expect(featureCycles(edges)).toEqual([
      'features/a -> features/b -> features/c -> features/a',
      'features/d -> features/e -> features/d',
    ]);
  });

  it('아래 계층이 features의 index를 import하는 것을 찾고 패키지 import는 넘긴다', () => {
    expect(bottomLayerFeatureImports(edges)).toEqual(['components/Card.tsx -> features/x/index.ts']);
  });
});
