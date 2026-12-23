# startup Specification

## Purpose
应用启动后先到哪一页：没登录时进欢迎页，已登录时进账号信息页。需求与验收以 `docs/product/startup/prd.md` 为准，本文件只引用其中的 REQ 编号。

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
