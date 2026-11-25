<template>
  <div style="min-height: 100vh; background: #fff">
    <div class="pnav">
      <div class="pl">
        <div class="plogo">
          <AppIcon name="i-snow" :size="18" />
          雪线<em> · </em>SKILINE
        </div>
        <a v-for="item in navs" :key="item.path" :href="'#' + item.path"
           :class="{ on: route.path === item.path }">{{ item.name }}</a>
      </div>
      <div class="pr">
        <span>今日在园 <b style="color: #f0b878">{{ inPark }}</b> 人 · 雪季 2026</span>
        <el-dropdown trigger="click" @command="onCommand">
          <div style="display: flex; align-items: center; gap: 8px; cursor: pointer">
            <div class="avatar" style="width: 26px; height: 26px">
              <img v-if="user?.avatar" :src="user.avatar" alt="头像" />
              <span v-else>{{ (user?.realName || '雪')[0] }}</span>
            </div>
            <span style="color: #d5e2ec">{{ user?.realName || '雪友' }}</span>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <router-view />

    <div class="pf">
      雪线 SKILINE · 雪票分时预约 · 装备按尺码预订 · 押金线上冻结
      <span>客服微信 yuntaoruanjian</span>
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

const route = useRoute()
const router = useRouter()
const user = computed(() => userStore.state.user)
const inPark = ref(0)

const navs = [
  { name: '雪场首页', path: '/portal/home' },
  { name: '购票预约', path: '/portal/buy' },
  { name: '我的订单', path: '/portal/orders' },
  { name: '雪场实况', path: '/portal/slope' },
  { name: '个人中心', path: '/portal/profile' }
]

async function onCommand(cmd) {
  if (cmd === 'profile') router.push('/portal/profile')
  if (cmd === 'logout') {
    try { await http.post('/auth/logout') } catch (e) { /* 忽略 */ }
    userStore.clear()
    ElMessage.success('已退出登录')
    router.push('/login')
  }
}

onMounted(async () => {
  try {
    const d = await http.get('/slope/realtime')
    inPark.value = d.inPark || 0
  } catch (e) { /* 忽略 */ }
})
</script>

<style scoped>
.pnav .pr b { font-weight: 600; }
.pf {
  border-top: 1px solid #e6ecf1;
  margin-top: 34px;
  padding: 20px 0;
  text-align: center;
  color: #8496a4;
  font-size: 12px;
  background: #fff;
}
.pf span { margin-left: 14px; color: #a9b8c4; }
</style>
