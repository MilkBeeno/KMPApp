import { defineApp } from '@prism/core/runtime'
import { apis } from './apis'
import { dicts } from './dict'
import { pages } from './pages'
import { permissions } from './permissions'
import { tools } from './tools'

export const prism = defineApp({
  meta: { name: 'client', displayName: 'KMPApp' },
  dicts,
  apis,
  permissions,
  tools,
  pages,
})
