# Example

A PIN with its indicator, a password and a message. The correct PIN is 1234.

It uses the native libraries of this repository instead of the published ones. From the root of the
repository:

```sh
# iOS. The link needs a name other than AleaKeys: Swift packages are identified by the name of their
# folder, and the one of the plugin is already called aleakeys.
ln -s "$PWD" /tmp/aleakeys-native
export ALEAKEYS_PATH=/tmp/aleakeys-native

# Android
(cd android && ./gradlew publishAllPublicationsToStagingRepository)
export ORG_GRADLE_PROJECT_aleakeysRepository="$PWD/android/build/staging-deploy"

cd flutter/example && flutter run
```

End-to-end tests, which press the native keys. Build the app with `flutter build` first:

```sh
flutter build ios --simulator --debug
xcodebuild test -workspace ios/Runner.xcworkspace -scheme Runner -destination 'platform=iOS Simulator,name=<device>'

flutter build apk --debug
cd android && ANDROID_SERIAL=<device> ./gradlew :app:connectedDebugAndroidTest
```
