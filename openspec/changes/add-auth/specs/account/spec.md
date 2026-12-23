## ADDED Requirements

### Requirement: Account overview
The app SHALL show the username, phone and email of the signed-in account.
承接 REQ-APP-ACCOUNT-OVERVIEW。

#### Scenario: No phone bound
- **WHEN** the account has no phone number
- **THEN** the phone row shows "Add"

### Requirement: Sign out
The app SHALL ask for confirmation before signing out, and MUST clear the local session even when the backend request fails.
承接 REQ-APP-ACCOUNT-LOGOUT。

#### Scenario: Confirm offline
- **WHEN** the user confirms signing out without a network
- **THEN** the local session is cleared and the welcome screen is shown

#### Scenario: Cancel
- **WHEN** the user cancels the confirmation
- **THEN** the user stays signed in

### Requirement: Change password
The app SHALL change the password after checking the new password locally, and SHALL sign the user out when it succeeds.
承接 REQ-APP-ACCOUNT-CHANGE-PASSWORD。

#### Scenario: Mismatch
- **WHEN** the confirmation differs from the new password
- **THEN** "Passwords do not match." is shown and "Save" is disabled

#### Scenario: Success
- **WHEN** the backend accepts the change
- **THEN** the session is cleared and the welcome screen is shown

### Requirement: Identity verification
The app SHALL verify an already bound contact before a contact is changed or added, unless no contact is bound.
承接 REQ-APP-ACCOUNT-VERIFY-IDENTITY。

#### Scenario: No contact bound
- **WHEN** neither phone nor email is bound
- **THEN** the new contact screen is shown directly

#### Scenario: Both bound
- **WHEN** both are bound and the user changes the phone
- **THEN** the phone is used by default and the user can switch to the email

#### Scenario: Code filled in
- **WHEN** the user enters the fourth digit
- **THEN** the code is submitted without another click

### Requirement: Bind contact
The app SHALL bind a new phone number or email only after its code is verified, and MUST reject a contact that is already in use.
承接 REQ-APP-ACCOUNT-BIND-CONTACT。

#### Scenario: Contact in use
- **WHEN** the new contact is already registered
- **THEN** "The account already exists, please re-enter!" is shown and no code is sent

#### Scenario: Bound
- **WHEN** the backend confirms the binding
- **THEN** the account screen shows the new contact

### Requirement: Account deletion
The app SHALL open the account deletion page for the signed-in account and SHALL sign the user out after the request is submitted.
承接 REQ-APP-ACCOUNT-DELETE。

#### Scenario: Submitted
- **WHEN** the page reports on Android or iOS that the request was submitted
- **THEN** the session is cleared and a completion screen shows the date 15 days later

#### Scenario: Left without submitting
- **WHEN** the user returns without submitting
- **THEN** the user stays signed in
