import { reactive } from 'vue'

// 极简全局用户状态：token / 用户信息 / 权限点 / 菜单。
// 需求要求菜单按角色动态获取，登录与进入后台时都会用后端下发的 menus 覆盖这里。
const KEY = 'skiline_user'

function load() {
  try {
    return JSON.parse(localStorage.getItem(KEY) || '{}')
  } catch (e) {
    return {}
  }
}

const saved = load()

export const userStore = {
  state: reactive({
    token: saved.token || '',
    user: saved.user || null,
    permissions: saved.permissions || [],
    menus: saved.menus || []
  }),

  setLogin(data) {
    this.state.token = data.token
    this.state.user = data.userInfo
    this.state.permissions = data.permissions || []
    this.state.menus = data.menus || []
    this.persist()
  },

  updateMenus(menus) {
    this.state.menus = menus || []
    this.persist()
  },

  persist() {
    localStorage.setItem(KEY, JSON.stringify({
      token: this.state.token,
      user: this.state.user,
      permissions: this.state.permissions,
      menus: this.state.menus
    }))
  },

  clear() {
    this.state.token = ''
    this.state.user = null
    this.state.permissions = []
    this.state.menus = []
    localStorage.removeItem(KEY)
  },

  get role() {
    return this.state.user?.roleCode || ''
  },

  /** 雪场运营与雪具管理员都进后台，雪友走门户 */
  get isBackstage() {
    return ['operator', 'gear'].includes(this.role)
  },

  homePath() {
    if (this.role === 'skier') return '/portal/home'
    if (this.role === 'gear') return '/gear/pickup'
    if (this.role === 'operator') return '/dashboard'
    return '/login'
  }
}
