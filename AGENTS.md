# AGENTS.md

Guidelines for working on this unofficial Android client for [Fibery](https://fibery.io).
This file holds rules, not a description of the current code. Read the code for that.

## Verify your changes

Requires JDK 21 and the Android SDK.

```bash
./gradlew detektAll lintDebug testDebug

# instrumented tests: needs KVM and a Fibery API token
./gradlew :app:pixel2api30DebugAndroidTest \
  -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect \
  -Pandroid.testInstrumentationRunnerArguments.FIBERY_API_TOKEN="$FIBERY_API_TOKEN"
```

- `detektAll` auto-corrects files. Review the diff after running it.
- Lint warnings fail the build. Fix them instead of suppressing them.
- If you can't build or run tests, say so. Don't report unverified changes as working.

## Safety

- Never print, commit or upload API tokens or signing keys.
- Instrumented tests run against a real Fibery workspace.
- Don't run the release workflow unless asked.

## Architecture

- `app` wires dependency injection and navigation. `core` holds shared code, `feature` holds
  screens and their logic, `test` holds test helpers, `build-logic` holds build conventions.
- Split features into `domain` and `presentation`. An interactor does one operation.
- Screens don't navigate. They report events through callbacks, and the app module owns the back stack.
- A screen's arguments come from its navigation key.
- Reuse the shared loading, paging and UI helpers in `core`.
- Show errors to the user. Don't swallow them or let them crash the app.
- After changing data, notify the repository so that open screens reload.
- A new field type covers the whole path: model, query, mapping, UI, editing if supported, tests.
- Keep versions in `gradle/libs.versions.toml` and use the convention plugins for new modules.
- Add the header from `quality/license.template` to new source files.

## Fibery API

Check the official docs instead of guessing request shapes:

- [Documentation index](https://developers.fibery.com/llms.txt)
- [Overview](https://developers.fibery.com/guides/http-api/overview.md)
- [Authentication](https://developers.fibery.com/guides/getting-started/authentication.md)
- [Query entities](https://developers.fibery.com/guides/http-api/query-entities.md)
- [Create, update, delete](https://developers.fibery.com/guides/http-api/create-update-entities.md)

Rules:

- In API terms a Space is an "app" and a Database is a "type".
- The app must work with any workspace. Derive types and fields from the schema.
- Make requests through the API module, which handles the account host and authorization.
- Pass query values through `params` and reference them as `$name`.
- Load collection items with a sub-query that has a numeric `q/limit` and no `q/from`.
- When a request fails, read the whole error: Fibery's message can be inside a decoding error.

## Tests

- Cover logic you change with unit tests.
- Cover user-visible behavior with instrumented tests. Reuse the base test class and page objects.
- Mutate only dedicated test entities, such as "Full parent".
- Don't assume test data. Read the current value, change it to a different one, then restore it,
  even if the test fails.
- Don't weaken a test to make it pass.

## Updating this file

Change it only when a rule changes. Don't add inventories, counts, known bugs or progress notes.
