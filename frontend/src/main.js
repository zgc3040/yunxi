import App from './App.vue'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import './style.css'
import router from './router'

if (window.location.hostname === 'www.niuma.tech') {
  window.location.replace(`https://niuma.tech${window.location.pathname}${window.location.search}${window.location.hash}`)
} else {
createApp(App)
  .use(createPinia())
  .use(router)
  .mount('#app')
}
