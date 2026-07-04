import { defineStore } from 'pinia';

const ADMIN_TOKEN_KEY = 'yunxi_admin_token';
const ADMIN_NAME_KEY = 'yunxi_admin_name';

export const useAdminAuthStore = defineStore('adminAuth', {
  state: () => ({
    token: localStorage.getItem(ADMIN_TOKEN_KEY) || '',
    username: localStorage.getItem(ADMIN_NAME_KEY) || ''
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token)
  },
  actions: {
    setSession(token: string, username: string) {
      this.token = token;
      this.username = username;
      localStorage.setItem(ADMIN_TOKEN_KEY, token);
      localStorage.setItem(ADMIN_NAME_KEY, username);
    },
    clearSession() {
      this.token = '';
      this.username = '';
      localStorage.removeItem(ADMIN_TOKEN_KEY);
      localStorage.removeItem(ADMIN_NAME_KEY);
    }
  }
});

export { ADMIN_TOKEN_KEY };
