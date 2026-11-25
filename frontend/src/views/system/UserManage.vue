<template>
  <div class="card">
    <div class="ct"><h3>用户管理</h3>
      <el-button type="primary" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                 @click="openNew">新增用户</el-button>
    </div>
    <div class="row" style="margin-bottom: 12px">
      <div><div class="hint">关键词</div>
        <el-input v-model="q.keyword" placeholder="账号 / 姓名" style="width: 220px" clearable @keyup.enter="load(1)" /></div>
      <div><div class="hint">角色</div>
        <el-select v-model="q.roleCode" placeholder="全部角色" style="width: 200px" clearable @change="load(1)">
          <el-option label="雪场运营" value="operator" /><el-option label="雪具管理员" value="gear" />
          <el-option label="雪友" value="skier" />
        </el-select></div>
      <div><div class="hint">状态</div>
        <el-select v-model="q.status" placeholder="全部" style="width: 200px" clearable @change="load(1)">
          <el-option label="正常" :value="1" /><el-option label="禁用" :value="0" />
        </el-select></div>
      <el-button @click="load(1)">查询</el-button>
    </div>

    <el-table :data="rows" v-loading="loading">
      <el-table-column label="头像" width="70">
        <template #default="{ row }">
          <div class="avatar"><img v-if="row.avatar" :src="row.avatar" /><span v-else>{{ (row.realName || row.username)[0] }}</span></div>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="账号" min-width="120" />
      <el-table-column prop="realName" label="姓名" min-width="110" />
      <el-table-column prop="phone" label="手机号" min-width="130" />
      <el-table-column prop="roleName" label="角色" min-width="110" />
      <el-table-column label="状态" min-width="90" align="center">
        <template #default="{ row }">
          <span class="tag" :class="row.status === 1 ? 't-ok' : 't-gray'">{{ row.status === 1 ? '正常' : '禁用' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="最后登录" min-width="150">
        <template #default="{ row }">{{ fmtDateTime(row.lastLoginAt) }}</template>
      </el-table-column>
      <el-table-column label="创建时间" min-width="150">
        <template #default="{ row }">{{ fmtDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" min-width="190" align="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="primary" @click="reset(row)">重置密码</el-button>
          <el-button link type="primary" @click="toggle(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                   :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load()" />
  </div>

  <el-dialog v-model="dlg" :title="form.id ? '编辑用户' : '新增用户'" width="480px">
    <el-form :model="form" label-width="80px">
      <el-form-item label="账号"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
      <el-form-item v-if="!form.id" label="初始密码"><el-input v-model="form.password" placeholder="默认 123456" /></el-form-item>
      <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
      <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
      <el-form-item label="角色">
        <el-select v-model="form.roleCode" style="width: 100%">
          <el-option label="雪场运营" value="operator" /><el-option label="雪具管理员" value="gear" />
          <el-option label="雪友" value="skier" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dlg = false">取消</el-button>
      <el-button type="primary" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../../api/request'
import { fmtDateTime } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', roleCode: '', status: null })
const form = reactive({ id: null, username: '', password: '', realName: '', phone: '', roleCode: 'skier' })

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/system/user/page', {
      params: { ...q, keyword: q.keyword || undefined, roleCode: q.roleCode || undefined, status: q.status ?? undefined }
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function openNew() {
  Object.assign(form, { id: null, username: '', password: '', realName: '', phone: '', roleCode: 'skier' })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  if (!form.username) { ElMessage.warning('账号不能为空'); return }
  if (form.id) await http.put(`/system/user/${form.id}`, { ...form })
  else await http.post('/system/user', { ...form })
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function reset(row) {
  await ElMessageBox.confirm(`把 ${row.username} 的密码重置为 123456？`, '重置密码', { type: 'warning' })
  await http.put(`/system/user/${row.id}/reset`, { password: '123456' })
  ElMessage.success('已重置')
}

async function toggle(row) {
  await http.put(`/system/user/${row.id}/status`, { status: row.status === 1 ? 0 : 1 })
  ElMessage.success('已更新')
  load()
}

onMounted(() => load())
</script>
