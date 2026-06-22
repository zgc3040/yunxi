import App from './App.vue'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import './style.css'
import 'element-plus/dist/index.css'
import router from './router'

createApp(App)
  .use(createPinia())
  .use(router)
  .mount('#app')
