<template>
  <div class="dash">
    <div class="grid g6 kpis">
      <div class="kpi">
        <div class="t"><span>今日票款</span><AppIcon name="i-money" :size="14" /></div>
        <div class="v num">{{ money(kpi.todayRevenue) }}</div>
        <div class="d">含装备租金，不含押金</div>
      </div>
      <div class="kpi">
        <div class="t"><span>今日售票</span><AppIcon name="i-ticket" :size="14" /></div>
        <div class="v num">{{ kpi.todayTickets }}<small>张</small></div>
        <div class="d">在园 <b>{{ kpi.inPark }}</b> 人</div>
      </div>
      <div class="kpi">
        <div class="t"><span>待取装备</span><AppIcon name="i-scan" :size="14" /></div>
        <div class="v num">{{ kpi.pendingPickup }}<small>单</small></div>
        <div class="d">已付未取，雪具房待办</div>
      </div>
      <div class="kpi">
        <div class="t"><span>在冻押金</span><AppIcon name="i-gear" :size="14" /></div>
        <div class="v num">{{ money(kpi.frozenDeposit) }}</div>
        <div class="d">归还检查后解冻</div>
      </div>
      <div class="kpi">
        <div class="t"><span>可租装备</span><AppIcon name="i-gear" :size="14" /></div>
        <div class="v num">{{ kpi.gearStock }}<small>件</small></div>
        <div class="d">{{ kpi.gearTotal }} 个品类在租</div>
      </div>
      <div class="kpi">
        <div class="t"><span>待处理报修</span><AppIcon name="i-maint" :size="14" /></div>
        <div class="v num" :style="{ color: kpi.pendingMaint > 0 ? 'var(--amber)' : '' }">
          {{ kpi.pendingMaint }}<small>单</small>
        </div>
        <div class="d">报修 + 维修中</div>
      </div>
    </div>

    <div class="grid g3 charts">
      <div class="card chart">
        <div class="ct"><h3>近 14 天票款趋势</h3><span class="more">累计 {{ money(kpi.revenue) }}</span></div>
        <div ref="c1" class="cv"></div>
      </div>
      <div class="card chart">
        <div class="ct"><h3>票型销量结构</h3><span class="more">按票数</span></div>
        <div ref="c2" class="cv"></div>
      </div>
      <div class="card chart">
        <div class="ct"><h3>装备品类出租件数</h3><span class="more">累计租出</span></div>
        <div ref="c3" class="cv"></div>
      </div>
      <div class="card chart">
        <div class="ct"><h3>押金状态分布</h3><span class="more">笔数</span></div>
        <div ref="c4" class="cv"></div>
      </div>
      <div class="card chart">
        <div class="ct"><h3>近 7 天订单量</h3><span class="more">按下单日</span></div>
        <div ref="c5" class="cv"></div>
      </div>
      <div class="card chart">
        <div class="ct"><h3>雪道难度分布</h3><span class="more">共 {{ slopeCount }} 条</span></div>
        <div ref="c6" class="cv"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import AppIcon from '../../components/AppIcon.vue'
import http from '../../api/request'
import { money } from '../../utils/format'

const kpi = ref({})
const c1 = ref(null); const c2 = ref(null); const c3 = ref(null)
const c4 = ref(null); const c5 = ref(null); const c6 = ref(null)
const charts = []
let data = null

// data 是普通变量（不参与响应式），页头计数必须单独用 ref 承接，否则永远是 0
const slopeCount = ref(0)

const AXIS = {
  axisLine: { lineStyle: { color: '#e1e8ee' } },
  axisTick: { show: false },
  axisLabel: { color: '#8496a4', fontSize: 10.5 },
  splitLine: { lineStyle: { color: '#edf2f6' } }
}

function make(el, option) {
  const c = echarts.init(el)
  c.setOption(option)
  charts.push(c)
  return c
}

