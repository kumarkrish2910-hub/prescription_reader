// Minimal session in localStorage. One user at a time.

export interface Session {
  id: number;
  username: string;
  role: 'DOCTOR' | 'COMPOUNDER';
}

const KEY = 'intake.session';

export const session = {
  get(): Session | null {
    const raw = localStorage.getItem(KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as Session;
    } catch {
      return null;
    }
  },
  set(s: Session) {
    localStorage.setItem(KEY, JSON.stringify(s));
  },
  clear() {
    localStorage.removeItem(KEY);
  },
};
