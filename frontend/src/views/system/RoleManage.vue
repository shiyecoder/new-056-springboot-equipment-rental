<template>
  <div class="card">
    <div class="ct"><h3>角色管理</h3><span class="more">角色决定可见菜单，改完需重新登录生效</span></div>
    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="code" label="角色编码" min-width="120">
        <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
      </el-table-column>
      <el-table-column prop="name" label="角色名称" min-width="130" />
      <el-table-column prop="permissions" label="权限点" min-width="330" show-overflow-tooltip />
      <el-table-column prop="remark" label="职责说明" min-width="240" show-overflow-tooltip />
      <el-table-column label="用户数" min-width="90" align="right">
        <template #default="{ row }"><span class="num">{{ row.userCount }}</span></template>
      </el-table-column>
      <el-table-column label="操作" min-width="180" align="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="primary" @click="openAssign(row)">分配菜单</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dlg" title="编辑角色" width="500px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="角色编码"><el-input v-model="form.code" disabled /></el-form-item>
        <el-form-item label="角色名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="权限点"><el-input v-model="form.permissions" type="textarea" :rows="3"
                                              placeholder='JSON 数组，如 ["order:manage","slope:view"]' /></el-form-item>
        <el-form-item label="职责说明"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignDlg" :title="`为「${cur.name}」分配菜单`" width="520px">
      <el-tree ref="treeRef" :data="menuTree" show-checkbox node-key="id" :props="{ label: 'name', children: 'children' }"
               default-expand-all style="max-height: 380px; overflow: auto" />
      <template #footer>
        <el-button @click="assignDlg = false">取消</el-button>
        <el-button type="primary" @click="doAssign">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../../api/request'

const rows = ref([])
const menuTree = ref([])
const loading = ref(false)
const dlg = ref(false)
const assignDlg = ref(false)
const treeRef = ref(null)
const cur = ref({})
const form = reactive({ id: null, code: '', name: '', permissions: '', remark: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await http.get('/system/role/list')
  } finally {
    loading.value = false
  }
}

function openEdit(row) {
  Object.assign(form, row)
  dlg.value = true
}

async function save() {
  await http.put(`/system/role/${form.id}`, { name: form.name, permissions: form.permissions, remark: form.remark })
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function openAssign(row) {
  cur.value = row
  if (!menuTree.value.length) menuTree.value = await http.get('/system/menu/tree')
  assignDlg.value = true
  await nextTick()
  treeRef.value?.setCheckedKeys(row.menuIds || [])
}

async function doAssign() {
  const ids = [...treeRef.value.getCheckedKeys(), ...treeRef.value.getHalfCheckedKeys()]
  await http.put(`/system/role/${cur.value.id}/menus`, { menuIds: ids })
  ElMessage.success('已保存，重新登录后生效')
  assignDlg.value = false
  load()
}

onMounted(load)
</script>
