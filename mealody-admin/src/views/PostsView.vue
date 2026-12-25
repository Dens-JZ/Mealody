<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { postApi, carouselApi, type PostListItem, type CarouselSlotVO } from '@/api/posts'

// 帖子与轮播（10 §4.5）：帖子列表 + 轮播位（顺序、启停；展示文案来自绑定的帖子）
const router = useRouter()
const SIZE = 20

const STATUS_TEXT: Record<string, string> = { draft: '草稿', published: '已发布' }

// ---------- 帖子列表 ----------
const items = ref<PostListItem[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const errorMsg = ref('')
const totalPages = () => Math.max(1, Math.ceil(total.value / SIZE))

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await postApi.list({ page: page.value, size: SIZE })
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

// ---------- 轮播位 ----------
interface SlotDraft {
  postId: number
  sort: number
  enabled: boolean
  title: string
  emoji?: string | null
  columnName?: string | null
  postStatus: string
}

const slots = ref<SlotDraft[]>([])
const allPosts = ref<PostListItem[]>([])
const pickPostId = ref<string>('')
const carouselMsg = ref('')
const carouselSaving = ref(false)
const carouselLoading = ref(false)
const carouselError = ref('')

async function loadCarousel() {
  carouselLoading.value = true
  carouselError.value = ''
  try {
    const list: CarouselSlotVO[] = await carouselApi.list()
    slots.value = list.map(s => ({
      postId: s.postId,
      sort: s.sort,
      enabled: s.enabled,
      title: s.title,
      emoji: s.emoji,
      columnName: s.columnName,
      postStatus: s.postStatus
    }))
  } catch (e) {
    carouselError.value = e instanceof Error ? e.message : '轮播加载失败'
  } finally {
    carouselLoading.value = false
  }
}

function reloadCarousel() {
  loadCarousel()
  loadAllPosts()
}

async function loadAllPosts() {
  try {
    allPosts.value = (await postApi.list({ page: 1, size: 100 })).records
  } catch {
    // 下拉选项拿不到不阻塞页面
  }
}

function addSlot() {
  if (!pickPostId.value) return
  const pid = Number(pickPostId.value)
  if (slots.value.some(s => s.postId === pid)) {
    window.alert('该帖子已在轮播中')
    return
  }
  const p = allPosts.value.find(x => x.id === pid)
  slots.value.push({
    postId: pid,
    sort: slots.value.length + 1,
    enabled: true,
    title: p?.title ?? `帖子 ${pid}`,
    emoji: p?.emoji,
    columnName: p?.columnName,
    postStatus: p?.status ?? 'draft'
  })
  pickPostId.value = ''
  carouselMsg.value = ''
}

function moveSlot(i: number, delta: number) {
  const j = i + delta
  if (j < 0 || j >= slots.value.length) return
  const arr = slots.value
  ;[arr[i], arr[j]] = [arr[j], arr[i]]
  arr.forEach((s, idx) => { s.sort = idx + 1 })
  carouselMsg.value = ''
}

function removeSlot(i: number) {
  slots.value.splice(i, 1)
  slots.value.forEach((s, idx) => { s.sort = idx + 1 })
  carouselMsg.value = ''
}

async function saveCarousel() {
  carouselSaving.value = true
  carouselMsg.value = ''
  try {
    await carouselApi.save(slots.value.map((s, i) => ({ postId: s.postId, sort: i + 1, enabled: s.enabled })))
    carouselMsg.value = '轮播已保存'
    await loadCarousel()
  } catch (e) {
    window.alert(e instanceof Error ? e.message : '轮播保存失败')
  } finally {
    carouselSaving.value = false
  }
}

onMounted(() => {
  load()
  reloadCarousel()
})
</script>

<template>
  <div class="posts-page">
    <!-- 轮播位 -->
    <section class="card">
      <div class="section-head">
        <h3>首页轮播位</h3>
        <div class="add-row">
          <select v-model="pickPostId">
            <option value="">选择要挂到轮播的帖子</option>
            <option v-for="p in allPosts" :key="p.id" :value="String(p.id)">
              {{ p.title }}（{{ STATUS_TEXT[p.status] ?? p.status }}）
            </option>
          </select>
          <button class="btn-ghost btn-sm" @click="addSlot">＋ 添加</button>
          <button class="btn-primary btn-inline" :disabled="carouselSaving" @click="saveCarousel">
            {{ carouselSaving ? '保存中…' : '保存轮播' }}
          </button>
        </div>
      </div>
      <p v-if="carouselMsg" class="notice">{{ carouselMsg }}</p>
      <p v-if="carouselLoading" class="state">加载中…</p>
      <div v-else-if="carouselError" class="state error">
        <p>{{ carouselError }}</p>
        <button class="btn-ghost btn-sm" @click="reloadCarousel">重试</button>
      </div>
      <template v-else>
      <p v-if="slots.length === 0" class="state">还没有轮播位，先添加一个帖子。</p>
      <table v-else class="tbl">
        <thead>
          <tr>
            <th>顺序</th>
            <th>帖子（文案取自帖子）</th>
            <th>状态</th>
            <th>启用</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(s, i) in slots" :key="s.postId">
            <td>{{ i + 1 }}</td>
            <td>
              {{ s.emoji ? s.emoji + ' ' : '' }}{{ s.title }}
              <span class="kicker">{{ s.columnName ?? '' }}</span>
              <span v-if="s.postStatus !== 'published'" class="warn">（帖子未发布，小程序不展示）</span>
            </td>
            <td>{{ STATUS_TEXT[s.postStatus] ?? s.postStatus }}</td>
            <td>
              <input v-model="s.enabled" type="checkbox" @change="carouselMsg = ''" />
            </td>
            <td class="ops">
              <button class="link-btn" :disabled="i === 0" @click="moveSlot(i, -1)">上移</button>
              <button class="link-btn" :disabled="i === slots.length - 1" @click="moveSlot(i, 1)">下移</button>
              <button class="link-btn danger" @click="removeSlot(i)">移除</button>
            </td>
          </tr>
        </tbody>
      </table>
      </template>
    </section>

    <!-- 帖子列表 -->
    <section class="card">
      <div class="section-head">
        <h3>帖子列表</h3>
        <button class="btn-primary btn-inline" @click="router.push({ name: 'post-new' })">＋ 新建帖子</button>
      </div>

      <p v-if="loading" class="state">加载中…</p>
      <p v-else-if="errorMsg" class="state error">
        {{ errorMsg }}
        <button class="btn-ghost btn-sm" @click="load">重试</button>
      </p>
      <p v-else-if="items.length === 0" class="state">还没有帖子，点右上角「新建帖子」。</p>
      <table v-else class="tbl">
        <thead>
          <tr>
            <th>标题</th>
            <th>栏目</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="it in items" :key="it.id">
            <td>{{ it.emoji ? it.emoji + ' ' : '' }}{{ it.title }}</td>
            <td>{{ it.columnName ?? '—' }}</td>
            <td>
              <span class="badge" :class="it.status">{{ STATUS_TEXT[it.status] ?? it.status }}</span>
            </td>
            <td class="time">{{ (it.updatedAt ?? '').replace('T', ' ').slice(0, 16) }}</td>
            <td class="ops">
              <button class="link-btn" @click="router.push({ name: 'post-edit', params: { id: it.id } })">编辑</button>
            </td>
          </tr>
        </tbody>
      </table>

      <div v-if="total > 0" class="pager">
        <span>共 {{ total }} 条 · 第 {{ page }} / {{ totalPages() }} 页</span>
        <button class="btn-ghost btn-sm" :disabled="page <= 1" @click="goPage(page - 1)">上一页</button>
        <button class="btn-ghost btn-sm" :disabled="page >= totalPages()" @click="goPage(page + 1)">下一页</button>
      </div>
    </section>
  </div>
</template>

<style scoped>
.card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.section-head h3 {
  font-size: 16px;
}

.add-row {
  display: flex;
  gap: 8px;
  align-items: center;
}

.add-row select {
  padding: 7px 10px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  font-size: 13px;
  max-width: 280px;
}

.btn-inline {
  width: auto;
  padding: 8px 18px;
  letter-spacing: 1px;
}

.btn-sm {
  padding: 5px 12px;
  font-size: 13px;
}

.state {
  color: var(--ink-2);
  padding: 24px 0;
  text-align: center;
}

.state.error {
  color: #b3402e;
}

.notice {
  color: #3d6b33;
  font-size: 13px;
  margin: 0 0 8px;
}

.tbl {
  width: 100%;
  border-collapse: collapse;
}

.tbl th,
.tbl td {
  text-align: left;
  padding: 11px 8px;
  border-bottom: 1px solid var(--line);
  font-size: 14px;
}

.tbl th {
  color: var(--ink-3);
  font-weight: 500;
  font-size: 13px;
}

.kicker {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-3);
}

.warn {
  margin-left: 8px;
  font-size: 12px;
  color: #b3402e;
}

.time {
  color: var(--ink-2);
  white-space: nowrap;
}

.badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
}

.badge.published {
  background: #e6f0e2;
  color: #3d6b33;
}

.badge.draft {
  background: #eef0f3;
  color: #55606e;
}

.ops {
  white-space: nowrap;
}

.link-btn {
  background: none;
  border: none;
  color: var(--accent);
  cursor: pointer;
  padding: 0 8px 0 0;
  font-size: 14px;
}

.link-btn.danger {
  color: #b3402e;
}

.link-btn:disabled {
  color: var(--ink-3);
  cursor: default;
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
