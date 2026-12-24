<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { noticeApi, type NoticeVO } from '@/api/notices'

// 公告列表（10 §4.6）：置顶、启停、生效期、展示日期
const router = useRouter()
const SIZE = 20

const items = ref<NoticeVO[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const errorMsg = ref('')
const totalPages = () => Math.max(1, Math.ceil(total.value / SIZE))

function fmt(iso?: string | null): string {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return '—'
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function period(n: NoticeVO): string {
  if (!n.startAt && !n.endAt) return '长期'
  return `${n.startAt ? fmt(n.startAt) : '即日起'} ~ ${n.endAt ? fmt(n.endAt) : '长期'}`
}

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await noticeApi.list(page.value, SIZE)
    items.value = res.records
    total.value = res.total
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

function goPage(p: number) {
  if (p < 1 || p > totalPages()) return
  page.value = p
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="toolbar">
      <span class="hint">小程序公告栏按「置顶优先、展示日期倒序」展示生效中的启用公告。</span>
      <button class="btn-primary btn-inline" @click="router.push({ name: 'notice-new' })">＋ 新建公告</button>
    </div>

    <div class="card">
      <p v-if="loading" class="state">加载中…</p>
      <p v-else-if="errorMsg" class="state error">
        {{ errorMsg }}
        <button class="btn-ghost btn-sm" @click="load">重试</button>
      </p>
      <p v-else-if="items.length === 0" class="state">还没有公告，点右上角「新建公告」。</p>
      <table v-else class="tbl">
        <thead>
          <tr>
            <th>标题</th>
            <th>置顶</th>
            <th>状态</th>
            <th>生效期</th>
            <th>展示日期</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="n in items" :key="n.id">
            <td class="title-cell">{{ n.title }}</td>
            <td>
              <span v-if="n.pinned" class="badge pin">置顶</span>
              <span v-else class="muted">—</span>
            </td>
            <td>
              <span class="badge" :class="n.enabled ? 'on' : 'off'">{{ n.enabled ? '启用' : '停用' }}</span>
            </td>
            <td>{{ period(n) }}</td>
            <td>{{ fmt(n.publishedAt) }}</td>
            <td>
              <button class="link-btn" @click="router.push({ name: 'notice-edit', params: { id: n.id } })">编辑</button>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-if="total > 0" class="pager">
        <span>共 {{ total }} 条 · 第 {{ page }} / {{ totalPages() }} 页</span>
        <button class="btn-ghost btn-sm" :disabled="page <= 1" @click="goPage(page - 1)">上一页</button>
        <button class="btn-ghost btn-sm" :disabled="page >= totalPages()" @click="goPage(page + 1)">下一页</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  gap: 10px;
}

.hint {
  color: var(--ink-3);
  font-size: 13px;
}

.btn-inline {
  width: auto;
  padding: 9px 18px;
  letter-spacing: 1px;
}

.btn-sm {
  padding: 4px 12px;
  font-size: 13px;
}

.card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 8px 16px 16px;
  min-height: 200px;
}

.state {
  color: var(--ink-2);
  padding: 32px 0;
  text-align: center;
}

.state.error {
  color: #b3402e;
}

.tbl {
  width: 100%;
  border-collapse: collapse;
}

.tbl th,
.tbl td {
  text-align: left;
  padding: 12px 8px;
  border-bottom: 1px solid var(--line);
  font-size: 14px;
}

.tbl th {
  color: var(--ink-3);
  font-weight: 500;
  font-size: 13px;
}

.title-cell {
  font-weight: 600;
}

.muted {
  color: var(--ink-3);
}

.badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
}

.badge.on {
  background: #e6f0e2;
  color: #3d6b33;
}

.badge.off {
  background: #f3e6e3;
  color: #9a4a3a;
}

.badge.pin {
  background: #fbeed7;
  color: #8a5a14;
}

.link-btn {
  background: none;
  border: none;
  color: var(--accent);
  cursor: pointer;
  padding: 0 8px 0 0;
  font-size: 14px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
  padding-top: 12px;
  color: var(--ink-2);
  font-size: 13px;
}
</style>
