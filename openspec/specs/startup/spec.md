# startup Specification

## Purpose
应用启动后先到哪一页，以及设计系统预览的入口：没登录时进欢迎页，已登录时进账号信息页，欢迎页右上角可以打开设计系统预览并返回。需求与验收以 `docs/product/startup/prd.md` 为准，本文件只引用其中的 REQ 编号。

## Requirements
### Requirement: Startup without the counter demo
The application SHALL remove the counter demo and start signed-out users on Welcome and signed-in users on Account Info.
承接 REQ-APP-STARTUP-CLEAN。

#### Scenario: Start signed out
- **WHEN** a signed-out user launches the application
- **THEN** Welcome is displayed without counter controls or platform demo content

#### Scenario: Sign in or restore a session
- **WHEN** a user signs in or launches with an existing session
- **THEN** Account Info is the root page without the former Home route

#### Scenario: Restore removed Home state
- **WHEN** saved navigation includes the removed Home route
- **THEN** the saved stack is discarded and the current session determines the root page

### Requirement: Welcome design system entry
Welcome SHALL expose a Design system action at the top right of its fixed navigation bar, usable without authentication.
承接 REQ-APP-STARTUP-GALLERY。

#### Scenario: Preview and return
- **WHEN** a visitor opens Design system from Welcome and returns
- **THEN** Welcome is visible and Sign In still opens email login

#### Scenario: Restore the guest gallery
- **WHEN** a saved guest stack contains Welcome followed by DesignSystem
- **THEN** the stack can be restored and return to Welcome
