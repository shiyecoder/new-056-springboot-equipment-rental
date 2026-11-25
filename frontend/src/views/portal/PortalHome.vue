<template>
  <div>
    <div class="hero">
      <div class="pwrap">
        <div style="display: flex; justify-content: space-between; align-items: flex-end; gap: 40px">
          <div>
            <h2>雪线 · 今日雪况良好</h2>
            <p>
              8 条雪道已开放 {{ open }} 条，缆车全部运行。雪票分时预约，装备按尺码预订，
              到场报取件码即可领取，不必再排两次队。
            </p>
            <div class="k">
              <div><span>今日在园</span><b class="num">{{ inPark }}</b></div>
              <div><span>开放雪道</span><b class="num">{{ open }} / {{ slopes.length }}</b></div>
              <div><span>雪票起价</span><b class="num">¥{{ minPrice }}</b></div>
              <div><span>可租装备</span><b class="num">{{ gearCount }}</b></div>
            </div>
            <div style="margin-top: 22px">
              <el-button type="primary" size="large" style="background: var(--amber); border-color: var(--amber); color: #2a1b05"
                         @click="$router.push('/portal/buy')">立即购票</el-button>
              <el-button size="large" style="margin-left: 10px; background: transparent; color: #dbe8f2; border-color: rgba(255,255,255,.3)"
                         @click="$router.push('/portal/slope')">查看雪场实况</el-button>
            </div>
          </div>
          <div class="poster" style="width: 340px; height: 210px; flex: 0 0 340px">
            <img :src="heroImg" alt="雪场" />
          </div>
        </div>
      </div>
    </div>

    <div class="pwrap" style="padding-top: 26px">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px">
        <h3 style="font-size: 17px; margin: 0">在售雪票</h3>
        <a href="#/portal/buy" style="color: var(--ice); font-size: 12.5px">全部票型 →</a>
      </div>
      <div class="grid g4">
        <div v-for="t in types" :key="t.id" class="scard" style="cursor: pointer" @click="$router.push('/portal/buy')">
          <div class="poster" style="height: 118px"><img :src="t.coverImage" /></div>
          <div class="bd">
            <div class="tt">{{ t.name }}</div>
            <div class="mm">{{ t.periodText }} · {{ t.startTime?.slice(0, 5) }}–{{ t.endTime?.slice(0, 5) }}</div>
            <div class="pr">
              <b><i>¥</i>{{ t.price }}</b>
              <span class="tag t-ice">{{ t.periodText }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="pwrap" style="padding-top: 26px">
      <div class="grid" style="grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr); align-items: start">
        <div class="card">
          <div class="ct"><h3>雪道拥挤度</h3><a class="more" href="#/portal/slope">实时实况 →</a></div>
          <div v-for="s in slopes.slice(0, 6)" :key="s.id" class="slope-row">
            <div style="display: flex; align-items: center; gap: 10px; min-width: 0">
              <img :src="s.image" style="width: 54px; height: 38px; object-fit: cover; border-radius: 5px" />
              <div style="min-width: 0">
                <div style="font-size: 13px">{{ s.name }}</div>
                <div class="hint">{{ s.levelText }} · {{ s.lengthM }}m</div>
              </div>
            </div>
            <div class="crowd">
              <div class="bars">
                <i v-for="i in 4" :key="i" :class="i <= s.crowdLevel ? 'on-' + s.crowdLevel : ''"></i>
              </div>
              <span class="txt">{{ s.crowdText }}</span>
              <span class="tag" :class="s.status === 1 ? 't-ok' : s.status === 2 ? 't-bad' : 't-warn'">{{ s.statusText }}</span>
            </div>
          </div>
        </div>

        <div>
          <div class="card">
            <div class="ct"><h3>雪场公告</h3></div>
            <div v-for="n in notices" :key="n.id" class="notice">
              <div style="font-size: 13px; font-weight: 500">{{ n.title }}</div>
              <div class="hint" style="margin-top: 3px">{{ fmtDateTime(n.publishAt) }}</div>
            </div>
            <div v-if="!notices.length" class="empty">暂无公告</div>
          </div>

          <div class="card">
            <div class="ct"><h3>我的最近订单</h3><a class="more" href="#/portal/orders">全部 →</a></div>
            <div v-for="o in myOrders" :key="o.id" class="order-mini">
              <div>
                <div class="mono" style="font-size: 12px">{{ o.orderNo }}</div>
                <div class="hint">{{ o.visitDate }} · {{ o.ticketTypeName }}</div>
              </div>
              <span class="tag" :class="orderTag(o.status)">{{ o.statusText }}</span>
            </div>
            <div v-if="!myOrders.length" class="empty">还没有订单，去挑一张雪票吧</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '../../api/request'
import { fmtDateTime, orderTag } from '../../utils/format'

const types = ref([])
const slopes = ref([])
const notices = ref([])
const myOrders = ref([])
const inPark = ref(0)
const gearCount = ref(0)
const heroImg = ref('/uploads/seed/slope/01.jpg')

const open = computed(() => slopes.value.filter(s => s.status === 1).length)
const minPrice = computed(() => {
  const p = types.value.map(t => Number(t.price)).filter(n => n > 0)
  return p.length ? Math.min(...p).toFixed(0) : '—'
})

onMounted(async () => {
  try {
    const [t, rt, n, o, g] = await Promise.all([
      http.get('/ticket/type/on-sale'),
      http.get('/slope/realtime'),
      http.get('/public/notice/list', { params: { limit: 4 } }),
      http.get('/order/mine', { params: { page: 1, size: 3 } }),
      http.get('/gear/rentable')
    ])
    types.value = t
    slopes.value = rt.slopes
    inPark.value = rt.inPark
    notices.value = n
    myOrders.value = o.records
    gearCount.value = g.length
  } catch (e) {
    /* 拦截器已提示 */
  }
})
</script>

<style scoped>
.slope-row {
  display: flex; align-items: center; justify-content: space-between; gap: 12px;
  padding: 8px 0; border-bottom: 1px solid var(--line2);
}
.slope-row:last-child { border-bottom: none; }
.notice { padding: 8px 0; border-bottom: 1px solid var(--line2); }
.notice:last-child { border-bottom: none; }
.order-mini {
  display: flex; align-items: center; justify-content: space-between;
  padding: 8px 0; border-bottom: 1px solid var(--line2);
}
.order-mini:last-child { border-bottom: none; }
</style>
