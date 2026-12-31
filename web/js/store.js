/** Storage can be blocked by the browser; the game still works, it just does not remember. */
export const store = {
  read(key) { try { return localStorage.getItem(key); } catch { return null; } },
  write(key, value) {
    try { value === null ? localStorage.removeItem(key) : localStorage.setItem(key, value); } catch { /* not saved */ }
  },
};
