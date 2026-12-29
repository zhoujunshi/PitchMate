# PitchMate (音循) Privacy Policy

English translation of the [in-app policy](../app/src/main/assets/PRIVACY.md) dated December 29, 2026. This policy covers the Android version distributed by the PitchMate project, not third-party builds or music players.

## Your microphone and practice notifications

When you start practice and grant permission, PitchMate uses the microphone to analyze singing, instruments and any surrounding sound it picks up. It estimates pitch, deviation and steadiness to provide practice tips. A foreground service can keep the microphone active while you switch apps. Capture stops when practice ends. Without microphone access, you can still review history and listen to a fixed reference note.

Optional practice notifications show elapsed time, mode, pitch, deviation and a stop button. They may appear on your lock screen. Disabling notifications does not prevent pitch analysis. You can stop from the notification when visible or return to PitchMate and tap 结束练习.

## Playback audio, song details and local files

In playback mode, Android asks for sharing permission for each session. PitchMate analyzes permitted playback audio to estimate a reference pitch. This may include sounds from other media apps playing at the same time. PitchMate does not capture screen images. If you decline, you can still use fixed-note and free practice.

Notification access is a separate, optional, broad system permission. When enabled, PitchMate queries active media sessions while a song mode is visible or a song practice session is running. Player package name, song title, artist, duration, playback state, speed and position are used to display the track, synchronize the reference and label summaries. PitchMate does not read notification bodies. Without this access, song details and local file comparison are unavailable, but permitted playback audio can still serve as a reference.

Local comparison decodes only the audio file you choose through the system picker. PitchMate does not scan your library, change the file or retain long-term access to it.

## Storage, sharing and deletion

PitchMate processes audio in memory. It does not save audio recordings or copies of your selected files. It does not request internet access, use accounts, advertising or analytics, or send audio, song details or practice data to the developer or third parties.

Private app storage holds settings, permission prompt state and up to 30 recent summaries. Summaries include time, mode, duration, pitch statistics, tips and the song title when available. The oldest summary is removed when the limit is exceeded. In 练习记录 (history), choose 清空记录 to delete summaries. Clearing app storage or uninstalling removes all local app data without deleting original audio files.

You can manage microphone and notification permissions in Android app settings, revoke notification access in system settings, and stop playback capture through Android's sharing controls.

## Contact and updates

Project maintainer: zhoujunshi. For general project feedback, use [GitHub Issues](https://github.com/zhoujunshi/PitchMate/issues). Issues are public. Do not post recordings, identity documents, personal contact details or screenshots containing personal information. PitchMate never posts data there automatically.

Changes to data handling will be reflected in updates to this policy. Please refer to the policy included in your installed version.
