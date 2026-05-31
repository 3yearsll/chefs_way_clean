<script setup lang="ts">
import { provide } from 'vue'
import zhCN from 'ant-design-vue/es/locale/zh_CN'

// Provide global app configuration
provide('appConfig', {
  name: '知食煮意',
  version: '1.0.0'
})
</script>

<template>
  <a-config-provider :locale="zhCN" :theme="{ token: { colorPrimary: '#ff7a00' } }">
    <router-view />
  </a-config-provider>
</template>

<style>
/* Global app styles */
body {
  background-color: #fff9f0;
  font-family: 'PingFang SC', 'Helvetica Neue', 'Arial', sans-serif;
  color: #2c3e50;
}

/* Ant Design Overrides */
.ant-btn {
  border-radius: 8px;
  transition: all 0.3s ease;
}

.ant-btn-primary {
  box-shadow: 0 4px 14px rgba(255, 122, 0, 0.25);
}

.ant-btn-primary:not(:disabled):hover {
  box-shadow: 0 6px 20px rgba(255, 122, 0, 0.35);
  transform: translateY(-1px);
}

.ant-btn-primary:active {
  transform: translateY(0);
}

.ant-input, 
.ant-input-password, 
.ant-input-affix-wrapper,
.ant-select-selector {
  border-radius: 8px !important;
}

.ant-card {
  border-radius: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}

.ant-modal-content {
  border-radius: 20px;
  overflow: hidden;
}

/* Scrollbar styling */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  background: #e0e0e0;
  border-radius: 4px;
}

::-webkit-scrollbar-thumb:hover {
  background: #ccc;
}
</style>
