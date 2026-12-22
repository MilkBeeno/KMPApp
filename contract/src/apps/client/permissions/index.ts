import { definePermissions } from '@prism/core'

export const permissions = definePermissions({
  actions: { view: { title: 'View' } },
  pages: { viewAction: 'view' },
})
