import { defineTool } from '@prism/core'
import { apis } from '#client/apis'
import { dicts } from '#client/dicts'

export const regionInfo = defineTool({
  name: 'auth.regionInfo',
  title: 'Get default dial code',
  readOnly: true,
  output: dicts.auth.entities.RegionInfo,
  permission: undefined,
  apis: [apis.auth.regionInfo],
  meta: { requiresAuth: false },
  handler: async (_, ctx) => {
    const result = await ctx.http({
      method: 'GET',
      path: '/api/next/c/aggregate/region/getRegionInfo',
    })
    if (!result.ok) return ctx.resolve(result)
    return result.data
  },
})
