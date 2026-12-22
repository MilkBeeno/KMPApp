## ADDED Requirements

### Requirement: Welcome screen
The app SHALL show the welcome screen on launch when there is no local session, with entries to register and to sign in.
承接 REQ-APP-AUTH-WELCOME。

#### Scenario: Launch without a session
- **WHEN** the app is launched and no session is stored
- **THEN** the welcome screen is shown with "Get Started" and "Sign In"

#### Scenario: Open sign in
- **WHEN** the user clicks "Sign In"
- **THEN** the email login screen is shown

### Requirement: Email login
The app SHALL sign the user in with an email and password, and MUST keep the entered values when sign-in fails.
承接 REQ-APP-AUTH-LOGIN-EMAIL。

#### Scenario: Successful sign in
- **WHEN** the backend accepts the email and password
- **THEN** the session is stored and the home screen replaces the login screens

#### Scenario: Rejected sign in
- **WHEN** the backend rejects the email and password
- **THEN** the screen stays, shows the backend reason and keeps the entered values

#### Scenario: Repeated clicks
- **WHEN** the user clicks "Sign in" again before the first request returns
- **THEN** no second login request is sent

### Requirement: Phone login
The app SHALL sign the user in with a dial code, phone number and password, and SHALL remember the dial code of the last successful phone login.
承接 REQ-APP-AUTH-LOGIN-PHONE。

#### Scenario: Remembered dial code
- **WHEN** the last successful phone login used dial code 65
- **THEN** the phone login screen starts with dial code 65

#### Scenario: Region lookup fails
- **WHEN** there is no remembered dial code and the region request fails
- **THEN** the dial code is empty and "Sign in" is disabled

### Requirement: Area picker
The app SHALL let the user choose a dial code from a searchable list grouped by first letter.
承接 REQ-APP-AUTH-AREA-PICKER。

#### Scenario: Search
- **WHEN** the user searches for "sing"
- **THEN** only entries whose name, dial code or two-letter code contains it are listed

#### Scenario: No match
- **WHEN** the user searches for "zzzz"
- **THEN** "No results related to zzzz" is shown

### Requirement: Google sign in
The app SHALL sign the user in with a Google credential, and MUST hide the Google entry when no client ID is configured.
承接 REQ-APP-AUTH-LOGIN-GOOGLE。

#### Scenario: Authorized
- **WHEN** the user authorizes and the backend accepts the credential
- **THEN** the session is stored and the home screen is shown

#### Scenario: Cancelled
- **WHEN** the user cancels the Google authorization
- **THEN** the previous screen stays, with no message and no login request

### Requirement: Registration entry
The app SHALL offer email and Google registration and SHALL show links to the user agreement and the privacy policy.
承接 REQ-APP-AUTH-REGISTER-ENTRY。

#### Scenario: Open an agreement
- **WHEN** the user clicks "Privacy Policy"
- **THEN** the configured privacy policy page is opened

### Requirement: Email registration
The app SHALL verify that the email belongs to the user before a password can be set, and MUST NOT send a code to an email that is already registered.
承接 REQ-APP-AUTH-REGISTER-EMAIL。

#### Scenario: Unused email
- **WHEN** the user clicks "Send Code" with an unused email
- **THEN** a registration code is sent and the countdown starts

#### Scenario: Used email
- **WHEN** the user clicks "Send Code" with a registered email
- **THEN** no code is sent and "Email has been used, please try another one or log in." is shown

### Requirement: Verification code
The app SHALL allow a code to be sent again only after a 60-second countdown based on elapsed real time.
承接 REQ-APP-AUTH-VERIFY-CODE。

#### Scenario: Countdown ends
- **WHEN** 60 seconds have passed since the code was sent
- **THEN** "Resend code" is shown and can be clicked

#### Scenario: Wrong code
- **WHEN** the backend rejects the code
- **THEN** the code input is cleared and the backend reason is shown

#### Scenario: Return from background
- **WHEN** 40 seconds remain and the app spends 15 seconds in the background
- **THEN** 25 seconds remain

### Requirement: Set password
The app SHALL accept a new password only when it has 8 to 32 characters, all printable ASCII, from at least two of digits, letters and symbols.
承接 REQ-APP-AUTH-SET-PASSWORD。

#### Scenario: Too short
- **WHEN** the user enters "abc123"
- **THEN** the length rule is shown as failed and "Confirm" is disabled

#### Scenario: Registration completes
- **WHEN** the user confirms a valid password during registration and the backend accepts it
- **THEN** the session is stored and the profile setup screen is shown

#### Scenario: Reset completes
- **WHEN** the user confirms a valid password during a password reset and the backend accepts it
- **THEN** the local session is cleared and the welcome screen is shown

### Requirement: Profile setup
The app SHALL let a newly registered user set a username and an avatar, and SHALL let the user skip this step.
承接 REQ-APP-AUTH-PROFILE-SETUP。

#### Scenario: Upload an avatar
- **WHEN** the user selects an avatar and clicks "Continue"
- **THEN** the avatar is uploaded before the profile is updated

#### Scenario: Skip
- **WHEN** the user clicks "Skip"
- **THEN** nothing is submitted and the home screen is shown

### Requirement: Password reset
The app SHALL let the user prove ownership of an email or a phone number before setting a new password.
承接 REQ-APP-AUTH-RESET-PASSWORD。

#### Scenario: Switch the method
- **WHEN** the user clicks "Via Phone"
- **THEN** the phone input is shown and the previous input, code and countdown are cleared

#### Scenario: Code accepted
- **WHEN** the backend accepts the code
- **THEN** the set password screen is shown

### Requirement: Session persistence
The app SHALL keep the user signed in across restarts, and MUST return to the welcome screen once when the backend reports that the session has expired.
承接 REQ-APP-AUTH-SESSION。

#### Scenario: Restart
- **WHEN** a signed-in user restarts the app
- **THEN** the home screen is shown directly

#### Scenario: Offline restart
- **WHEN** a signed-in user restarts the app without a network
- **THEN** the user stays signed in

#### Scenario: Concurrent expiry
- **WHEN** several requests report an expired session at the same time
- **THEN** the session is cleared once and "Login expired, please login again" is shown once

#### Scenario: Token renewal
- **WHEN** a response carries a new token on Android or iOS and there was no renewal in this run or the last one was at least two hours ago
- **THEN** later requests use the new token

### Requirement: Human verification
The app SHALL show the captcha when the backend requires it, and SHALL resend the original request at most once with the resulting ticket.
承接 REQ-APP-AUTH-CAPTCHA。

#### Scenario: Completed
- **WHEN** the user completes the captcha
- **THEN** the original request is resent once with the ticket

#### Scenario: Dismissed
- **WHEN** the user closes the captcha
- **THEN** the request fails and the entered values are kept
