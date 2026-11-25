<template>
  <div class="layout">
    <aside class="side">
      <div class="brand">
        <b>雪线 SKILINE</b>
        <span>雪票预约 · 装备租赁 · 雪场调度</span>
        <span class="badge-role" :class="badgeClass">{{ roleName }}</span>
      </div>
      <nav class="nav">
        <template v-for="node in menus" :key="node.id">
          <template v-if="node.children && node.children.length">
            <div class="grp">{{ node.name }}</div>
            <a v-for="child in node.children" :key="child.id" :href="'#' + child.path"
               :class="{ on: isActive(child.path) }">
              <AppIcon :name="child.icon || 'i-menu'" />
              <span>{{ child.name }}</span>
            </a>
          </template>
          <a v-else :href="'#' + node.path" :class="{ on: isActive(node.path) }">
            <AppIcon :name="node.icon || 'i-menu'" />
            <span>{{ node.name }}</span>
          </a>
        </template>
      </nav>
      <div class="side-foot">
        <span class="mono">{{ today }}</span>
        <span>海拔 1,860m · 雪季运营中</span>
      </div>
    </aside>

    <div class="main">
      <div class="top">
        <div class="crumb">
          <span class="grp-name">{{ crumbPath }}</span>
          <b>{{ pageTitle }}</b>
        </div>
        <div class="tr">
          <span class="tag" :class="roleTagClass">{{ roleName }}</span>
          <span class="hint">{{ clock }}</span>
          <el-dropdown trigger="click" @command="onCommand">
            <div style="display: flex; align-items: center; gap: 8px; cursor: pointer">
              <div class="avatar">
                <img v-if="user?.avatar" :src="user.avatar" alt="头像" />
                <span v-else>{{ (user?.realName || '雪')[0] }}</span>
              </div>
              <span style="font-size: 13px">{{ user?.realName || user?.username }}</span>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="portal" v-if="role === 'operator'">前往雪友端</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
      <div class="page fade-in">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AppIcon from '../components/AppIcon.vue'
import http from '../api/request'
import { userStore } from '../store/user'
import { fmtDateTime, fmtWeekday } from '../utils/format'

const route = useRoute()
const router = useRouter()
const user = computed(() => userStore.state.user)
const menus = computed(() => userStore.state.menus)
const role = computed(() => userStore.role)
const roleName = computed(() => user.value?.roleName || '后台')
const badgeClass = computed(() => ({ operator: 'b-ops', gear: 'b-gear' }[role.value] || 'b-skier'))
const roleTagClass = computed(() => ({ operator: 't-amber', gear: 't-ice' }[role.value] || 't-p'))
const today = fmtDateTime(new Date())
const clock = ref(fmtDateTime(new Date()))

const TITLES = {
  '/dashboard': ['数据看板', '运营总览'],
  '/tickets': ['票型与价格', '票务中心'],
  '/stock': ['每日放票', '票务中心'],
  '/orders': ['订单管理', '票务中心'],
  '/slopes': ['雪道状态', '雪场运营'],
  '/cables': ['缆车调度', '雪场运营'],
  '/notices': ['公告管理', '雪场运营'],
  '/gear/pickup': ['取件核销', '雪具房'],
  '/gear/return': ['归还检查', '雪具房'],
  '/gear/stock': ['装备库存', '雪具房'],
  '/gear/records': ['租用记录', '雪具房'],
  '/gear/maint': ['报修与报废', '雪具房'],
  '/gear/slopes': ['雪道与拥挤度', '雪场实况'],
  '/system/users': ['用户管理', '系统设置'],
  '/system/roles': ['角色管理', '系统设置'],
  '/system/menus': ['菜单管理', '系统设置'],
  '/system/dicts': ['数据字典', '系统设置'],
  '/system/logs': ['操作日志', '系统设置'],
  '/profile': ['个人中心', '账户']
}

const pageTitle = computed(() => TITLES[route.path]?.[0] || route.meta?.nav || '后台')
const crumbPath = computed(() => TITLES[route.path]?.[1] || '')

function isActive(path) {
  if (!path) return false
  return route.path === path
}

async function onCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'portal') router.push('/portal/home')
  if (cmd === 'logout') {
    try {
      await http.post('/auth/logout')
    } catch (e) {
      /* 退出接口异常也照常清本地状态 */
    }
    userStore.clear()
    ElMessage.success('已退出登录')
    router.push('/login')
  }
}

onMounted(async () => {
  // 进入后台刷新一次菜单：管理员改过角色菜单后立即生效
  try {
    const data = await http.get('/auth/profile')
    userStore.state.user = data.userInfo
    userStore.state.permissions = data.permissions
    userStore.updateMenus(data.menus)
  } catch (e) {
    /* 拦截器已提示 */
  }
  setInterval(() => { clock.value = fmtDateTime(new Date()) }, 60000)
})
</script>

<style scoped>
.side-foot {
  padding: 12px 18px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  font-size: 11px;
  color: #6d8699;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
</style>
