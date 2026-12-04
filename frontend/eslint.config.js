import pluginVue from 'eslint-plugin-vue'
import tseslint from 'typescript-eslint'
import vueParser from 'vue-eslint-parser'

export default tseslint.config(
  { ignores: ['dist/**', 'node_modules/**'] },
  ...pluginVue.configs['flat/recommended'],
  ...tseslint.configs.recommended,
  {
    files: ['**/*.vue'],
    languageOptions: {
      parser: vueParser,
      parserOptions: {
        parser: tseslint.parser,
        sourceType: 'module',
      },
    },
  },
  {
    rules: {
      // Catch reatividade/template bugs automaticamente (ver relatório vue-reviewer).
      'vue/no-v-html': 'warn',
      'vue/no-template-target-blank': 'error',
      'vue/require-v-for-key': 'error',
      'vue/no-mutating-props': 'error',
      'vue/no-unused-components': 'warn',
      'vue/multi-word-component-names': 'off', // convenção de prefixo "P" do design system
      '@typescript-eslint/no-explicit-any': 'warn',
      '@typescript-eslint/no-unused-vars': 'warn',
    },
  },
)
