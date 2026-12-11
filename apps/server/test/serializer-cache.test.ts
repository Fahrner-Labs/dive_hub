// The test apps' response serializers are compiled once per worker (support.ts): these tests pin the cache's two
// promises, that an equal schema reuses the compiled serializer and that a different schema on the same route never
// receives the older one's serializer.
import { describe, expect, it } from 'vitest';
import { cachedSerializerFactory, createTestServer } from './support.js';

/** An app whose one route answers both fields; the response schema decides which reach the body. */
async function appAnswering(schema: object) {
  const app = createTestServer();
  app.get('/shape', { schema: { response: { 200: schema } } }, async () => ({ left: 'L', right: 'R' }));
  await app.ready();
  return app;
}

/** An app whose route answers a $ref to `Shape`, which each app defines for itself under the same $id. */
async function appReferringToShape(properties: object) {
  const app = createTestServer();
  app.addSchema({ $id: 'Shape', type: 'object', properties });
  app.get('/shape', { schema: { response: { 200: { $ref: 'Shape' } } } }, async () => ({ left: 'L', right: 'R' }));
  await app.ready();
  return app;
}

describe('cached response serializers', () => {
  it('reuses the compiled serializer for an equal schema', () => {
    const external = { Shared: { $id: 'Shared', type: 'object' } };
    const route = { method: 'GET', url: '/shape', httpStatus: '200', schema: { type: 'object', properties: { left: { type: 'string' } } } };
    expect(cachedSerializerFactory(external, undefined)(route)).toBe(cachedSerializerFactory({ ...external }, undefined)(route));
  });

  it('keys a $ref serializer by the external schema that defines it', async () => {
    const leftShape = await appReferringToShape({ left: { type: 'string' } });
    const rightShape = await appReferringToShape({ right: { type: 'string' } });
    try {
      expect((await leftShape.inject({ method: 'GET', url: '/shape' })).json()).toEqual({ left: 'L' });
      expect((await rightShape.inject({ method: 'GET', url: '/shape' })).json()).toEqual({ right: 'R' });
    } finally {
      await leftShape.close();
      await rightShape.close();
    }
  });

  it('gives two apps with different schemas under the same route each its own serializer', async () => {
    const leftOnly = await appAnswering({ type: 'object', properties: { left: { type: 'string' } } });
    const rightOnly = await appAnswering({ type: 'object', properties: { right: { type: 'string' } } });
    try {
      expect((await leftOnly.inject({ method: 'GET', url: '/shape' })).json()).toEqual({ left: 'L' });
      expect((await rightOnly.inject({ method: 'GET', url: '/shape' })).json()).toEqual({ right: 'R' });
    } finally {
      await leftOnly.close();
      await rightOnly.close();
    }
  });
});
