<template>
  <div class="login">
    <div class="left" :style="{ backgroundImage: `url(${bg})` }">
      <div class="logo">
        <AppIcon name="i-snow" :size="20" />
        <span>雪线 SKILINE</span>
      </div>
      <h1>不必排两次队<br />雪票与装备一次预约到位</h1>
      <p>
        分时段放票、按尺码锁装备、押金线上冻结；到场报取件码直接领装备，
        归还检查完毕押金自动解冻，雪道拥挤度实时可见。
      </p>
      <ul>
        <li><AppIcon name="i-ticket" :size="15" />全天 / 半天 / 夜场分开放票，售完即止</li>
        <li><AppIcon name="i-gear" :size="15" />雪板雪鞋按尺码管库存，到场核对无误再发放</li>
        <li><AppIcon name="i-return" :size="15" />逐件定责，损坏按押金比例扣除并留照</li>
        <li><AppIcon name="i-slope" :size="15" />四条雪道级拥挤度，实时引导分流</li>
      </ul>
      <div class="season">2026—2027 雪季 · 海拔 1,860m · 8 条雪道开放中</div>
    </div>

    <div class="right">
      <div class="loginbox">
        <h2>登录雪线</h2>
        <div class="sub">雪场运营、雪具管理员与雪友共用同一入口</div>

        <div class="rolepick">
          <div v-for="r in roles" :key="r.code" :class="{ on: form.role === r.code }" @click="pick(r)">
            {{ r.name }}
          </div>
        </div>

        <el-form :model="form" @submit.prevent="submit">
          <el-form-item>
            <el-input v-model="form.username" placeholder="登录账号" size="large" autocomplete="username" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" type="password" placeholder="登录密码" size="large"
                      show-password autocomplete="current-password" @keyup.enter="submit" />
          </el-form-item>
          <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="submit">
            进入系统
          </el-button>
        </el-form>

        <div class="hint" style="margin-top: 12px; line-height: 1.9">
          演示账号：雪场运营 admin / admin123 · 雪具管理员 gear01 / 123456 · 雪友 skier01 / 123456
        </div>

        <div class="divider"><span>雪友没有账号？</span></div>
        <el-button style="width: 100%" @click="registerOpen = true">注册雪友账号</el-button>
      </div>
    </div>

    <el-dialog v-model="registerOpen" title="注册雪友账号" width="420px">
      <el-form :model="reg" label-width="76px">
        <el-form-item label="账号"><el-input v-model="reg.username" placeholder="至少 4 位" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="reg.realName" placeholder="真实姓名" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="reg.phone" placeholder="用于取件核对" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="reg.password" type="password" placeholder="至少 6 位" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="registerOpen = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="doRegister">注册并登录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AppIcon from '../components/AppIcon.vue'
import http from '../api/request'
import { userStore } from '../store/user'

const router = useRouter()
const loading = ref(false)
const registerOpen = ref(false)
// 本项目自绘的雪场夜景主视觉（frontend/public/login-hero.jpg），不依赖接口与图床
const bg = '/login-hero.jpg'

// 演示环境内置三类角色账号，点一下即填好，方便验收时逐角色演示
const roles = [
  { code: 'operator', name: '雪场运营', username: 'admin', password: 'admin123' },
  { code: 'gear', name: '雪具管理员', username: 'gear01', password: '123456' },
  { code: 'skier', name: '雪友', username: 'skier01', password: '123456' }
]

const form = reactive({ username: '', password: '', role: '' })
const reg = reactive({ username: '', realName: '', phone: '', password: '' })

function pick(r) {
  form.role = r.code
  form.username = r.username
  form.password = r.password
}

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await http.post('/auth/login', { username: form.username, password: form.password })
    userStore.setLogin(data)
    ElMessage.success(`欢迎回来，${data.userInfo.realName || data.userInfo.username}`)
    router.push(userStore.homePath())
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  if (!reg.username || !reg.password) {
    ElMessage.warning('账号与密码不能为空')
    return
  }
  loading.value = true
  try {
    const data = await http.post('/auth/register', reg)
    userStore.setLogin(data)
    registerOpen.value = false
    ElMessage.success('注册成功，已自动登录')
    router.push('/portal/home')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.logo {
  display: flex; align-items: center; gap: 9px; color: #fff; font-size: 15px;
  font-weight: 600; letter-spacing: 2px;
}
.season {
  margin-top: 30px; font-size: 12px; color: #7f9db4; letter-spacing: 0.6px;
}
.divider {
  display: flex; align-items: center; gap: 10px; margin: 20px 0 14px;
  color: #a9b8c4; font-size: 11.5px;
}
.divider::before, .divider::after {
  content: ''; flex: 1; height: 1px; background: #e6ecf1;
}
</style>
