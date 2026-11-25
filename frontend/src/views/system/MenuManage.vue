<template>
  <div class="card">
    <div class="ct"><h3>菜单管理</h3><span class="more">菜单按角色下发，前端侧边栏直接消费</span></div>
    <el-table :data="rows" v-loading="loading" row-key="id">
      <el-table-column prop="name" label="菜单名称" min-width="160" />
      <el-table-column prop="parentName" label="上级" min-width="120" />
      <el-table-column label="路由" min-width="180">
        <template #default="{ row }"><span class="mono">{{ row.path || '—' }}</span></template>
      </el-table-column>
      <el-table-column label="类型" min-width="90" align="center">
        <template #default="{ row }">
          <span class="tag" :class="row.menuType === 1 ? 't-p' : 't-ice'">{{ row.menuType === 1 ? '目录' : '菜单' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="图标" min-width="90" align="center">
        <template #default="{ row }">
          <AppIcon v-if="row.icon" :name="row.icon" :size="16" />
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" min-width="70" align="center" />
      <el-table-column label="显示" min-width="80" align="center">
        <template #default="{ row }">
          <span class="tag" :class="row.visible === 1 ? 't-ok' : 't-gray'">{{ row.visible === 1 ? '显示' : '隐藏' }}</span>
        </template>
      </el-table-column>
    </el-table>
    <div class="hint" style="margin-top: 12px">
      说明：菜单管理本身已在侧边栏隐藏入口（按交付要求），但保留数据与角色分配能力；
      新增菜单请先在 sys_menu 中维护，再通过角色管理分配给对应角色。
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import http from '../../api/request'

const rows = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    rows.value = await http.get('/system/menu/list')
  } finally {
    loading.value = false
  }
})
</script>
