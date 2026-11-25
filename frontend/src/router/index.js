import { createRouter, createWebHashHistory } from 'vue-router'
import { userStore } from '../store/user'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue') },
  { path: '/', redirect: () => (userStore.state.token ? userStore.homePath() : '/login') },
  // ---------------- 雪友端（门户） ----------------
  {
    path: '/portal',
    component: () => import('../layouts/PortalLayout.vue'),
    children: [
      { path: 'home', component: () => import('../views/portal/PortalHome.vue'), meta: { nav: '雪场首页' } },
      { path: 'buy', component: () => import('../views/portal/BuyTicket.vue'), meta: { nav: '购票预约' } },
      { path: 'orders', component: () => import('../views/portal/MyOrders.vue'), meta: { nav: '我的订单' } },
      { path: 'slope', component: () => import('../views/portal/SlopeLive.vue'), meta: { nav: '雪场实况' } },
      { path: 'profile', component: () => import('../views/portal/PortalProfile.vue'), meta: { nav: '个人中心' } }
    ]
  },
  // ---------------- 雪场运营 ----------------
  {
    path: '/',
    component: () => import('../layouts/AdminLayout.vue'),
    children: [
      { path: 'dashboard', component: () => import('../views/backstage/Dashboard.vue'), meta: { roles: ['operator'] } },
      { path: 'tickets', component: () => import('../views/backstage/TicketType.vue'), meta: { roles: ['operator'] } },
      { path: 'stock', component: () => import('../views/backstage/StockManage.vue'), meta: { roles: ['operator'] } },
      { path: 'orders', component: () => import('../views/backstage/OrderManage.vue'), meta: { roles: ['operator', 'gear'] } },
      { path: 'slopes', component: () => import('../views/backstage/SlopeManage.vue'), meta: { roles: ['operator'] } },
      { path: 'cables', component: () => import('../views/backstage/CableManage.vue'), meta: { roles: ['operator'] } },
      { path: 'notices', component: () => import('../views/backstage/NoticeManage.vue'), meta: { roles: ['operator'] } },
      // ---------------- 雪具房 ----------------
      { path: 'gear/pickup', component: () => import('../views/gear/PickupDesk.vue'), meta: { roles: ['gear', 'operator'] } },
      { path: 'gear/return', component: () => import('../views/gear/ReturnDesk.vue'), meta: { roles: ['gear', 'operator'] } },
      { path: 'gear/stock', component: () => import('../views/gear/GearStock.vue'), meta: { roles: ['gear', 'operator'] } },
      { path: 'gear/records', component: () => import('../views/gear/RentalRecords.vue'), meta: { roles: ['gear', 'operator'] } },
      { path: 'gear/maint', component: () => import('../views/gear/Maintenance.vue'), meta: { roles: ['gear', 'operator'] } },
      { path: 'gear/slopes', component: () => import('../views/gear/SlopeBoard.vue'), meta: { roles: ['gear', 'operator'] } },
      // ---------------- 系统 ----------------
      { path: 'system/users', component: () => import('../views/system/UserManage.vue'), meta: { roles: ['operator'] } },
      { path: 'system/roles', component: () => import('../views/system/RoleManage.vue'), meta: { roles: ['operator'] } },
      { path: 'system/menus', component: () => import('../views/system/MenuManage.vue'), meta: { roles: ['operator'] } },
      { path: 'system/dicts', component: () => import('../views/system/DictManage.vue'), meta: { roles: ['operator'] } },
      { path: 'system/logs', component: () => import('../views/system/OperationLog.vue'), meta: { roles: ['operator'] } },
      { path: 'profile', component: () => import('../views/common/Profile.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach((to) => {
  if (to.path === '/login') return true
  if (!userStore.state.token) return '/login'
  const need = to.meta?.roles
  if (need && !need.includes(userStore.role)) return userStore.homePath()
  return true
})

export default router
