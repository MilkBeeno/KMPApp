import { defineDicts } from '@prism/core'
import { account } from './account'
import { auth } from './auth'

export const dicts = defineDicts([auth, account])
