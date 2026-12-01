/**
 * 菜单图标统一使用 Element Plus 线性图标库。
 * 数据库存组件名（如 House / Setting），这里负责映射到组件与可读文案。
 */
import {
  ChatDotRound,
  Connection,
  DataAnalysis,
  Document,
  Files,
  Folder,
  Grid,
  House,
  List,
  Menu,
  Message,
  Monitor,
  Odometer,
  Operation,
  Setting,
  Star,
  Tools,
  User,
} from '@element-plus/icons-vue'
import type { Component } from 'vue'

const icons: Record<string, Component> = {
  House,
  Document,
  Star,
  ChatDotRound,
  Setting,
  Connection,
  User,
  Menu,
  Grid,
  DataAnalysis,
  Message,
  Tools,
  List,
  Files,
  Folder,
  Monitor,
  Odometer,
  Operation,
}

const labels: Record<string, string> = {
  House: '首页',
  Document: '文档',
  Star: '收藏',
  ChatDotRound: '对话',
  Setting: '设置',
  Connection: '菜单',
  User: '用户',
  Menu: '目录',
  Grid: '面板',
  DataAnalysis: '统计',
  Message: '消息',
  Tools: '工具',
  List: '列表',
  Files: '文件',
  Folder: '文件夹',
  Monitor: '监控',
  Odometer: '仪表',
  Operation: '操作',
}

export const iconNames = Object.keys(icons)

export function iconOf(name?: string | null): Component {
  return (name && icons[name]) || Grid
}

export function iconLabel(name?: string | null): string {
  return (name && labels[name]) || name || '默认'
}
