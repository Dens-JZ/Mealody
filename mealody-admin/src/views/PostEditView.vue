<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { postApi, type PostSaveReq } from '@/api/posts'
import { recipeApi, type RecipeListItem } from '@/api/recipes'

// 帖子编辑（10 §4.5）：栏目/标题/副标题/署名/emoji/封面/渐变/简单 Markdown 正文/关联菜谱/状态
const route = useRoute()
const router = useRouter()
const postId = computed(() => (route.params.id ? Number(route.params.id) : null))

const STATUS_TEXT: Record<string, string> = { draft: '草稿', published: '已发布' }
const COVER_STYLES = ['', 'warm', 'forest', 'ocean', 'night']

const form = reactive<PostSaveReq>({
  columnName: '',
  title: '',
  subtitle: '',
  byline: '',
  emoji: '',
  coverImageUrl: '',
  coverStyle: '',
  bodyMarkdown: '',
  relatedRecipeIds: [],
  status: 'draft'
})

const recipes = ref<RecipeListItem[]>([])
const loading = ref(false)
const saving = ref(false)
const errorMsg = ref('')
// 初载失败（拉帖子失败）：整页失败态 + 重试，不渲染空表单冒充数据
const loadError = ref('')
const notice = ref('')

async function loadRecipes() {
  try {
    recipes.value = (await recipeApi.list({ page: 1, size: 100 })).records
  } catch {
    // 关联菜谱选项加载失败不阻塞
  }
}

async function loadPost(id: number) {
  const p = await postApi.get(id)
  form.columnName = p.columnName ?? ''
  form.title = p.title
  form.subtitle = p.subtitle ?? ''
  form.byline = p.byline ?? ''
  form.emoji = p.emoji ?? ''
  form.coverImageUrl = p.coverImageUrl ?? ''
  form.coverStyle = p.coverStyle ?? ''
  form.bodyMarkdown = p.bodyMarkdown ?? ''
  form.relatedRecipeIds = [...p.relatedRecipeIds]
  form.status = p.status
}

