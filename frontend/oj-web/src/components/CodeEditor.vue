<script setup lang="ts">
import { computed } from 'vue'
import { VueMonacoEditor } from '@guolao/vue-monaco-editor'

const props = defineProps<{
  modelValue: string
  language: string
  height?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

const editorOptions = computed(() => ({
  automaticLayout: true,
  minimap: { enabled: false },
  fontSize: 14,
  tabSize: 2,
  wordWrap: 'on' as const,
  smoothScrolling: true,
  roundedSelection: true,
  scrollBeyondLastLine: false,
  formatOnPaste: true,
  formatOnType: true,
  lineNumbers: 'on' as const,
  bracketPairColorization: { enabled: true }
}))
</script>

<template>
  <VueMonacoEditor
    :value="modelValue"
    :language="language"
    theme="vs-dark"
    :height="height || '420px'"
    :options="editorOptions"
    @update:value="(value: string) => emit('update:modelValue', value)"
  />
</template>
