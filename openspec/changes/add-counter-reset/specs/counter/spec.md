## ADDED Requirements

### Requirement: Counter increment
The home screen SHALL increase the counter by one each time the counter button is clicked, and SHALL keep the count across screen rotation.
承接 REQ-APP-COUNTER-INCREMENT。

#### Scenario: Click from zero
- **WHEN** the counter button shows "Clicked 0 times" and the user clicks it once
- **THEN** the counter button shows "Clicked 1 times"

#### Scenario: Rotate the screen
- **WHEN** the counter button shows "Clicked 3 times" and the device is rotated on Android or iOS
- **THEN** the counter button still shows "Clicked 3 times"

### Requirement: Counter reset
The home screen SHALL provide a Reset button that sets the counter to zero, and the button MUST be disabled while the counter is zero.
承接 REQ-APP-COUNTER-RESET。

#### Scenario: Reset a positive count
- **WHEN** the counter button shows "Clicked 3 times" and the user clicks Reset
- **THEN** the counter button shows "Clicked 0 times"

#### Scenario: Reset is disabled at zero
- **WHEN** the counter button shows "Clicked 0 times"
- **THEN** the Reset button is disabled

#### Scenario: Reset becomes enabled after counting
- **WHEN** the counter is zero and the user clicks the counter button once
- **THEN** the Reset button becomes enabled
