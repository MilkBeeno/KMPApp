# dev-tools Specification

## Purpose
只在打开了构建开关的包里出现的开发工具：可拖动的悬浮球、开发工具页、整个应用的主题切换，以及在本机配置的几套后端之间切换接口域名。需求与验收以 `docs/product/devtools/prd.md` 为准，本文件只引用其中的 REQ 编号。

## Requirements
### Requirement: Floating entry to developer tools
When the developer tools switch is on at build time, the application SHALL show a draggable floating button on every page except the developer tools page, and MUST NOT show it or allow the page when the switch is off.
承接 REQ-APP-DEVTOOLS-ENTRY。

#### Scenario: Open the tools
- **WHEN** the switch is on and the user taps the floating button
- **THEN** the page titled "Developer tools" opens and back returns to the previous page

#### Scenario: Switch is off
- **WHEN** the application is built without the switch
- **THEN** no floating button is shown and saved host or theme choices are ignored

#### Scenario: Open the design system
- **WHEN** the user taps "Design system" on the developer tools page
- **THEN** the design system preview opens and back returns to the developer tools page

### Requirement: Theme switching
The developer tools page SHALL show the current theme on a "Theme" row that opens a bottom sheet to choose System, Light or Dark for the whole application, and the choice MUST survive a restart.
承接 REQ-APP-DEVTOOLS-THEME。

#### Scenario: Choose dark
- **WHEN** the user opens the Theme sheet and taps "Dark"
- **THEN** the whole application uses the dark theme, the sheet closes and the row shows "Dark"

#### Scenario: Restart
- **WHEN** the application is restarted after "Dark" was chosen
- **THEN** the dark theme is still in effect

#### Scenario: Design system preview
- **WHEN** the user changes the theme with the button on the design system preview
- **THEN** the whole application changes and the Theme row shows the same theme

### Requirement: API host switching
The developer tools page SHALL show the current host on an "API host" row that opens a bottom sheet listing the hosts configured at build time, and send later requests to the chosen host; switching MUST clear the local session and show Welcome. The page MUST NOT accept a typed address.
承接 REQ-APP-DEVTOOLS-HOST。

#### Scenario: Choose another configured host
- **WHEN** a signed-in user opens the API host sheet and taps another host
- **THEN** the session is cleared, Welcome is shown with "Switched to <name>. Please sign in again.", and later requests go to that host with its `env` header and without the old credentials

#### Scenario: Choose the current host
- **WHEN** the user taps the host already in effect or closes the sheet
- **THEN** the sheet closes and the session is kept

#### Scenario: Restart
- **WHEN** the application is restarted after a switch
- **THEN** requests still go to the chosen host

#### Scenario: Back to the build default
- **WHEN** the configured list does not contain the build default and the user taps "Use build default" in the sheet
- **THEN** the host configured at build time is used again and the session is cleared
