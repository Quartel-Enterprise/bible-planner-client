import { fileURLToPath } from 'node:url'

import js from '@eslint/js'
import { defineConfig, globalIgnores } from 'eslint/config'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'
import globals from 'globals'
import tseslint from 'typescript-eslint'

import layers from './eslint-rules/layers.js'

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      js.configs.recommended,
      tseslint.configs.strictTypeChecked,
      reactHooks.configs.flat.recommended,
      reactRefresh.configs.vite,
    ],
    languageOptions: {
      ecmaVersion: 2022,
      globals: globals.browser,
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
  },
  {
    // Why: a feature never imports another feature, as the Gradle modules never do. See eslint-rules/layers.js.
    files: ['src/**/*.{ts,tsx}'],
    plugins: { local: { rules: { layers } } },
    rules: { 'local/layers': ['error', { src: fileURLToPath(new URL('./src', import.meta.url)) }] },
  },
])