async function loadData() {
  loading.value = true
  loadError.value = ''
  errorMsg.value = ''
  try {
    await loadRecipes()
    if (postId.value !== null) await loadPost(postId.value)
  } catch (e) {
    loadError.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadData)

function toggleRecipe(id: number) {
  const i = form.relatedRecipeIds.indexOf(id)
  if (i >= 0) form.relatedRecipeIds.splice(i, 1)
  else form.relatedRecipeIds.push(id)
}

function recipeName(id: number): string {
  return recipes.value.find(r => r.id === id)?.name ?? `菜谱 ${id}`
}

// ---------- 预览：安全的最小 Markdown 渲染（先转义，再解析 ## / ### / - / **粗体**） ----------
function escapeHtml(s: string): string {
  return s
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function renderMarkdown(md: string): string {
  const inline = (t: string) => t.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
  const lines = escapeHtml(md ?? '').split(/\r?\n/)
  let html = ''
  let inList = false
  const closeList = () => {
    if (inList) {
      html += '</ul>'
      inList = false
    }
  }
  for (const raw of lines) {
    const line = raw.trimEnd()
    if (line.startsWith('## ')) {
      closeList()
      html += `<h3>${inline(line.slice(3))}</h3>`
    } else if (line.startsWith('### ')) {
      closeList()
      html += `<h4>${inline(line.slice(4))}</h4>`
    } else if (line.startsWith('- ')) {
      if (!inList) {
        html += '<ul>'
        inList = true
      }
      html += `<li>${inline(line.slice(2))}</li>`
    } else if (line.trim() === '') {
      closeList()
    } else {
      closeList()
      html += `<p>${inline(line)}</p>`
    }
  }
  closeList()
  return html
}

const previewHtml = computed(() => renderMarkdown(form.bodyMarkdown ?? ''))

async function onSave() {
  errorMsg.value = ''
  notice.value = ''
  if (!form.title.trim()) {
    errorMsg.value = '请填写标题'
    return
  }
  saving.value = true
  try {
    const payload: PostSaveReq = { ...form, title: form.title.trim() }
    if (postId.value !== null) {
      await postApi.update(postId.value, payload)
    } else {
      const created = await postApi.create(payload)
      await router.replace({ name: 'post-edit', params: { id: created.id } })
    }
    notice.value = '已保存'
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="edit-page">
    <div class="edit-head">
      <button class="btn-ghost" @click="router.push({ name: 'posts' })">← 返回列表</button>
      <span class="head-title">{{ postId === null ? '新建帖子' : '编辑帖子' }}</span>
      <span class="badge" :class="form.status">{{ STATUS_TEXT[form.status] ?? form.status }}</span>
    </div>

    <p v-if="loading" class="state">加载中…</p>
    <div v-else-if="loadError" class="state error">
      <p>{{ loadError }}</p>
      <button class="btn-ghost btn-sm" @click="loadData">重试</button>
    </div>

    <template v-else>
      <p v-if="errorMsg" class="error-bar">{{ errorMsg }}</p>
      <p v-if="notice" class="notice-bar">{{ notice }}</p>

      <div class="layout">
      <div class="card">
        <div class="grid2">
          <label class="field">
            <span>栏目 columnName（轮播 kicker）</span>
            <input v-model="form.columnName" type="text" maxlength="64" placeholder="如 厨房手记" />
          </label>
          <label class="field">
            <span>标题 *</span>
            <input v-model="form.title" type="text" maxlength="128" />
          </label>
          <label class="field">
            <span>副标题</span>
            <input v-model="form.subtitle" type="text" maxlength="255" />
          </label>
          <label class="field">
            <span>署名行</span>
            <input v-model="form.byline" type="text" maxlength="128" placeholder="如 食序编辑部" />
          </label>
          <label class="field">
            <span>emoji（可选）</span>
            <input v-model="form.emoji" type="text" maxlength="8" placeholder="如 🍳" />
          </label>
          <label class="field">
            <span>状态</span>
            <select v-model="form.status">
              <option value="draft">草稿</option>
              <option value="published">已发布</option>
            </select>
          </label>
          <label class="field">
            <span>封面图 URL（可选）</span>
            <input v-model="form.coverImageUrl" type="text" placeholder="https://..." />
          </label>
          <label class="field">
            <span>封面渐变预设（无图时用）</span>
            <select v-model="form.coverStyle">
              <option v-for="s in COVER_STYLES" :key="s" :value="s">{{ s === '' ? '不设置' : s }}</option>
            </select>
          </label>
        </div>

        <label class="field">
          <span>正文（简单 Markdown：## 小节、### 小标题、- 列表、**加粗**；禁止外链与 http(s):// 地址）</span>
          <textarea v-model="form.bodyMarkdown" rows="12" placeholder="## 做法要点&#10;&#10;今天这道菜的关键是**大火快炒**。&#10;&#10;- 火候&#10;- 顺序" />
        </label>

        <div class="field">
          <span>关联菜谱 relatedRecipeIds（P0，可多选）</span>
          <div class="chips">
            <button
              v-for="r in recipes"
              :key="r.id"
              class="chip"
              :class="{ on: form.relatedRecipeIds.includes(r.id) }"
              @click="toggleRecipe(r.id)"
            >
              {{ r.name }}
            </button>
            <span v-if="recipes.length === 0" class="hint">暂无菜谱可选</span>
          </div>
          <p v-if="form.relatedRecipeIds.length > 0" class="hint">
            已关联：{{ form.relatedRecipeIds.map(recipeName).join('、') }}
          </p>
        </div>

        <div class="actions">
          <button class="btn-ghost" @click="router.push({ name: 'posts' })">取消</button>
          <button class="btn-primary btn-inline" :disabled="saving" @click="onSave">
            {{ saving ? '保存中…' : '保存' }}
          </button>
        </div>
      </div>

      <!-- 预览（按小程序详情大致排版） -->
      <div class="card preview-card">
        <h3>预览</h3>
        <div class="pv-cover" :class="form.coverStyle">
          <img v-if="form.coverImageUrl" :src="form.coverImageUrl" alt="封面" />
          <span v-else>{{ form.emoji || '🍳' }}</span>
        </div>
        <div class="pv-kicker">{{ form.columnName || '栏目' }}</div>
        <div class="pv-title">{{ form.title || '标题' }}</div>
        <div v-if="form.subtitle" class="pv-sub">{{ form.subtitle }}</div>
        <div v-if="form.byline" class="pv-byline">{{ form.byline }}</div>
        <!-- eslint-disable-next-line vue/no-v-html -->
        <div class="md" v-html="previewHtml"></div>
        <div v-if="form.relatedRecipeIds.length > 0" class="pv-related">
          <div class="pv-related-title">文中菜谱</div>
          <div v-for="id in form.relatedRecipeIds" :key="id" class="pv-recipe">{{ recipeName(id) }}</div>
        </div>
      </div>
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

.layout {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: 16px;
  align-items: start;
}

.card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 20px;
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
.field textarea {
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
  gap: 0 14px;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.chip {
  padding: 5px 12px;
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

.hint {
  color: var(--ink-3);
  font-size: 12px;
  margin: 6px 0 0;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 8px;
}

.btn-inline {
  width: auto;
  padding: 9px 24px;
  letter-spacing: 1px;
}

/* 预览 */
.preview-card h3 {
  font-size: 15px;
  margin-bottom: 12px;
  color: var(--ink-2);
}

.pv-cover {
  height: 140px;
  border-radius: 10px;
  background: #e9e1d2;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40px;
  overflow: hidden;
  margin-bottom: 12px;
}

.pv-cover.warm {
  background: linear-gradient(135deg, #f3c68e, #c96f4a);
}

.pv-cover.forest {
  background: linear-gradient(135deg, #a8c3a0, #4f6f4a);
}

.pv-cover.ocean {
  background: linear-gradient(135deg, #a9c5d8, #3e5f7a);
}

.pv-cover.night {
  background: linear-gradient(135deg, #4a4458, #23202e);
}

.pv-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.pv-kicker {
  font-size: 12px;
  color: var(--accent);
  letter-spacing: 2px;
  margin-bottom: 4px;
}

.pv-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 4px;
}

.pv-sub {
  color: var(--ink-2);
  margin-bottom: 4px;
}

.pv-byline {
  font-size: 12px;
  color: var(--ink-3);
  margin-bottom: 10px;
}

.md {
  line-height: 1.8;
  font-size: 14px;
}

.md :deep(h3),
.md :deep(h4) {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  margin: 14px 0 6px;
}

.md :deep(p) {
  margin: 6px 0;
}

.md :deep(ul) {
  padding-left: 18px;
  margin: 6px 0;
}

.pv-related {
  margin-top: 16px;
  border-top: 1px solid var(--line);
  padding-top: 12px;
}

.pv-related-title {
  font-size: 13px;
  color: var(--ink-2);
  margin-bottom: 6px;
}

.pv-recipe {
  padding: 8px 10px;
  border: 1px solid var(--line);
  border-radius: 8px;
  margin-bottom: 6px;
  font-size: 14px;
}
</style>
