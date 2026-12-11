// typescript-eslint는 TypeScript 7.0을 지원하지 않는다(TASKS.md TASK-002 보고, AA 확인 필요).
// 결정 전까지 TS/TSX는 Babel 파서로 읽고 타입 정보가 필요 없는 규칙만 적용한다. 타입 검사는 `npm run typecheck`.
import babelParser from '@babel/eslint-parser';
import js from '@eslint/js';
import reactHooks from 'eslint-plugin-react-hooks';
import { defineConfig, globalIgnores } from 'eslint/config';
import globals from 'globals';

function typescriptSource(files, plugins) {
  return {
    files,
    languageOptions: {
      parser: babelParser,
      parserOptions: {
        requireConfigFile: false,
        babelOptions: { babelrc: false, configFile: false, parserOpts: { plugins } },
      },
    },
    rules: {
      // 타입 문법을 알지 못해 오탐하는 규칙. 같은 검사를 tsc(strict, noUnused*)가 한다.
      'no-undef': 'off',
      'no-unused-vars': 'off',
      // RV-002-1: typescript-eslint 없이 any를 막는다(노드 이름은 Babel AST 기준).
      'no-restricted-syntax': [
        'error',
        {
          selector: 'TSAnyKeyword',
          message: 'any를 쓰지 않는다. unknown 또는 구체 타입을 사용한다.',
        },
      ],
    },
  };
}

export default defineConfig([
  globalIgnores(['dist', 'coverage']),
  js.configs.recommended,
  reactHooks.configs.flat.recommended,
  {
    files: ['**/*.{js,ts,tsx}'],
    languageOptions: {
      globals: globals.browser,
    },
  },
  {
    // RV-002-1: 타입 검사를 끄는 주석 금지.
    rules: {
      'no-warning-comments': [
        'error',
        { terms: ['@ts-ignore', '@ts-nocheck'], location: 'anywhere' },
      ],
    },
  },
  typescriptSource(['**/*.ts'], ['typescript']),
  typescriptSource(['**/*.tsx'], ['typescript', 'jsx']),
]);
