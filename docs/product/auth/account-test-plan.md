# 账号管理 测试计划

对应 PRD：[`account-prd.md`](./account-prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-ACCOUNT-OVERVIEW/AC1 | unit | 全部 | `AccountViewModelTest`：手机显示为「+65 81234567」格式 |
| REQ-APP-ACCOUNT-OVERVIEW/AC1 | ui | 全部 | `AccountScreenUiTest`：已登录启动，三项等于会话值 |
| REQ-APP-ACCOUNT-OVERVIEW/AC2 | ui | 全部 | `AccountScreenUiTest`：未绑定的一项显示「Add」 |
| REQ-APP-ACCOUNT-OVERVIEW/AC3 | unit | 全部 | `AccountViewModelTest`：会话更新后页面状态随之变化 |
| REQ-APP-ACCOUNT-LOGOUT/AC1 | ui | 全部 | `AccountScreenUiTest`：确认框文案与两个按钮 |
| REQ-APP-ACCOUNT-LOGOUT/AC1 | manual | 全部 | 点「Sign Out」弹出确认框后，点框外，再按系统返回（Android 返回键、iOS 边缘右滑、浏览器后退）；期望：确认框仍在，仍停在账号信息页 |
| REQ-APP-ACCOUNT-LOGOUT/AC2 | ui | 全部 | `AccountScreenUiTest`：点「Cancel」后确认框消失，仍在账号信息页 |
| REQ-APP-ACCOUNT-LOGOUT/AC3 | unit | 全部 | `AccountViewModelTest`：发出退出请求，会话清空 |
| REQ-APP-ACCOUNT-LOGOUT/AC3 | ui | 全部 | `AuthNavigationUiTest`：显示欢迎页，返回栈里没有登录后的页面 |
| REQ-APP-ACCOUNT-LOGOUT/AC4 | unit | 全部 | `AccountViewModelTest`：退出请求网络失败时会话仍清空 |
| REQ-APP-ACCOUNT-LOGOUT/AC5 | unit | 全部 | `SessionStoreTest`：清空后重建，状态为未登录 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC1 | unit | 全部 | `ChangePasswordViewModelTest`：三个条件各缺一个时不可保存，都满足时可保存 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC2 | unit | 全部 | `ChangePasswordViewModelTest`：输入不同内容时出现错误，改成相同后消失 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC2 | ui | 全部 | `ChangePasswordScreenUiTest`：输入不同内容时出现「Passwords do not match.」，改成相同后消失且「Save」可点 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC3 | unit | 全部 | `ChangePasswordViewModelTest`：失焦时，7 位、33 位、单一种类、「abcd 1234」各得到对应错误 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC3 | ui | 全部 | `ChangePasswordScreenUiTest`：离开新密码输入框后出现三种错误文案，重新输入时消失；点眼睛按钮不算离开 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC4 | unit | 全部 | `ChangePasswordViewModelTest`：成功后会话清空并提示成功 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC4 | manual | Android | 用测试账号改密码后重新登录；期望：旧密码登录失败，新密码登录成功 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC5 | unit | 全部 | `ChangePasswordViewModelTest`：有原因时显示原因，无原因与网络失败时显示「Password update failed」 |
| REQ-APP-ACCOUNT-CHANGE-PASSWORD/AC6 | ui | 全部 | `AuthNavigationUiTest`：进入找回密码页，返回后在修改密码页 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC1 | unit | 全部 | `ContactChangePlanTest`：都未绑定时第一步是输入新联系方式 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC2 | unit | 全部 | `ContactChangePlanTest`：只有邮箱、只有手机，各点两项，共四种组合 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC3 | unit | 全部 | `ContactChangePlanTest`：都已绑定时默认与目标同类，可切换 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC1 | ui | 全部 | `VerifyIdentityUiTest`：都未绑定时点邮箱直接进入输入页 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC2 | ui | 全部 | `VerifyIdentityUiTest`：只绑邮箱时用邮箱核实，没有切换按钮 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC3 | ui | 全部 | `VerifyIdentityUiTest`：都已绑定时默认与所点一项同类，切换后标题、联系方式和按钮文案都换 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC4 | unit | 全部 | `ContactCodeViewModelTest`：进入时恰好发送 1 次核实用途的验证码 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC4 | ui | 全部 | `ContactCodeScreenUiTest`：显示收码的联系方式 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC5 | unit | 全部 | `ContactCodeViewModelTest`：输入第 4 位时发出 1 次校验请求 |
| REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC6 | unit | 全部 | `ContactCodeViewModelTest`：失败时验证码清空并提示原因 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC1 | unit | 全部 | `ContactInputViewModelTest`：无效输入时不可继续 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC2 | unit | 全部 | `ContactInputViewModelTest`：已存在时没有发码请求，错误文案一致 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC3 | unit | 全部 | `ContactInputViewModelTest`：未被使用时进入验证码页，首次绑定与更换的用途不同 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC4 | unit | 全部 | `ContactCodeViewModelTest`：绑定成功后刷新会话并回到账号信息 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC5 | unit | 全部 | `ContactCodeViewModelTest`：绑定失败时会话不变并提示原因 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC6 | unit | 全部 | `ContactInputViewModelTest`：检查失败时没有发码请求 |
| REQ-APP-ACCOUNT-BIND-CONTACT/AC7 | unit | 全部 | `ContactInputViewModelTest`：已绑手机时为该区号，未绑时按登录规则 |
| REQ-APP-ACCOUNT-DELETE/AC1 | manual | 全部 | 点「Delete account」；期望：网页打开并显示当前账号 |
| REQ-APP-ACCOUNT-DELETE/AC2 | unit | Android, iOS | `AccountDeletionTest`：收到提交通知后会话清空；2026-12-22 提交时日期为「06 Jan 2027」 |
| REQ-APP-ACCOUNT-DELETE/AC3 | manual | 全部 | 打开注销网页后直接返回；期望：回到账号信息页，仍显示账号信息 |
| REQ-APP-ACCOUNT-DELETE/AC4 | ui | Android, iOS | `AccountDeletionUiTest`：点「Close」后显示欢迎页，没有过期提示 |

> 接口一律用假服务端测；manual 行用测试环境与测试账号，注销只走到提交之前，不真正提交。
