import { defineStore } from 'pinia';

const TOKEN_KEY = 'yunxi_token';
const USER_KEY = 'yunxi_user';

export interface AuthUserState {
  id: number;
  username: string;
  mobile?: string;
  email?: string;
  nickname: string;
  avatarUrl?: string;
  memberLevel: string;
  isMember?: number;
  isAgent?: number;
  memberExpireTime?: string;
  remainGenerateCount: number;
  createdAt?: string;
  alipayRealName?: string;
  alipayAccount?: string;
}

function readStoredUser(): AuthUserState | null {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as AuthUserState;
  } catch {
    localStorage.removeItem(USER_KEY);
    return null;
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readStoredUser()
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    displayName: (state) => state.user?.username || ''
  },
  actions: {
    setToken(token: string) {
      this.token = token;
      localStorage.setItem(TOKEN_KEY, token);
    },
    setSession(token: string, user: AuthUserState) {
      this.token = token;
      this.user = user;
      localStorage.setItem(TOKEN_KEY, token);
      localStorage.setItem(USER_KEY, JSON.stringify(user));
    },
    setUser(user: AuthUserState) {
      this.user = user;
      localStorage.setItem(USER_KEY, JSON.stringify(user));
    },
    clearToken() {
      this.token = '';
      this.user = null;
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    }
  }
});

export { TOKEN_KEY };
