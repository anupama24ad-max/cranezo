# Cranezo – 1-Week Test Plan (1 hour/day)

**Roles in the app:** Customer (books cranes), Owner (lists cranes, manages operators, earnings), Operator (executes jobs).
**Devices:** 1 low-end Android (8–9), 1 mid (11–12), 1 latest (14+). Test on a real device for push, GPS, camera, payments.
**Languages:** English + at least one regional language each day (rotate, see Day 7).
**Defect logging:** ID, role, build, steps, expected/actual, screenshot, severity (S1 crash/data loss/money, S2 broken flow, S3 UI, S4 cosmetic).
**Exit criteria:** 0 open S1, 0 open S2 on core flows (Day 1–4), all P1 cases executed.

Each day = 5 min setup · 45 min execution · 10 min logging/triage. Do not carry over: if a block overruns, log it as "not covered" and move to Day 6 buffer.

---

## Day 1 – Onboarding & Account (Splash → Login → Role → Profile)
Modules: `splash`, `chooselanguage`, `chooserole`, `login`, `profile`, `profiletheme`, `TokenAuthenticator`
| # | Target | Priority |
|---|---|---|
| 1 | Fresh install: splash, language pick, role pick, persists after restart | P1 |
| 2 | Phone/OTP login & register: valid, wrong OTP, expired OTP, resend, empty/short number | P1 |
| 3 | Profile setup per role (name, photo upload, validation) | P1 |
| 4 | Token expiry/refresh → silent re-auth, forced logout on invalid refresh | P1 |
| 5 | Logout/login switch between roles; reinstall; app killed mid-login | P2 |
| 6 | Theme selection persists; language change applies everywhere | P2 |
**Target:** 100% of P1 pass; smoke build is stable for the remaining days.

