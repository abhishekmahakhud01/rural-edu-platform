const cache = new Map();

/**
 * Simple in-memory cache scoped by auth token so switching between tabs
 * renders cached data immediately without layout flicker while revalidating.
 */
export function getCachedValue(token, key) {
  if (!token) {
    return null;
  }
  return cache.get(`${token}:${key}`) ?? null;
}

export function setCachedValue(token, key, value) {
  if (!token) {
    return;
  }
  cache.set(`${token}:${key}`, value);
}

export function clearTabCache() {
  cache.clear();
}
