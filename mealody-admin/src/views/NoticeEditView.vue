<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { noticeApi, type NoticeSaveReq } from '@/api/notices'

// 公告编辑（10 §4.6）：标题、正文、置顶、启停、生效起止、展示日期 + 小程序公告栏预览
const route = useRoute()
const router = useRouter()
const noticeId = computed(() => (route.params.id ? Number(route.params.id) : null))

const form = reactive({
  title: '',
  body: '',
  pinned: false,
  enabled: true,
  startAt: '',
  endAt: '',
  publishedAt: ''
})
const loading = ref(false)
const saving = ref(false)
const errorMsg = ref('')
// 初载失败（拉公告失败）：整页失败态 + 重试，不渲染空表单冒充数据
const loadError = ref('')
const notice = ref('')

// datetime-local（本地时间）↔ ISO（UTC）
function isoToLocalInput(iso?: string | null): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function localInputToIso(v: string): string | null {
  if (!v) return null
  const d = new Date(v)
  return Number.isNaN(d.getTime()) ? null : d.toISOString()
}

async function loadNotice(id: number) {
  const n = await noticeApi.get(id)
  form.title = n.title
  form.body = n.body
  form.pinned = n.pinned
  form.enabled = n.enabled
  form.startAt = isoToLocalInput(n.startAt)
  form.endAt = isoToLocalInput(n.endAt)
  form.publishedAt = isoToLocalInput(n.publishedAt)
}

async function loadData() {
  if (noticeId.value === null) return
  loading.value = true
  loadError.value = ''
  errorMsg.value = ''
  try {
    await loadNotice(noticeId.value)
  } catch (e) {
    loadError.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadData)

async function onSave() {
  errorMsg.value = ''
  notice.value = ''
  if (!form.title.trim()) {
    errorMsg.value = '请填写标题'
    return
  }
  if (!form.body.trim()) {
    errorMsg.value = '请填写正文'
    return
  }
  saving.value = true
  try {
    const payload: NoticeSaveReq = {
      title: form.title.trim(),
      body: form.body,
      pinned: form.pinned,
      enabled: form.enabled,
      startAt: localInputToIso(form.startAt),
      endAt: localInputToIso(form.endAt),
      publishedAt: localInputToIso(form.publishedAt)
    }
    if (noticeId.value !== null) {
      await noticeApi.update(noticeId.value, payload)
    } else {
      const created = await noticeApi.create(payload)
      await router.replace({ name: 'notice-edit', params: { id: created.id } })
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
      <button class="btn-ghost" @click="router.push({ name: 'notices' })">← 返回列表</button>
      <span class="head-title">{{ noticeId === null ? '新建公告' : '编辑公告' }}</span>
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
        <label class="field">
          <span>标题 *</span>
          <input v-model="form.title" type="text" maxlength="128" />
        </label>
        <label class="field">
          <span>正文 *</span>
          <textarea v-model="form.body" rows="5" />
        </label>
        <div class="checks">
          <label class="check-item">
            <input v-model="form.pinned" type="checkbox" />
            <span>置顶</span>
          </label>
          <label class="check-item">
            <input v-model="form.enabled" type="checkbox" />
            <span>启用</span>
          </label>
        </div>
        <div class="grid2">
          <label class="field">
            <span>生效开始（空 = 立即）</span>
            <input v-model="form.startAt" type="datetime-local" />
          </label>
          <label class="field">
            <span>生效结束（空 = 长期）</span>
            <input v-model="form.endAt" type="datetime-local" />
          </label>
        </div>
        <label class="field">
          <span>展示日期（空 = 不展示日期）</span>
          <input v-model="form.publishedAt" type="datetime-local" />
        </label>
        <div class="actions">
          <button class="btn-ghost" @click="router.push({ name: 'notices' })">取消</button>
          <button class="btn-primary btn-inline" :disabled="saving" @click="onSave">
            {{ saving ? '保存中…' : '保存' }}
          </button>
        </div>
      </div>

      <!-- 小程序公告栏预览 -->
      <div class="card preview-card">
        <h3>小程序公告栏预览</h3>
        <div class="np-bar">
          <span class="np-icon">📢</span>
          <span class="np-title">{{ form.title || '公告标题' }}</span>
          <span v-if="form.pinned" class="np-pin">置顶</span>
        </div>
        <div class="np-body">{{ form.body || '公告正文……' }}</div>
        <p class="np-state">
          {{ form.enabled ? '启用中' : '已停用（小程序不展示）' }}
          <template v-if="!form.enabled"> · </template>
          <template v-if="form.startAt || form.endAt">
            生效期：{{ form.startAt ? form.startAt.replace('T', ' ') : '即日起' }} ~ {{ form.endAt ? form.endAt.replace('T', ' ') : '长期' }}
          </template>
          <template v-else> · 长期有效</template>
        </p>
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
  grid-template-columns: 1.3fr 1fr;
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

.checks {
  display: flex;
  gap: 20px;
  margin-bottom: 14px;
}

.check-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--ink);
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.btn-inline {
  width: auto;
  padding: 9px 24px;
  letter-spacing: 1px;
}

/* 预览 */
.preview-card h3 {
  font-size: 15px;
  margin-bottom: 14px;
  color: var(--ink-2);
}

.np-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--paper);
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 12px;
  margin-bottom: 10px;
}

.np-title {
  font-weight: 600;
  flex: 1;
}

.np-pin {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 999px;
  background: #fbeed7;
  color: #8a5a14;
}

.np-body {
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  color: var(--ink);
  margin-bottom: 12px;
}

.np-state {
  font-size: 12px;
  color: var(--ink-3);
  margin: 0;
}
</style>
