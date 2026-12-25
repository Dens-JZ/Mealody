<script setup lang="ts">
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { recipeApi, type Ingredient, type RecipeSaveReq } from '@/api/recipes'
import { dictApi, type DictItem } from '@/api/dicts'

// 菜谱编辑（10 §4.3）：Tab 顺序 = 封面 → 基础 → 食材 → 做法 → 小贴士与配菜 → 标签
const route = useRoute()
const router = useRouter()
const recipeId = computed(() => (route.params.id ? Number(route.params.id) : null))

const TABS = ['封面', '基础', '食材', '做法', '小贴士与配菜', '标签']
const activeTab = ref(0)
const GROUP_OPTIONS = ['肉蛋水产', '蔬菜豆品', '调料辅料']
const DIFFICULTY_OPTIONS = ['简单', '中等', '较难']
const HEALTH_TAGS = ['高蛋白', '低脂高纤', '低碳水']
const SOURCE_OPTIONS = ['原创', '整理', '种子']
const STATUS_TEXT: Record<string, string> = { draft: '草稿', published: '已上架', unpublished: '已下架' }

const cuisines = ref<DictItem[]>([])
const dishTypes = ref<DictItem[]>([])
const tastes = ref<DictItem[]>([])
const avoids = ref<DictItem[]>([])

const form = reactive<RecipeSaveReq>({
  name: '',
  cuisineCode: '',
  dishType: '',
  minutes: null,
  difficulty: '',
  intro: '',
  coverImageUrl: '',
  emoji: '',
  ingredients: [],
  steps: [''],
  tips: '',
  pairing: '',
  tasteTags: [],
  healthTags: [],
  avoidTags: [],
  sortWeight: 0,
  source: '原创'
})
const status = ref('draft')
const loading = ref(false)
const saving = ref(false)
const errorMsg = ref('')
// 初载失败（拉字典 / 菜谱失败）：整页显示失败态 + 重试，不渲染空表单冒充数据
const loadError = ref('')
const notice = ref('')

async function loadDicts() {
  const [c, d, t, a] = await Promise.all([
    dictApi.list('cuisine'),
    dictApi.list('dish_category'),
    dictApi.list('taste'),
    dictApi.list('avoid')
  ])
  cuisines.value = c.records
  dishTypes.value = d.records
  tastes.value = t.records
  avoids.value = a.records
}

async function loadRecipe(id: number) {
  const r = await recipeApi.get(id)
  form.name = r.name
  form.cuisineCode = r.cuisineCode
  form.dishType = r.dishType
  form.minutes = r.minutes ?? null
  form.difficulty = r.difficulty ?? ''
  form.intro = r.intro ?? ''
  form.coverImageUrl = r.coverImageUrl ?? ''
  form.emoji = r.emoji ?? ''
  form.ingredients = r.ingredients.length > 0 ? r.ingredients : []
  form.steps = r.steps.length > 0 ? r.steps : ['']
  form.tips = r.tips ?? ''
  form.pairing = r.pairing ?? ''
  form.tasteTags = [...r.tasteTags]
  form.healthTags = [...r.healthTags]
  form.avoidTags = [...r.avoidTags]
  form.sortWeight = r.sortWeight ?? 0
  form.source = r.source ?? '原创'
  status.value = r.status
}

