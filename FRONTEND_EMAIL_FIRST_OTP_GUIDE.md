# Email-first OTP: Frontend Guide

OTP codes (signup, resend, forgot password) are now sent **by email first**. SMS is only a fallback,
used when the user has no email address or the email fails to send.

**No endpoint, request body or response shape has changed.** What changes for the frontend:

- **Screen text.** The code usually arrives by email, so the OTP screen must not say "check your SMS".
- **Email at signup.** Without one, the user depends on SMS, which is currently unreliable.
- **Checking results.** Some failures come back as HTTP 200 with `"status": "failed"`. Check the body, not just the HTTP status (see [section 5](#5-handling-responses)).

Paths below are relative to the identity-api base (`/api/v1`, port 8010 locally, or through the gateway).
None of these endpoints need an auth token, except `reset-password`.

---

## 1. Endpoints involved

| Step | Endpoint | Body / params |
|---|---|---|
| Sign up (web) | `POST /auth/user/signup` | JSON, includes `captchaToken` |
| Sign up (mobile app) | `POST /auth/user/mobile/signup` | JSON, no `captchaToken` |
| Verify signup OTP | `POST /auth/user/verify-otp` | JSON `{ mobileNumber, otp }` |
| Resend OTP | `POST /auth/user/resend-otp?mobileNumber=…` | query param |
| Forgot password | `POST /auth/user/forgot-password?mobileNumber=…` | query param |
| Verify reset OTP | `POST /auth/user/verify-reset-password-otp` | JSON `{ mobileNumber, otp }` |
| Set new password | `POST /auth/reset-password` | JSON `{ password }` + `Authorization: Bearer <temp token>` |
| Sign in | `POST /auth/user/signin` | JSON `{ mobileNumber, password }` or `{ email, password }` |

**Mobile numbers are always sent without the country code**, e.g. `501234567`. The backend adds
`+971`.

---

## 2. Signup flow

### 2.1 Sign up

`POST /auth/user/mobile/signup` (mobile app) or `POST /auth/user/signup` (web, with `captchaToken`)

```json
{
  "firstName": "Sara",
  "lastName": "Khan",
  "emailId": "sara@example.com",
  "mobileNumber": "501234567",
  "password": "********"
}
```

- **Make `emailId` required in the form.** It's optional in the API, but without it the code can only go by SMS.
- **Case and spaces don't matter.** The backend trims and lower-cases the email, so `" Sara@Example.com "` is stored as `sara@example.com`.

Success:

```json
{ "status": "success", "code": "200", "message": "OTP sent successfully via Email.", "body": null }
```

The message ends with `via Email.` or `via SMS.`, naming the channel that actually delivered the
code. Use it to choose the screen text (see [section 4](#4-what-to-show-on-the-otp-screen)).

### 2.2 Verify

`POST /auth/user/verify-otp`

```json
{ "mobileNumber": "501234567", "otp": "482915" }
```

**Send the mobile number even when the code arrived by email.** The code is stored against the
mobile number.

Success:

```json
{ "status": "success", "code": "200", "message": "otp verified Your auto adda id is 42", "body": null }
```

Then send the user to sign in.

### 2.3 Resend

`POST /auth/user/resend-otp?mobileNumber=501234567`

- **Each resend invalidates the previous code.** It sends a new one by the same rules (email first).
- **Throttle the button.** Disable resend for **60 seconds** after each send, and show a countdown.

### 2.4 Unfinished signups

If someone signs up again with a mobile number that is registered but **not yet verified**, the
backend sends a fresh OTP instead of returning an error. It sends it to the email in **that**
request. Treat this exactly like a successful signup and go to the OTP screen.

---

## 3. Forgot password flow

1. `POST /auth/user/forgot-password?mobileNumber=501234567`. On success, the message is
   `"OTP sent successfully for password reset."`. This message does **not** name the channel; see
   [section 4](#4-what-to-show-on-the-otp-screen).
2. `POST /auth/user/verify-reset-password-otp` with `{ "mobileNumber": "501234567", "otp": "482915" }`.
   On success, `body` holds a **temporary access token valid for 5 minutes**.
3. `POST /auth/reset-password` with `{ "password": "<new password>" }` and the header
   `Authorization: Bearer <temporary token>`. Do this straight away; the token expires.

---

## 4. What to show on the OTP screen

Pick the text from the success `message`:

| `message` ends with | Show |
|---|---|
| `via Email.` | "We've sent a 6-digit code to **s•••@example.com**. Check your inbox and spam folder." |
| `via SMS.` | "We've sent a 6-digit code by SMS to **+971 50 ••• 4567**." |
| anything else (e.g. forgot password) | "We've sent a 6-digit code to your email or phone." |

**Code rules:**
- 6 digits.
- Valid for **5 minutes**.
- Works once.

**Always show:**
- the resend button, with its countdown;
- a hint to check the spam folder;
- a way to go back and correct the email or number.

---

## 5. Handling responses

**Don't rely on the HTTP status alone.** Two kinds of failure come back as **HTTP 200** with
`"status": "failed"` in the body:

- **Delivery failures:** the code could not be sent by any channel.
- **Wrong codes:** the code entered doesn't match.

Always check `status` (or `code`) in the JSON body.

| Situation | HTTP | Body `code` | `message` | What to do |
|---|---|---|---|---|
| Code sent | 200 | `200` | `OTP sent successfully via Email.` / `via SMS.` | Go to the OTP screen |
| Signup saved but code not sent | 200 | `503` | `Registration successful but OTP delivery failed. Please use resend OTP.` | Go to the OTP screen with an error banner; highlight resend |
| Resend / forgot password: code not sent | 200 | `503` | `OTP delivery failed via SMS and Email. Please try again or contact support.` | Show the error; let them retry later |
| Wrong code | 200 | `500` | `invalid otp` | "That code isn't right." Clear the input |
| Code expired | 400 | `400` | `OTP has expired` | "That code has expired." Offer resend |
| Mobile already registered and verified | 400 | `400` | `user already exists` | "This number already has an account." Link to sign in |
| Email used by another account | 400 | `400` | `Email already registered with another account` | Error on the email field |
| Forgot password, unknown number | 404 | `404` | `user not found with phone Number` | "No account with this number." |
| Captcha failed (web only) | 400 | `400` | `Captcha verification failed` | Reset the captcha widget |

Show your own wording, not the raw `message`. The messages are listed so you can recognise each case.

---

## 6. Sign in

- **Email sign-in is case-insensitive.** `Sara@Example.com` and `sara@example.com` both work.
- **Unverified accounts.** A user who signs in before verifying gets HTTP 400 with
  `Account not verified. Please verify the OTP sent to your phone number before signing in.`
  Ignore the "phone number" wording. Show "Please verify your account first", call
  `resend-otp`, and open the OTP screen.

---

## 7. Checklist

- [ ] OTP screen text follows [section 4](#4-what-to-show-on-the-otp-screen); nothing says "SMS" unless the message says `via SMS.`
- [ ] Email is required on the signup form
- [ ] Verify calls send `mobileNumber` (without `+971`), even when the code came by email
- [ ] Every OTP response is checked for `"status": "failed"` in the body, not only for HTTP errors
- [ ] Signup with code `503` still goes to the OTP screen, with resend highlighted
- [ ] Resend is disabled for 60 seconds after each send
- [ ] Mobile app calls `/auth/user/mobile/signup`; web calls `/auth/user/signup` with `captchaToken`
