# Kit Return Log release checklist

## 1. Verify the developer and app

- [ ] Use the Play Console account of the actual publisher. Resolve identity, contact, and account verification tasks. If the Console prompts for device verification, the account owner completes it in the Play Console Android app with an eligible physical device.
- [ ] Confirm the app name, application ID, release countries, category, support mailbox, and any account-level declarations shown in Play Console.
- [ ] Confirm the application ID is available before the first upload and that Play registers it under Android developer verification. Use the same ID and signing setup for future releases.
- [ ] For a regular phone app, target at least Android 16 / API 36 under the current requirements. Check Play Console again at submission in case the requirement changes.

[Identity verification](https://support.google.com/googleplay/android-developer/answer/10841920) · [Device verification](https://support.google.com/googleplay/android-developer/answer/14316361) · [Package registration](https://support.google.com/googleplay/android-developer/answer/16984799) · [Target API](https://support.google.com/googleplay/android-developer/answer/11926878)

## 2. Publish the privacy page

- [ ] Render `site/privacy.html` with the publisher name shown in the store listing and its monitored support email. Verify the page has no unresolved template fields.
- [ ] Verify that the support retention language and any applicable website-hosting disclosures match the publisher's actual practice.
- [ ] Upload the rendered page to an existing HTTPS site on the Debian VPS, or publish the rendered file to a dedicated GitHub Pages site. For the VPS, use a real public domain and valid TLS certificate. For Pages, enable Pages on the website repo and select the branch or deployment workflow that publishes the rendered file. Check that both the account plan and the site's usage permit Pages hosting.
- [ ] Open the final privacy URL as a signed-out visitor. It must load as a public, globally accessible, non-editable HTML page. Enter the URL in **App content → Privacy policy** and configure the identical URL for the in-app privacy link. Check the link in the installed candidate.

[Play user data policy](https://support.google.com/googleplay/android-developer/answer/10144311) · [GitHub Pages setup](https://docs.github.com/en/pages/getting-started-with-github-pages/creating-a-github-pages-site)

## 3. Prepare the candidate and store listing

- [ ] Record the commit SHA, version name, version code, and candidate AAB. Keep the upload key and passwords out of Git. Use Play App Signing and sign the AAB with the upload key.
- [ ] Complete the [store listing draft](store-listing.md) using screenshots from the candidate. Verify the support email is publicly reachable and the copy matches the build.
- [ ] In **App content**, fill in the privacy policy, ads, app access, target audience, content rating, Data safety, and any other declarations Play Console marks required. Answer the rating and age questions based on the release and its actual intended audience.
- [ ] Audit the merged release manifest, runtime dependencies, app behavior, and the policy for consistency. In this build, handovers stay local by default, and CSV exports go to a destination chosen by the user via Android. The app has no Internet permission, ad or analytics SDK, or sign-in. Google generally excludes solely on-device processing from collection and expected user-initiated transfers from sharing. Confirm that these conditions and all other Data safety answers apply to the AAB you will upload. The form is required for closed, open, and production tracks even when there is no collection to disclose.
- [ ] Apply the Ads and App access declarations that match the final build. With the described build, there are no ads and the review team can reach every feature without credentials. Re-check both if you add anything that changes access or monetization.

[Play App Signing](https://developer.android.com/studio/publish/app-signing) · [App content declarations](https://support.google.com/googleplay/android-developer/answer/9859455) · [Data safety instructions](https://support.google.com/googleplay/android-developer/answer/10787469)

## 4. Test the same build you intend to publish

- [ ] Upload the signed AAB to internal testing. Install through Google Play on a physical Android device. Review any available pre-launch report and fix release-blocking issues.
- [ ] On a clean install, create a handover, add items, change each supported status, save, restart, edit, and delete. Verify names containing punctuation and non-English text still display correctly. Export a record and open the CSV from the selected destination. Cancel export and verify that the record is intact. Check basic use offline, in dark mode, and with large text.
- [ ] For a personal developer account created after November 13, 2023, complete app setup and run this app's closed test. At least 12 testers must be opted in at the time you apply and continuously for the preceding 14 days. Recruit more than 12 to allow for withdrawals. Give participants specific tasks, capture feedback and fixes, and then apply for production access from **Dashboard**. Check the dashboard for the current requirements for your account.
- [ ] Save your tester instructions, feedback, changes, and candidate version for the production access questionnaire.

Use the [testing notes](testing-notes.md) for the reviewer walkthrough, tester tasks, and an evidence log.

[Internal and closed testing](https://support.google.com/googleplay/android-developer/answer/9845334) · [Pre-launch report](https://support.google.com/googleplay/android-developer/answer/9842757) · [Production access requirements](https://support.google.com/googleplay/android-developer/answer/14151465)

## 5. Submit and verify production

- [ ] When Production is available, promote the tested artifact, confirm distribution regions and pricing, and submit the production release for review. Production access and app review are separate steps for accounts that need the access application. Build in review time and respond to issues through Play Console.
- [ ] After Play Console reports the production release is live, test the public listing and a clean install from an eligible account outside the test tracks. Open the privacy link and verify the support contact on the public listing.

[Roll out a release](https://support.google.com/googleplay/android-developer/answer/9859348) · [Review and publishing](https://support.google.com/googleplay/android-developer/answer/9859654)