async function loadData() {
  loading.value = true
  loadError.value = ''
  errorMsg.value = ''
  try {
    await loadDicts()
    if (recipeId.value !== null) {
      await loadRecipe(recipeId.value)
    }
  } catch (e) {
    loadError.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadData)

// ---------- 食材行 ----------
function addIngredient() {
  form.ingredients.push({ name: '', amount: '', group: '蔬菜豆品' })
}

function removeIngredient(i: number) {
  form.ingredients.splice(i, 1)
}

// ---------- 步骤 ----------
const stepEls = ref<any[]>([])

function addStep() {
  form.steps.push('')
}

function removeStep(i: number) {
  form.steps.splice(i, 1)
  if (form.steps.length === 0) form.steps.push('')
}

function moveStep(i: number, delta: number) {
  const j = i + delta
  if (j < 0 || j >= form.steps.length) return
  const arr = form.steps
  ;[arr[i], arr[j]] = [arr[j], arr[i]]
}

/** 把选中文本包成 **加粗**；没有选中就插入占位词 */
function wrapBold(i: number) {
  const el = stepEls.value[i] as HTMLTextAreaElement | undefined
  const text = form.steps[i]
  const s = el?.selectionStart ?? text.length
  const e = el?.selectionEnd ?? text.length
  const sel = text.slice(s, e) || '加粗文字'
  form.steps[i] = text.slice(0, s) + '**' + sel + '**' + text.slice(e)
  nextTick(() => {
    if (!el) return
    el.focus()
    const pos = s + sel.length + 4
    el.setSelectionRange(pos, pos)
  })
}

// ---------- 标签多选 ----------
function toggleTag(list: string[], value: string) {
  const i = list.indexOf(value)
  if (i >= 0) list.splice(i, 1)
  else list.push(value)
}

// ---------- 保存 / 上架 ----------
function buildPayload(): RecipeSaveReq {
  const num = (v: number | null | undefined) => (typeof v === 'number' && !Number.isNaN(v) ? v : null)
  return {
    ...form,
    name: form.name.trim(),
    minutes: num(form.minutes),
    sortWeight: num(form.sortWeight),
    ingredients: form.ingredients
      .filter(i => i.name.trim() !== '')
      .map(i => ({ name: i.name.trim(), amount: i.amount.trim(), group: i.group })),
    steps: form.steps.map(s => s.trim()).filter(s => s !== '')
  }
}

async function save(): Promise<number | null> {
  const payload = buildPayload()
  if (recipeId.value !== null) {
    await recipeApi.update(recipeId.value, payload)
    return recipeId.value
  }
  const created = await recipeApi.create(payload)
  await router.replace({ name: 'recipe-edit', params: { id: created.id } })
  status.value = created.status
  return created.id
}

async function onSave() {
  errorMsg.value = ''
  notice.value = ''
  saving.value = true
  try {
    await save()
    notice.value = '已保存'
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

/** 前端先做上架必填校验（10 §4.3），通过后再保存并调发布接口 */
function precheckPublish(): string | null {
  const p = buildPayload()
  if (!p.name) return '上架前请填写菜名'
  if (!p.cuisineCode) return '上架前请选择菜系'
  if (!p.dishType) return '上架前请选择菜品类型'
  if (!p.coverImageUrl || !p.coverImageUrl.trim()) return '上架前请填写封面图 URL'
  if (p.ingredients.length === 0) return '上架前至少填写 1 个食材'
  if (p.steps.length === 0) return '上架前至少填写 1 个步骤'
  return null
}

async function onSaveAndPublish() {
  errorMsg.value = ''
  notice.value = ''
  const err = precheckPublish()
  if (err) {
    errorMsg.value = err
    return
  }
  saving.value = true
  try {
    const id = await save()
    if (id !== null) {
      await recipeApi.publish(id)
      status.value = 'published'
      notice.value = '已保存并上架'
    }
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '上架失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="edit-page">
    <div class="edit-head">
      <button class="btn-ghost" @click="router.push({ name: 'recipes' })">← 返回列表</button>
      <span class="head-title">{{ recipeId === null ? '新建菜谱' : '编辑菜谱' }}</span>
      <span class="badge" :class="status">{{ STATUS_TEXT[status] ?? status }}</span>
    </div>

    <p v-if="loading" class="state">加载中…</p>
    <div v-else-if="loadError" class="state error">
      <p>{{ loadError }}</p>
      <button class="btn-ghost btn-sm" @click="loadData">重试</button>
    </div>

    <template v-else>
      <p v-if="errorMsg" class="error-bar">{{ errorMsg }}</p>
      <p v-if="notice" class="notice-bar">{{ notice }}</p>

      <div class="tabs">
        <button
          v-for="(t, i) in TABS"
          :key="t"
          class="tab"
          :class="{ active: activeTab === i }"
          @click="activeTab = i"
        >
          {{ i + 1 }}. {{ t }}
        </button>
      </div>

      <div class="card">
        <!-- 1. 封面 -->
        <div v-show="activeTab === 0" class="panel">
          <label class="field">
            <span>封面图 URL</span>
            <input v-model.trim="form.coverImageUrl" type="text" placeholder="https://... 或 http://127.0.0.1:8578/images/..." />
          </label>
          <div v-if="form.coverImageUrl" class="cover-preview">
            <img :src="form.coverImageUrl" alt="封面预览" />
          </div>
          <p class="hint">保存草稿可不填；上架前必填（09 §七）。</p>
        </div>

        <!-- 2. 基础 -->
        <div v-show="activeTab === 1" class="panel">
          <div class="grid2">
            <label class="field">
              <span>名称 *</span>
              <input v-model="form.name" type="text" maxlength="64" placeholder="菜名" />
            </label>
            <label class="field">
              <span>菜系 *</span>
              <select v-model="form.cuisineCode">
                <option value="">请选择</option>
                <option v-for="c in cuisines" :key="c.code" :value="c.code">{{ c.name }}</option>
              </select>
            </label>
            <label class="field">
              <span>菜品类型 *</span>
              <select v-model="form.dishType">
                <option value="">请选择</option>
                <option v-for="d in dishTypes" :key="d.code" :value="d.code">{{ d.name }}</option>
              </select>
            </label>
            <label class="field">
              <span>耗时（分钟）</span>
              <input v-model.number="form.minutes" type="number" min="0" />
            </label>
            <label class="field">
              <span>难度</span>
              <select v-model="form.difficulty">
                <option value="">不填</option>
                <option v-for="d in DIFFICULTY_OPTIONS" :key="d" :value="d">{{ d }}</option>
              </select>
            </label>
            <label class="field">
              <span>emoji（可选）</span>
              <input v-model.trim="form.emoji" type="text" maxlength="8" placeholder="如 🌶️" />
            </label>
            <label class="field">
              <span>排序权重</span>
              <input v-model.number="form.sortWeight" type="number" />
            </label>
            <label class="field">
              <span>来源</span>
              <select v-model="form.source">
                <option v-for="s in SOURCE_OPTIONS" :key="s" :value="s">{{ s }}</option>
              </select>
            </label>
          </div>
          <label class="field">
            <span>简介</span>
            <textarea v-model="form.intro" rows="3" maxlength="255" placeholder="一两句话介绍这道菜" />
          </label>
        </div>

        <!-- 3. 食材 -->
        <div v-show="activeTab === 2" class="panel">
          <div v-for="(ing, i) in form.ingredients" :key="i" class="row">
            <input v-model="ing.name" type="text" placeholder="食材名称" class="w-name" />
            <input v-model="ing.amount" type="text" placeholder="用量，如 250g" class="w-amount" />
            <select v-model="ing.group" class="w-group">
              <option v-for="g in GROUP_OPTIONS" :key="g" :value="g">{{ g }}</option>
            </select>
            <button class="link-btn danger" @click="removeIngredient(i)">删除</button>
          </div>
          <p v-if="form.ingredients.length === 0" class="hint">还没有食材行。</p>
          <button class="btn-ghost btn-sm" @click="addIngredient">＋ 添加食材</button>
        </div>

        <!-- 4. 做法 -->
        <div v-show="activeTab === 3" class="panel">
          <div v-for="(step, i) in form.steps" :key="i" class="step-row">
            <span class="step-no">{{ i + 1 }}</span>
            <textarea
              :ref="(el: any) => { stepEls[i] = el }"
              v-model="form.steps[i]"
              rows="2"
              placeholder="这一步做什么，用 **文字** 标记加粗"
            />
            <div class="step-ops">
              <button class="link-btn" @click="wrapBold(i)">加粗</button>
              <button class="link-btn" :disabled="i === 0" @click="moveStep(i, -1)">上移</button>
              <button class="link-btn" :disabled="i === form.steps.length - 1" @click="moveStep(i, 1)">下移</button>
              <button class="link-btn danger" @click="removeStep(i)">删除</button>
            </div>
          </div>
          <button class="btn-ghost btn-sm" @click="addStep">＋ 添加步骤</button>
        </div>

        <!-- 5. 小贴士与配菜 -->
        <div v-show="activeTab === 4" class="panel">
          <label class="field">
            <span>小贴士</span>
            <textarea v-model="form.tips" rows="3" placeholder="容易翻车的点、替代食材等" />
          </label>
          <label class="field">
            <span>配菜建议 pairing（P0，详情页展示）</span>
            <input v-model="form.pairing" type="text" maxlength="255" placeholder="如：配一碗米饭和一份清淡时蔬" />
          </label>
        </div>

        <!-- 6. 标签 -->
        <div v-show="activeTab === 5" class="panel">
          <div class="chip-group">
            <span class="group-title">口味标签</span>
            <button
              v-for="t in tastes"
              :key="t.code"
              class="chip"
              :class="{ on: form.tasteTags.includes(t.code) }"
              @click="toggleTag(form.tasteTags, t.code)"
            >
              {{ t.name }}
            </button>
            <span v-if="tastes.length === 0" class="hint">暂无口味字典项</span>
          </div>
          <div class="chip-group">
            <span class="group-title">忌口标签</span>
            <button
              v-for="a in avoids"
              :key="a.code"
              class="chip"
              :class="{ on: form.avoidTags.includes(a.code) }"
              @click="toggleTag(form.avoidTags, a.code)"
            >
              {{ a.name }}
            </button>
            <span v-if="avoids.length === 0" class="hint">暂无忌口字典项</span>
          </div>
          <div class="chip-group">
            <span class="group-title">健康标签</span>
            <button
              v-for="h in HEALTH_TAGS"
              :key="h"
              class="chip"
              :class="{ on: form.healthTags.includes(h) }"
              @click="toggleTag(form.healthTags, h)"
            >
              {{ h }}
            </button>
          </div>
        </div>
      </div>

      <div class="actions">
        <button class="btn-ghost" :disabled="saving" @click="onSave">{{ saving ? '保存中…' : '保存' }}</button>
        <button class="btn-primary btn-inline" :disabled="saving" @click="onSaveAndPublish">保存并上架</button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.edit-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.head-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 17px;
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

.error-bar {
  background: #f9ece9;
  color: #b3402e;
  border: 1px solid #ecc8c0;
  border-radius: 8px;
  padding: 9px 12px;
  margin: 0 0 12px;
  font-size: 13px;
}

.notice-bar {
  background: #eaf2e6;
  color: #3d6b33;
  border: 1px solid #c9dfc0;
  border-radius: 8px;
  padding: 9px 12px;
  margin: 0 0 12px;
  font-size: 13px;
}

.state {
  color: var(--ink-2);
  text-align: center;
  padding: 40px 0;
}

.state.error {
  color: #b3402e;
}

.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.tab {
  padding: 7px 14px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: var(--card);
  color: var(--ink-2);
  cursor: pointer;
  font-size: 13px;
}

.tab.active {
  background: var(--accent);
  border-color: var(--accent);
  color: #fff;
}

.card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 20px;
  min-height: 220px;
}

.field {
  display: block;
  margin-bottom: 14px;
}

.field > span {
  display: block;
  font-size: 13px;
  color: var(--ink-2);
  margin-bottom: 5px;
}

.field input,
.field select,
.field textarea,
.panel input,
.panel select,
.panel textarea {
  width: 100%;
  padding: 9px 11px;
  border: 1px solid var(--line);
  border-radius: 8px;
  font-size: 14px;
  background: #fff;
  font-family: inherit;
}

.grid2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.hint {
  color: var(--ink-3);
  font-size: 13px;
}

.cover-preview {
  max-width: 320px;
  margin-bottom: 10px;
}

.cover-preview img {
  width: 100%;
  border-radius: 8px;
  border: 1px solid var(--line);
}

.row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
  align-items: center;
}

.w-name {
  flex: 2;
}

.w-amount {
  flex: 1;
}

.w-group {
  flex: 1;
}

.btn-sm {
  padding: 5px 14px;
  font-size: 13px;
}

.step-row {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
  align-items: flex-start;
}

.step-no {
  width: 22px;
  height: 22px;
  line-height: 22px;
  text-align: center;
  border-radius: 50%;
  background: var(--paper);
  border: 1px solid var(--line);
  font-size: 12px;
  margin-top: 8px;
  flex-shrink: 0;
}

.step-row textarea {
  flex: 1;
}

.step-ops {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.link-btn {
  background: none;
  border: none;
  color: var(--accent);
  cursor: pointer;
  font-size: 12px;
  padding: 1px 0;
  text-align: left;
}

.link-btn.danger {
  color: #b3402e;
}

.link-btn:disabled {
  color: var(--ink-3);
  cursor: default;
}

.chip-group {
  margin-bottom: 18px;
}

.group-title {
  display: inline-block;
  width: 84px;
  font-size: 13px;
  color: var(--ink-2);
}

.chip {
  display: inline-block;
  margin: 0 8px 8px 0;
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--ink-2);
  cursor: pointer;
  font-size: 13px;
}

.chip.on {
  background: var(--accent);
  border-color: var(--accent);
  color: #fff;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 16px;
}

.btn-inline {
  width: auto;
  padding: 10px 24px;
  letter-spacing: 1px;
}
</style>
