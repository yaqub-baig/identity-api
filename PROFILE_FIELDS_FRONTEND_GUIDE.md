# Profile Fields: Gender, Nationality, Languages — Frontend Guide

The user profile (identity-api) now stores **gender**, **nationality** and **languages spoken**.
These belong to the person, not to a single carpool trip. The frontend asks for them once on the
profile screen and uses them to prefill the carpool listing form.

Location is **not** a new profile field. Use the user's default saved address (`GET /addresses`)
to prefill the carpool origin.

Paths below are relative to the identity-api base (`/api/v1`, port 8010 locally, or through the gateway).
All endpoints need the usual auth token.

---

## 1. New fields

| Field | Type | Values | Notes |
|---|---|---|---|
| `gender` | string enum | `MALE`, `FEMALE` | Same values as `driverGender` on carpool listings |
| `nationality` | string | ISO 3166-1 alpha-2, e.g. `AE`, `IN`, `PK` | Two letters, **not** a country id, **not** `UAE` |
| `languagesSpoken` | string[] | e.g. `["ARABIC", "ENGLISH"]` | Same values as `languagesSpoken` on carpool listings. Full list: `GET /carpool-listings/languages` (vehicle-api) |

All three are optional. A user who has never set them gets `null` for `gender` and `nationality`,
and `[]` for `languagesSpoken`.

---

## 2. Reading the profile

These endpoints now return the three fields:

- `GET /auth/{id}`
- `GET /auth/byNumber/{phoneNumber}`
- the `body` of `PUT /auth/update/profile`

```json
{
  "id": 7,
  "name": "Sara Khan",
  "email": "sara@example.com",
  "mobileNumber": "+971501234567",
  "profileImage": null,
  "isVerified": true,
  "gender": "FEMALE",
  "nationality": "AE",
  "languagesSpoken": ["ARABIC", "ENGLISH"]
}
```

---

## 3. Updating the profile

`PUT /auth/update/profile` (same endpoint as before, three new optional fields)

```json
{
  "gender": "FEMALE",
  "nationality": "AE",
  "languagesSpoken": ["ARABIC", "ENGLISH"]
}
```

### Rules

| You send | Result |
|---|---|
| Field left out or `null` | Value is **unchanged** |
| `"languagesSpoken": []` | Languages are **cleared** |
| `"languagesSpoken": [...]` | Replaces the whole list (not a merge) |
| `"nationality": " ae "` | Saved as `AE` (trimmed, upper-cased) |
| `"nationality": "UAE"` or `"XX"` | **400**, nothing saved |
| Unknown `gender` / language value | **400** |

You can still send `firstName`, `lastName`, `profileImageId` in the same request as before.

Error response for a bad nationality:

```json
{
  "status": "failed",
  "code": "400",
  "message": "nationality must be an ISO 3166-1 alpha-2 country code, e.g. AE"
}
```

> Gender and nationality can't currently be cleared back to `null`, only changed.

---

## 4. Profile screen

- **Gender**: radio or select with `MALE` / `FEMALE` (show "Male" / "Female").
- **Nationality**: country picker. Send the ISO two-letter code. Use `Intl.DisplayNames` to show the name:
  ```js
  const countryName = new Intl.DisplayNames(['en'], { type: 'region' });
  countryName.of('AE'); // "United Arab Emirates"
  ```
- **Languages**: multi-select. Get the options from `GET /carpool-listings/languages` (vehicle-api) so
  both services use the same list. Show `HAITIAN_CREOLE` as "Haitian Creole", and so on.

---

## 5. Prefilling the carpool listing form

When the user opens **Create carpool listing**:

1. Fetch the profile: `GET /auth/{currentUserId}`.
2. Fetch saved addresses: `GET /addresses` (the default address comes first).
3. Prefill the form:

| Listing field (vehicle-api) | Take from | Editable in the form? |
|---|---|---|
| `driverGender` (OFFER only) | `profile.gender` | **No.** Show read-only with an "Edit in profile" link. It decides women-only matching. |
| `languagesSpoken` | `profile.languagesSpoken` | No. Read-only with an "Edit in profile" link. |
| `nationality` | `profile.nationality` (send the ISO code as is) | No. Read-only with an "Edit in profile" link. |
| Origin location | Default address: `area`, `city`, `emirate`, `latitude`, `longitude` | **Yes.** It's only a starting value; each trip can start somewhere else. |

If a profile field is empty, show a prompt such as "Add your gender in your profile" instead of a blank
field. Gender is especially worth asking for on OFFER listings, because seekers can filter by it.

### Nationality on carpool listings

Carpool listings (vehicle-api) use the **same ISO two-letter code** as the profile, so no conversion is needed:

- Create / update listing (`POST`/`PUT /carpool-listings`, and the implicit listing in carpool connections):
  send `"nationality": "AE"`. The old `nationalityCountryId` field is **removed**.
- Listing responses return `"nationality": "AE"` (a string), **not** a country object any more.
- Browse filter: `GET /carpool-listings/browse?type=OFFER&nationality=AE` (replaces `nationalityCountryId=`).
- An invalid code such as `UAE` returns **400**, same as on the profile.

### Example

```js
const [profile, addresses] = await Promise.all([
  api.get(`/auth/${userId}`),
  api.get('/addresses'),
]);
const home = addresses.find(a => a.isDefault) ?? addresses[0];

const form = {
  driverGender: listingType === 'OFFER' ? profile.gender : null,
  languagesSpoken: profile.languagesSpoken ?? [],
  nationality: profile.nationality ?? null,
  origin: home && {
    area: home.area, city: home.city, emirate: home.emirate,
    latitude: home.latitude, longitude: home.longitude,
  },
};
```

---

## 6. Keep in mind

- Changing the profile does **not** update listings that already exist. Only new listings pick up the new values.
- A vehicle that's lent or rented out can only be used in a carpool offer by its current borrower or renter.
  See vehicle-api `docs/VEHICLE_AVAILABILITY_FRONTEND_GUIDE.md`.
- The language list is kept in both identity-api and vehicle-api. If you see a language that one service
  accepts and the other rejects, report it to the backend team.
