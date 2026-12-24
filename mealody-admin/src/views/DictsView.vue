<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { dictApi, type DictItem } from '@/api/dicts'

// 字典与标签（10 §4.4）：四 Tab、新增、改名、排序、启停；code 新建后不改
const TABS = [
  { type: 'cuisine', label: '菜系' },
  { type: 'dish_category', label: '菜品类型' },
  { type: 'taste', label: '口味' },
  { type: 'avoid', label: '忌口' }
]

const activeType = ref('cuisine')
const items = ref<DictItem[]>([])
const loading = ref(false)
const errorMsg = ref('')

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await dictApi.list(activeType.value)
    items.value = res.records
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

function switchTab(type: string) {
  if (activeType.value === type) return
  activeType.value = type
  load()
}

// 新增 / 编辑弹窗
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ code: '', name: '', sort: 0 })
const dialogError = ref('')
const saving = ref(false)

function nextSort(): number {
  const max = items.value.reduce((acc, it) => Math.max(acc, it.sort), 0)
  return max + 10
}

function openCreate() {
  editingId.value = null
  form.code = ''
  form.name = ''
  form.sort = nextSort()
  dialogError.value = ''
  dialogVisible.value = true
}

function openEdit(it: DictItem) {
  editingId.value = it.id
  form.code = it.code
  form.name = it.name
  form.sort = it.sort
  dialogError.value = ''
  dialogVisible.value = true
}

async function saveDialog() {
  dialogError.value = ''
  if (!form.name.trim()) {
    dialogError.value = '请输入名称'
    return
  }
  if (editingId.value === null && !/^[a-z][a-z0-9_]{0,31}$/.test(form.code)) {
    dialogError.value = '编码须小写字母开头，仅含小写字母/数字/下划线，最长 32'
    return
  }
  saving.value = true
  try {
    if (editingId.value === null) {
      await dictApi.create({
        type: activeType.value,
        code: form.code,
        name: form.name.trim(),
        sort: form.sort
      })
    } else {
      await dictApi.update(editingId.value, { name: form.name.trim(), sort: form.sort })
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    dialogError.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

// 启停属于危险操作，先确认（10 §三.5）
async function toggleEnabled(it: DictItem) {
  const action = it.enabled ? '停用' : '启用'
  if (!window.confirm(`确定${action}「${it.name}」吗？`)) return
  try {
    await dictApi.update(it.id, { enabled: !it.enabled })
    await load()
  } catch (e) {
    window.alert(e instanceof Error ? e.message : '操作失败')
  }
}

onMounted(load)
</script>

<template>
  <div class="dict-page">
    <div class="toolbar">
      <div class="tabs">
        <button
          v-for="t in TABS"
          :key="t.type"
          class="tab"
          :class="{ active: activeType === t.type }"
          @click="switchTab(t.type)"
        >
          {{ t.label }}
        </button>
      </div>
      <button class="btn-primary btn-inline" @click="openCreate">＋ 新增</button>
    </div>

    <div class="card">
      <p v-if="loading" class="state">加载中…</p>
      <p v-else-if="errorMsg" class="state error">
        {{ errorMsg }}
        <button class="btn-ghost btn-sm" @click="load">重试</button>
      </p>
      <p v-else-if="items.length === 0" class="state">暂无字典项，点右上角「新增」添加。</p>
      <table v-else class="dict-table">
        <thead>
          <tr>
            <th>编码</th>
            <th>名称</th>
            <th>排序</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="it in items" :key="it.id" :class="{ disabled: !it.enabled }">
            <td><code>{{ it.code }}</code></td>
            <td>{{ it.name }}</td>
            <td>{{ it.sort }}</td>
            <td>
              <span class="badge" :class="it.enabled ? 'on' : 'off'">
                {{ it.enabled ? '启用' : '停用' }}
              </span>
            </td>
            <td class="ops">
              <button class="link-btn" @click="openEdit(it)">编辑</button>
              <button class="link-btn danger" @click="toggleEnabled(it)">
                {{ it.enabled ? '停用' : '启用' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 新增 / 编辑弹窗 -->
    <div v-if="dialogVisible" class="mask" @click.self="dialogVisible = false">
      <div class="dialog">
        <h4>{{ editingId === null ? '新增' : '编辑' }}字典项</h4>
        <label class="field">
          <span>编码 code</span>
          <input v-model.trim="form.code" type="text" :disabled="editingId !== null" placeholder="如 xiang" />
          <small v-if="editingId !== null">code 新建后不可修改</small>
        </label>
        <label class="field">
          <span>名称</span>
          <input v-model="form.name" type="text" maxlength="64" placeholder="显示名称" />
        </label>
        <label class="field">
          <span>排序</span>
          <input v-model.number="form.sort" type="number" />
        </label>
        <p v-if="dialogError" class="dialog-error">{{ dialogError }}</p>
        <div class="dialog-actions">
          <button class="btn-ghost" @click="dialogVisible = false">取消</button>
          <button class="btn-primary btn-inline" :disabled="saving" @click="saveDialog">
            {{ saving ? '保存中…' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.tabs {
  display: flex;
  gap: 8px;
}

.tab {
  padding: 7px 18px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: var(--card);
  color: var(--ink-2);
  cursor: pointer;
  font-size: 14px;
}

.tab.active {
  background: var(--accent);
  border-color: var(--accent);
  color: #fff;
}

.btn-inline {
  width: auto;
  padding: 9px 20px;
  letter-spacing: 1px;
}

.btn-sm {
  margin-left: 10px;
  padding: 3px 10px;
  font-size: 12px;
}

.card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 8px 16px;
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

.dict-table {
  width: 100%;
  border-collapse: collapse;
}

.dict-table th,
.dict-table td {
  text-align: left;
  padding: 12px 8px;
  border-bottom: 1px solid var(--line);
  font-size: 14px;
}

.dict-table th {
  color: var(--ink-3);
  font-weight: 500;
  font-size: 13px;
}

.dict-table tr.disabled td {
  opacity: 0.55;
}

.dict-table code {
  background: var(--paper);
  padding: 2px 6px;
  border-radius: 4px;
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

/* 弹窗 */
.mask {
  position: fixed;
  inset: 0;
  background: rgba(61, 52, 44, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
}

.dialog {
  width: 380px;
  background: var(--card);
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.18);
}

.dialog h4 {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  margin-bottom: 18px;
  font-size: 17px;
}

.field {
  display: block;
  margin-bottom: 14px;
}

.field span {
  display: block;
  font-size: 13px;
  color: var(--ink-2);
  margin-bottom: 5px;
}

.field small {
  color: var(--ink-3);
  font-size: 12px;
}

.field input {
  width: 100%;
  padding: 9px 11px;
  border: 1px solid var(--line);
  border-radius: 8px;
  font-size: 14px;
  background: #fff;
}

.field input:disabled {
  background: var(--paper);
  color: var(--ink-3);
}

.dialog-error {
  color: #b3402e;
  font-size: 13px;
  margin: 0 0 10px;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 6px;
}
</style>
