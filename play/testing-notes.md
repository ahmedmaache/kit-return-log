# Kit Return Log testing notes

## Message for testers

> Please open `[Google Play test link]` with the Google account invited to the test and install Kit Return Log from Play. If you joined the closed test, stay enrolled for the full test period. Run the short check below, then share feedback privately through the Play testing listing or `[support email]`. In your report, include your phone model, Android version, app version, steps, and what you saw. Use fictional details in records and screenshots.

Replace the bracketed text before sending. Share this message with people who have agreed to test. [Google Play testing guidance](https://support.google.com/googleplay/android-developer/answer/14151465)

## Ten-minute test

1. Open **New handover**. Enter `Studio kit — Demo 104` and the note `Case, straps, and accessories checked.` Tap **Add item** for each of `Tripod`, `LED panel`, and `Câble XLR`. Tap **Save handover** and check that all three start as **Pending**.
2. Tap each item's status. Change **Tripod** to **Returned**, **LED panel** to **Damaged**, and **Câble XLR** to **Missing**. Close and reopen the app. Search `XLR` from the handover list and reopen the matching record. Confirm that all three statuses persisted.
3. In the handover, tap **Export CSV** and cancel the Android file picker once. Export again to a local folder. Open the file and check that it has three equipment rows, matching statuses, readable punctuation and accents, and a UTC creation timestamp.
4. Turn on airplane mode and edit the note. Save and reopen the handover to check that the change persisted. Turn airplane mode off. From the handover list, open **Privacy** and use **Open privacy policy** to verify the published page on the configured release build.
5. Delete your fictional handover from its detail page and confirm that it disappears from the log. Check that your exported CSV is still in the folder you selected.

## Reviewer walkthrough

In **App content → App access**, indicate that all functionality is available immediately if the submitted app matches this build. Use this walkthrough if Play Console provides a place for optional reviewer instructions. [Prepare your app for review](https://support.google.com/googleplay/android-developer/answer/9859455)

> Open Kit Return Log. Tap New handover, enter a title, tap Add item, and save. Open the saved record and tap the status beside an equipment item to record its return condition. Tap Export CSV to choose a destination in the Android file picker. Privacy is available from the main list. All features are available without an account.

## Evidence for the production access application

Complete this record after actual closed testing. Use Play Console for enrollment dates and tester counts, and keep feedback and issue notes by app version. [Production access application guidance](https://support.google.com/googleplay/android-developer/answer/14151465)

| Play asks about | Record from your test |
| --- | --- |
| Recruitment and engagement | How you recruited testers, the track and dates, which devices and workflows they exercised, and how their use matched the intended audience. |
| Feedback | Where feedback arrived, the main issues or observations, and reproducible examples. |
| App and audience | Describe the equipment handover workflow and its intended users. Base the first-year install estimate on your actual rollout plan. |
| Changes and readiness | Record the feedback-linked changes, retest results, unresolved issues, and the version code you intend to promote. |
