import { defineApis } from '@prism/core'
import { account } from './account'
import { auth } from './auth'

export const apis = defineApis([auth, account])
