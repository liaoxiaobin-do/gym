import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './style.css'
import App from './App.vue'
import router from './router'
import { setAuthEventHandlers } from './api/http'
import { useAuthStore } from './stores/auth'
import { permissionDirective } from './directives/permission'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(ElementPlus)
app.directive('permission', permissionDirective)

const auth = useAuthStore(pinia)
setAuthEventHandlers({
  expired: () => {
    auth.reset()
    if (router.currentRoute.value.path !== '/login') {
      router.replace({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    }
  },
  refreshed: (session) => {
    auth.applySession(session)
  },
})

app.mount('#app')
