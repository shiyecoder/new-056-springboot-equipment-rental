<template>
  <div class="grid" style="grid-template-columns: 320px minmax(0, 1fr); align-items: start">
    <div class="card">
      <div class="ct"><h3>我的账号</h3></div>
      <div style="display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 8px 0 4px">
        <div class="big-avatar">
          <img v-if="user?.avatar" :src="user.avatar" alt="头像" />
          <span v-else>{{ (user?.realName || '雪')[0] }}</span>
        </div>
        <div style="font-size: 15px; font-weight: 600">{{ user?.realName || user?.username }}</div>
        <span class="tag" :class="roleTag">{{ user?.roleName }}</span>
        <el-button size="small" @click="pickFile">更换头像</el-button>
        <input ref="fileRef" type="file" accept="image/*" style="display: none" @change="uploadAvatar" />
        <div class="hint">头像上传后右上角同步显示</div>
      </div>
      <div style="border-top: 1px solid var(--line); margin-top: 12px; padding-top: 12px">
        <div class="kv"><span>登录账号</span><b class="mono">{{ user?.username }}</b></div>
        <div class="kv"><span>手机号</span><b>{{ user?.phone || '未填写' }}</b></div>
        <div class="kv"><span>最后登录</span><b>{{ fmtDateTime(user?.lastLoginAt) }}</b></div>
        <div class="kv"><span>角色权限</span><b>{{ userStore.state.permissions.length }} 项</b></div>
      </div>
    </div>

    <div>
      <div class="card">
        <div class="ct"><h3>修改资料</h3></div>
        <el-form :model="info" label-width="88px" style="max-width: 420px">
          <el-form-item label="姓名"><el-input v-model="info.realName" /></el-form-item>
          <el-form-item label="手机号"><el-input v-model="info.phone" /></el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="saveInfo">保存资料</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="card">
        <div class="ct"><h3>修改密码</h3><span class="more">修改后需重新登录</span></div>
        <el-form :model="pwd" label-width="88px" style="max-width: 420px">
          <el-form-item label="原密码"><el-input v-model="pwd.oldPassword" type="password" show-password /></el-form-item>
          <el-form-item label="新密码"><el-input v-model="pwd.newPassword" type="password" show-password /></el-form-item>
          <el-form-item label="确认新密码"><el-input v-model="pwd.confirm" type="password" show-password /></el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="savePwd">修改密码</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import http from '../../api/request'
import { userStore } from '../../store/user'
import { fmtDateTime } from '../../utils/format'

const router = useRouter()
const user = computed(() => userStore.state.user)
const roleTag = computed(() => ({ operator: 't-amber', gear: 't-ice' }[userStore.role] || 't-p'))
const saving = ref(false)
const fileRef = ref(null)
const info = reactive({ realName: user.value?.realName || '', phone: user.value?.phone || '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

function pickFile() {
  fileRef.value?.click()
}

async function uploadAvatar(e) {
  const file = e.target.files?.[0]
  if (!file) return
  const fd = new FormData()
  fd.append('file', file)
  fd.append('bizType', 'avatar')
  const r = await http.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  await http.put('/auth/avatar', { avatar: r.url })
  userStore.state.user = { ...userStore.state.user, avatar: r.url }
  userStore.persist()
  ElMessage.success('头像已更新')
  e.target.value = ''
}

async function saveInfo() {
  saving.value = true
  try {
    await http.put('/auth/profile', { ...info })
    userStore.state.user = { ...userStore.state.user, ...info }
    userStore.persist()
    ElMessage.success('资料已保存')
  } finally {
    saving.value = false
  }
}

async function savePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) { ElMessage.warning('请填写原密码与新密码'); return }
  if (pwd.newPassword !== pwd.confirm) { ElMessage.warning('两次输入的新密码不一致'); return }
  if (pwd.newPassword.length < 6) { ElMessage.warning('新密码至少 6 位'); return }
  saving.value = true
  try {
    await http.put('/auth/password', { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已修改，请重新登录')
    userStore.clear()
    router.push('/login')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.big-avatar {
  width: 76px; height: 76px; border-radius: 50%; overflow: hidden; background: var(--pl);
  display: flex; align-items: center; justify-content: center; font-size: 26px; color: var(--p);
  font-weight: 600; border: 3px solid #fff; box-shadow: 0 2px 12px rgba(14, 27, 38, 0.12);
}
.big-avatar img { width: 100%; height: 100%; object-fit: cover; }
.kv { display: flex; justify-content: space-between; padding: 7px 0; font-size: 12.5px; color: var(--t2); }
.kv b { color: var(--t1); font-weight: 500; }
</style>
