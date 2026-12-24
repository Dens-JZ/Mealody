<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { recipeApi, type RecipeListItem } from '@/api/recipes'
import { dictApi, type DictItem } from '@/api/dicts'

// 菜谱列表（10 §4.2）：状态 / 菜系 / 关键词筛选、新建、编辑、上架、下架、删除、批量下架
const router = useRouter()
const SIZE = 20

const items = ref<RecipeListItem[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const errorMsg = ref('')
const notice = ref('')

const filter = reactive({ status: '', cuisine: '', q: '' })
const cuisines = ref<DictItem[]>([])
const dishTypes = ref<DictItem[]>([])
const selectedIds = ref<number[]>([])

const STATUS_TEXT: Record<string, string> = { draft: '草稿', published: '已上架', unpublished: '已下架' }
const cuisineName = (code: string) => cuisines.value.find(c => c.code === code)?.name ?? code
const dishTypeName = (code: string) => dishTypes.value.find(c => c.code === code)?.name ?? code
const totalPages = () => Math.max(1, Math.ceil(total.value / SIZE))

async function loadDictNames() {
  try {
    const [c, d] = await Promise.all([dictApi.list('cuisine'), dictApi.list('dish_category')])
    cuisines.value = c.records
    dishTypes.value = d.records
  } catch {
    // 字典名拿不到时列表里退回显示 code，不阻塞主流程
  }
}

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await recipeApi.list({
      status: filter.status || undefined,
      cuisine: filter.cuisine || undefined,
      q: filter.q.trim() || undefined,
      page: page.value,
      size: SIZE
    })
    items.value = res.records
    total.value = res.total
    selectedIds.value = selectedIds.value.filter(id => res.records.some(r => r.id === id))
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

function search() {
  notice.value = ''
  page.value = 1
  load()
}

function resetFilter() {
  filter.status = ''
  filter.cuisine = ''
  filter.q = ''
  search()
}

function goPage(p: number) {
  if (p < 1 || p > totalPages()) return
  page.value = p
  load()
}

function toggleSelect(id: number) {
  const i = selectedIds.value.indexOf(id)
  if (i >= 0) selectedIds.value.splice(i, 1)
  else selectedIds.value.push(id)
}

function toggleAll() {
  if (selectedIds.value.length === items.value.length) selectedIds.value = []
  else selectedIds.value = items.value.map(r => r.id)
}

async function doPublish(it: RecipeListItem) {
  if (!window.confirm(`确定上架「${it.name}」吗？`)) return
  try {
    await recipeApi.publish(it.id)
    await load()
  } catch (e) {
    window.alert(e instanceof Error ? e.message : '上架失败')
  }
}

async function doUnpublish(it: RecipeListItem) {
  if (!window.confirm(`确定下架「${it.name}」吗？下架后小程序不再展示该菜。`)) return
  try {
    await recipeApi.unpublish(it.id)
    await load()
  } catch (e) {
    window.alert(e instanceof Error ? e.message : '下架失败')
  }
}

async function doRemove(it: RecipeListItem) {
  if (!window.confirm(`确定删除「${it.name}」吗？`)) return
  try {
    await recipeApi.remove(it.id)
    await load()
  } catch (e) {
    window.alert(e instanceof Error ? e.message : '删除失败')
  }
}

async function doBatchUnpublish() {
  if (selectedIds.value.length === 0) return
  if (!window.confirm(`确定批量下架选中的 ${selectedIds.value.length} 道菜谱吗？`)) return
  try {
    const n = await recipeApi.unpublishBatch(selectedIds.value)
    selectedIds.value = []
    await load()
    notice.value = `已下架 ${n} 条`
  } catch (e) {
    window.alert(e instanceof Error ? e.message : '批量下架失败')
  }
}

onMounted(() => {
  loadDictNames()
  load()
})
</script>

<template>
  <div class="recipe-page">
    <div class="filters">
      <select v-model="filter.status" @change="search">
        <option value="">全部状态</option>
        <option value="draft">草稿</option>
        <option value="published">已上架</option>
        <option value="unpublished">已下架</option>
      </select>
      <select v-model="filter.cuisine" @change="search">
        <option value="">全部菜系</option>
        <option v-for="c in cuisines" :key="c.code" :value="c.code">{{ c.name }}</option>
      </select>
      <input v-model="filter.q" type="text" placeholder="搜索菜名 / 简介关键词" @keyup.enter="search" />
      <button class="btn-ghost" @click="search">搜索</button>
      <button class="btn-ghost" @click="resetFilter">重置</button>
      <span class="spacer" />
      <button v-if="selectedIds.length > 0" class="btn-ghost danger" @click="doBatchUnpublish">
        批量下架（{{ selectedIds.length }}）
      </button>
      <button class="btn-primary btn-inline" @click="router.push({ name: 'recipe-new' })">＋ 新建菜谱</button>
    </div>

    <p v-if="notice" class="notice">{{ notice }}</p>

    <div class="card">
      <p v-if="loading" class="state">加载中…</p>
      <p v-else-if="errorMsg" class="state error">
        {{ errorMsg }}
        <button class="btn-ghost btn-sm" @click="load">重试</button>
      </p>
      <p v-else-if="items.length === 0" class="state">没有符合条件的菜谱，换个筛选条件试试。</p>
      <table v-else class="recipe-table">
        <thead>
          <tr>
            <th class="check">
              <input type="checkbox" :checked="items.length > 0 && selectedIds.length === items.length" @change="toggleAll" />
            </th>
            <th>名称</th>
            <th>菜系</th>
            <th>类型</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="it in items" :key="it.id">
            <td class="check">
              <input type="checkbox" :checked="selectedIds.includes(it.id)" @change="toggleSelect(it.id)" />
            </td>
            <td>
              <span class="name-cell">{{ it.emoji ? it.emoji + ' ' : '' }}{{ it.name }}</span>
            </td>
            <td>{{ cuisineName(it.cuisineCode) }}</td>
            <td>{{ dishTypeName(it.dishType) }}</td>
            <td>
              <span class="badge" :class="it.status">{{ STATUS_TEXT[it.status] ?? it.status }}</span>
            </td>
            <td class="time">{{ (it.updatedAt ?? '').replace('T', ' ').slice(0, 16) }}</td>
            <td class="ops">
              <button class="link-btn" @click="router.push({ name: 'recipe-edit', params: { id: it.id } })">编辑</button>
              <button v-if="it.status !== 'published'" class="link-btn" @click="doPublish(it)">上架</button>
              <button v-else class="link-btn" @click="doUnpublish(it)">下架</button>
              <button class="link-btn danger" @click="doRemove(it)">删除</button>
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
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  margin-bottom: 14px;
}

.filters select,
.filters input {
  padding: 8px 10px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  font-size: 14px;
}

.filters input {
  width: 220px;
}

.spacer {
  flex: 1;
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

.danger {
  color: #b3402e;
  border-color: #e3b9b0;
}

.notice {
  margin: 0 0 10px;
  color: #3d6b33;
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

.recipe-table {
  width: 100%;
  border-collapse: collapse;
}

.recipe-table th,
.recipe-table td {
  text-align: left;
  padding: 12px 8px;
  border-bottom: 1px solid var(--line);
  font-size: 14px;
}

.recipe-table th {
  color: var(--ink-3);
  font-weight: 500;
  font-size: 13px;
}

.check {
  width: 36px;
}

.name-cell {
  font-weight: 600;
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

.badge.unpublished {
  background: #f3e6e3;
  color: #9a4a3a;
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

.pager {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
  padding-top: 14px;
  color: var(--ink-2);
  font-size: 13px;
}
</style>