function render() {
  const ch = data.charts || {}

  make(c1.value, {
    grid: { left: 44, right: 12, top: 14, bottom: 22 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: ch.revenue?.days || [], ...AXIS, splitLine: { show: false } },
    yAxis: { type: 'value', ...AXIS },
    series: [{
      type: 'line', smooth: true, symbol: 'circle', symbolSize: 4,
      data: ch.revenue?.amount || [],
      lineStyle: { color: '#123a5e', width: 2 },
      itemStyle: { color: '#123a5e' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(46,143,192,.28)' },
          { offset: 1, color: 'rgba(46,143,192,.02)' }
        ])
      }
    }]
  })

  make(c2.value, {
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 张（{d}%）' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { color: '#4c5f6e', fontSize: 10.5 } },
    color: ['#123a5e', '#2e8fc0', '#e08a2e', '#7fa8c4'],
    series: [{
      type: 'pie', radius: ['42%', '66%'], center: ['50%', '44%'],
      data: ch.typeSales || [],
      label: { fontSize: 10.5, color: '#4c5f6e', formatter: '{b}\n{c}' },
      labelLine: { length: 8, length2: 6 }
    }]
  })

  make(c3.value, {
    grid: { left: 52, right: 20, top: 14, bottom: 20 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', ...AXIS },
    yAxis: { type: 'category', data: (ch.gearCategory || []).map(x => x.name), ...AXIS, splitLine: { show: false } },
    series: [{
      type: 'bar', barWidth: 14,
      data: (ch.gearCategory || []).map(x => x.value),
      itemStyle: { color: '#2e8fc0', borderRadius: [0, 3, 3, 0] }
    }]
  })

  make(c4.value, {
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 笔' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { color: '#4c5f6e', fontSize: 10.5 } },
    color: ['#a9b8c4', '#e08a2e', '#2c8c63', '#c4453f'],
    series: [{
      type: 'pie', radius: ['46%', '68%'], center: ['50%', '44%'],
      data: ch.deposit || [],
      label: { show: false }
    }]
  })

  make(c5.value, {
    grid: { left: 36, right: 12, top: 14, bottom: 22 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'category', data: ch.week?.days || [], ...AXIS, splitLine: { show: false } },
    yAxis: { type: 'value', ...AXIS },
    series: [{
      type: 'bar', barWidth: 16,
      data: ch.week?.count || [],
      itemStyle: { color: '#e08a2e', borderRadius: [3, 3, 0, 0] }
    }]
  })

  make(c6.value, {
    grid: { left: 36, right: 12, top: 18, bottom: 22 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'category', data: (ch.slopeLevel || []).map(x => x.name), ...AXIS, splitLine: { show: false } },
    yAxis: { type: 'value', ...AXIS },
    series: [{
      type: 'bar', barWidth: 26,
      data: (ch.slopeLevel || []).map((x, i) => ({
        value: x.value,
        itemStyle: { color: ['#7fa8c4', '#2e8fc0', '#123a5e', '#e08a2e'][i] || '#123a5e', borderRadius: [3, 3, 0, 0] }
      }))
    }]
  })
}

function resize() {
  charts.forEach(c => c.resize())
}

onMounted(async () => {
  try {
    data = await http.get('/stat/dashboard')
    kpi.value = data.kpi || {}
    slopeCount.value = (data.charts?.slopeLevel || []).reduce((a, b) => a + (Number(b.value) || 0), 0)
    await nextTick()
    render()
    window.addEventListener('resize', resize)
  } catch (e) {
    /* 拦截器已提示 */
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  charts.forEach(c => c.dispose())
})
</script>

<style scoped>
.dash { height: calc(100vh - 96px); display: flex; flex-direction: column; gap: 12px; }
.grid.g6 { grid-template-columns: repeat(6, minmax(0, 1fr)); }
.kpis .kpi { padding: 10px 14px; }
.kpis .kpi .v { font-size: 22px; }
.charts { flex: 1; min-height: 0; grid-template-rows: 1fr 1fr; }
.chart { margin: 0; display: flex; flex-direction: column; padding: 12px 14px; min-height: 0; }
.chart .ct { margin-bottom: 4px; }
.chart .cv { flex: 1; min-height: 0; }
</style>
