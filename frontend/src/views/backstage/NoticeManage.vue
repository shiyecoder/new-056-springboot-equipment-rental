<template>
  <div>
    <div class="card">
      <div class="ct"><h3>公告管理</h3>
        <el-button type="primary" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                   @click="openNew">发布公告</el-button>
      </div>
      <div class="row" style="margin-bottom: 12px">
        <div><div class="hint">标题</div>
          <el-input v-model="q.keyword" placeholder="搜索标题" style="width: 220px" clearable @keyup.enter="load(1)" /></div>
        <div><div class="hint">目标角色</div>
          <el-select v-model="q.targetRole" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="全体" value="all" /><el-option label="雪友" value="skier" />
            <el-option label="雪具管理员" value="gear" /><el-option label="雪场运营" value="operator" />
          </el-select></div>
        <div><div class="hint">状态</div>
          <el-select v-model="q.status" placeholder="全部" style="width: 200px" clearable @change="load(1)">
            <el-option label="草稿" :value="0" /><el-option label="已发布" :value="1" /><el-option label="已下线" :value="2" />
          </el-select></div>
        <el-button @click="load(1)">查询</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="title" label="标题" min-width="240" />
        <el-table-column label="目标角色" min-width="110">
          <template #default="{ row }">{{ roleName(row.targetRole) }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="['t-gray', 't-ok', 't-bad'][row.publishStatus]">
              {{ ['草稿', '已发布', '已下线'][row.publishStatus] }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" min-width="150">
          <template #default="{ row }">{{ fmtDateTime(row.publishAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="150" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                     :page-sizes="[10, 20]" layout="total, sizes, prev, pager, next" @change="load()" />
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑公告' : '发布公告'" width="560px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="正文"><el-input v-model="form.content" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="目标角色">
          <el-select v-model="form.targetRole" style="width: 100%">
            <el-option label="全体" value="all" /><el-option label="雪友" value="skier" />
            <el-option label="雪具管理员" value="gear" /><el-option label="雪场运营" value="operator" />
          </el-select>
        </el-form-item>
        <el-form-item label="发布状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :value="0">草稿</el-radio><el-radio :value="1">立即发布</el-radio><el-radio :value="2">下线</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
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
const q = reactive({ page: 1, size: 10, keyword: '', targetRole: '', status: null })
const form = reactive({ id: null, title: '', content: '', targetRole: 'all', publishStatus: 1 })

function roleName(v) {
  return { all: '全体', skier: '雪友', gear: '雪具管理员', operator: '雪场运营' }[v] || '全体'
}

async function load(page) {
  if (page) q.page = page
  loading.value = true
  try {
    const d = await http.get('/notice/page', {
      params: { ...q, keyword: q.keyword || undefined, targetRole: q.targetRole || undefined, status: q.status ?? undefined }
    })
    rows.value = d.records
    total.value = d.total
  } finally {
    loading.value = false
  }
}

function openNew() {
  Object.assign(form, { id: null, title: '', content: '', targetRole: 'all', publishStatus: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  if (!form.title) { ElMessage.warning('请填写标题'); return }
  if (form.id) await http.put(`/notice/${form.id}`, { ...form })
  else await http.post('/notice', { ...form })
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`删除公告「${row.title}」？`, '删除公告', { type: 'warning' })
  await http.delete(`/notice/${row.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(() => load())
</script>