## Day 2 – Customer: Browse & Book (core revenue flow, part 1)
Modules: `customerhome`, `booking` (BookingSteps, LocationPicker, CapacityInfo, request/*)
| # | Target | Priority |
|---|---|---|
| 1 | Home: banners, one-tap crane booking, empty states, pull-to-refresh | P1 |
| 2 | Booking steps end-to-end: location (GPS on/off, permission denied, manual search), crane type/capacity, date/time, hours | P1 |
| 3 | Hourly discounts & price calculation (boundaries: 1h, discount threshold, max hours) | P1 |
| 4 | Custom "request" flow (map picker, multiple cranes) | P2 |
| 5 | Validation: past dates, missing fields, back navigation retains state, rotation | P2 |
| 6 | No-internet and slow network during booking (NoInternetState, retry, no duplicate bookings) | P1 |

## Day 3 – Customer: Job Lifecycle, Payment & Receipt (part 2)
Modules: `BookingMyJobsScreens`, `BookingStatus`, `ReceiptScreen`, `PaymentMethodSheet`, `ratings`, `finance` (user screens)
| # | Target | Priority |
|---|---|---|
| 1 | My Jobs: statuses (pending, accepted, in progress, completed, cancelled) update correctly | P1 |
| 2 | Cancel booking & refund/penalty rules | P1 |
| 3 | Payment methods sheet, success/failure/cancel/timeout, no double charge | P1 |
| 4 | PDF invoice/receipt: amounts, GST, customer/owner details, share/download | P1 |
| 5 | Rating & review after completion; My Ratings | P2 |
| 6 | Reschedule/crane change requests as customer | P2 |

## Day 4 – Owner: Cranes, Operators & Jobs
Modules: `cranes/*`, `owneroperators/*`, `ownerjobs/*`, `mainhome/tabs/OwnerHomeScreen`, `OwnerRequestSheet`
| # | Target | Priority |
|---|---|---|
| 1 | Add crane: form validation, documents upload (camera/gallery/PDF), submitted-for-approval screen | P1 |
| 2 | My Cranes: edit, details, hourly discounts, availability, delete | P1 |
| 3 | Crane change requests (CraneChangeRequest) and approval states | P1 |
| 4 | Incoming job requests: accept/reject, alerts, timeouts | P1 |
| 5 | Operator team: invite, accept invite, remove, assign operator to job (AssignOperator, OperatorPicker) | P1 |
| 6 | Owner Jobs tab & job detail screens; filters | P2 |

## Day 5 – Operator Flow, Push Notifications & Safety
Modules: `operator/*`, `push/*`, `SafetyRules`, `VehicleChecklist`
| # | Target | Priority |
|---|---|---|
| 1 | Operator home, assigned jobs, start/arrive/complete, status sync with customer & owner | P1 |
| 2 | Vehicle checklist and safety rules gate (cannot start without completion) | P1 |
| 3 | FCM push: foreground, background, killed app, tap routing (PushRouterActivity), per role | P1 |
| 4 | Buzzer/in-app alerts, unread badge counts, notification permission (Android 13+) denied | P1 |
| 5 | Operator GPS/location updates, battery-saver/doze behavior | P2 |
| 6 | End-to-end 3-device run: Customer books → Owner accepts & assigns → Operator completes → Customer pays/rates | P1 |

## Day 6 – Finance, Earnings, Subscription & Profile Modules
Modules: `finance/*`, `OwnerEarningsTab`, `OwnerReportScreen`, `subscription/*`, `SubscriptionLockedScreen`, `myprofile/*`
| # | Target | Priority |
|---|---|---|
| 1 | Owner earnings/reports: totals vs. job data, date filters, commission math, export | P1 |
| 2 | Subscription: purchase, expiry, locked screen, renewal, restore | P1 |
| 3 | Personal info edit, preferences, legal pages, ratings, delete account | P2 |
| 4 | Carry-over buffer from Days 1–5 (re-test fixed S1/S2 defects) | P1 |

## Day 7 – Non-Functional, Localization & Regression
| # | Target | Priority |
|---|---|---|
| 1 | Localization: all supported languages (incl. 3 new ones) – truncation, missing strings, number/currency (Indian format), RTL not broken | P1 |
| 2 | Compatibility: low-end device, small screen, large font/display size, dark mode, tablet/rotation | P2 |
| 3 | Performance: cold start time, list scrolling, image loading (ShimmerImage), memory on long session | P2 |
| 4 | Network & resilience: airplane mode, 2G throttle, API 4xx/5xx, app killed/restored mid-flow | P1 |
| 5 | Security basics: no sensitive data in logs, token cleared on logout, release (signed) build opens & works with R8/minify | P1 |
| 6 | Crashlytics review: any crash from the week; install/upgrade over previous release | P1 |
| 7 | Full regression of every P1 case with the final build; sign-off report | P1 |

---

## Coverage matrix
| Module | D1 | D2 | D3 | D4 | D5 | D6 | D7 |
|---|---|---|---|---|---|---|---|
| Auth/Onboarding | ● | | | | | | ○ |
| Customer booking | | ● | ● | | ○ | | ○ |
| Payments/Receipts | | | ● | | | ● | ○ |
| Owner cranes/ops | | | | ● | ○ | | ○ |
| Operator | | | | ○ | ● | | ○ |
| Push/Alerts | | | | ○ | ● | | ○ |
| Finance/Subscription | | | ○ | | | ● | ○ |
| Localization/NFR | ○ | | | | | | ● |

● primary focus  ○ touched/regressed

## Suggested ownership (adjust to team)
Assign one tester per role flow (Customer / Owner / Operator) so Day 5's end-to-end run has three people on three devices. Daily 5-minute sync: new S1/S2 defects, blockers, tomorrow's build.

## Automation (optional, in parallel)
`app/src/test` and `app/src/androidTest` exist; add unit tests for price/discount calculation and ViewModels (Booking, Finance) to guard Days 2, 3, 6 regressions.
