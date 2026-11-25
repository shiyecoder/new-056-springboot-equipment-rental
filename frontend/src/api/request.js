import axios from 'axios'
import { ElMessage } from 'element-plus'
import { userStore } from '../store/user'

// 统一 axios 实例：自动带 token、统一解包 { code, message, data }、统一错误提示
const http = axios.create({ baseURL: '/api', timeout: 15000 })

http.interceptors.request.use((cfg) => {
  const token = userStore.state.token
  if (token) cfg.headers.Authorization = `Bearer ${token}`
  return cfg
})

http.interceptors.response.use(
  (res) => res.data?.data ?? res.data,
  (err) => {
    const status = err.response?.status
    let msg = err.response?.data?.message || err.message || '请求失败'
    // 500 时后端会把整段 SQL 与栈带回来，提示框只需一句人话，避免撑破布局
    if (status >= 500) msg = '服务处理失败，请稍后重试'
    if (msg.length > 60) msg = msg.slice(0, 60) + '…'
    if (status === 401) {
      userStore.clear()
      if (location.hash.indexOf('/login') < 0) location.hash = '#/login'
    }
    ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  }
)

export default http
