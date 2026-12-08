\# SmartSilence



\### Smart Classroom Silent Mode Scheduler



SmartSilence is an Android application designed to automatically manage a user's phone sound profile based on class schedules and geographical locations.



The application helps students avoid disturbing lectures by automatically switching their phones to silent mode during scheduled classes and restoring the normal sound profile when the scheduled period ends or when they leave the designated classroom area.



\## Key Features



\- \*\*Automatic Silent Mode\*\* – Automatically switches the phone to silent mode based on configured class schedules.

\- \*\*Class Schedule Management\*\* – Create and manage class schedules based on time and subject.

\- \*\*Location-Based Automation\*\* – Set a specific geographical area for each class to trigger silent mode.

\- \*\*Automatic Sound Restoration\*\* – Restores the phone's sound profile when the scheduled class ends or the user leaves the designated location.

\- \*\*Flexible Scheduling\*\* – Configure different schedules for different subjects and classroom locations.



\## Project Objective



The main objective of SmartSilence is to help students maintain a distraction-free learning environment by automating phone sound settings.



Instead of manually switching between silent and normal modes before and after every class, students can rely on their configured schedules and classroom locations.



\## Technologies Used



\*\*Programming Language\*\*

\- Java



\*\*Development Tools\*\*

\- Android Studio

\- Android SDK

\- Gradle (Kotlin DSL)



\*\*Database\*\*

\- SQLite



\*\*Libraries and APIs\*\*

\- AndroidX WorkManager

\- Google Play Services Location API

\- OSMDroid

\- AndroidX Navigation

\- AndroidX AppCompat

\- Material Components

\- Android NotificationManager

\- Android AlarmManager



\## How It Works



1\. Create a class schedule.

2\. Enter the subject and class time.

3\. Set the geographical location of the classroom.

4\. Enable the schedule.

5\. SmartSilence manages the phone's sound profile according to the configured schedule and location.



\## Use Cases



\- University students attending lectures.

\- Students attending classes in different buildings.

\- Users who want automatic silent mode based on time and location.

\- Anyone who wants to reduce phone distractions during scheduled activities.



\## Installation



Clone this repository:



```bash

git clone https://github.com/Amarteras/SmartSilence.git

```



1\. Open Android Studio.

2\. Select \*\*Open\*\* and choose the cloned project folder.

3\. Allow Gradle to sync.

4\. Connect an Android device or start an emulator.

5\. Build and run the application.



\## Permissions



Depending on the implemented features and Android version, the application may require the following permissions or user-granted access:



\- Location access.

\- Background location access for location-based automation, if required by the implementation.

\- Do Not Disturb access or notification policy access for silent mode management.

\- Exact alarm access for scheduled tasks.

\- Notification permission for displaying notifications.



\## Project Status



This project is developed as an Android application project. Features and compatibility may vary depending on the implementation and Android device version.



\## Developer



\*\*Amarteras\*\*



GitHub: \[@Amarteras](https://github.com/Amarteras)



\---



\*SmartSilence – Stay focused. Let your phone stay silent.\*

