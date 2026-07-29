# 📱 ZeroNet Control

An Android-based remote device management application that enables users to securely control and manage their smartphones using **SMS commands**, without requiring an internet connection.

Designed as a lightweight security solution, ZeroNet Control allows users to locate, secure, and manage a lost or inaccessible Android device through predefined SMS commands.

---

## 🚀 Overview

ZeroNet Control provides offline remote device management by leveraging Android's SMS capabilities. The application continuously listens for authenticated SMS commands and performs predefined actions such as retrieving device information, executing remote commands, and improving device recovery in situations where internet connectivity is unavailable.

---

## ✨ Features

- 📩 Remote device management through SMS commands
- 🔒 Secure command execution using predefined authentication
- 📍 Retrieve device information remotely
- ⚡ Operates without an internet connection
- 📱 Lightweight Android application
- 🔄 Automatic background service execution
- 🚀 Boot receiver for persistent functionality after device restart
- 📡 SMS receiver for real-time command processing

---

## 🛠 Tech Stack

- Java
- Android Studio
- Android SDK
- SMS Manager API
- Broadcast Receivers
- Background Services
- XML
- Gradle
- Git
- GitHub

---

## 📂 Project Structure

```
ZeroNet-Control
│
├── app
│   ├── src
│   │   ├── main
│   │   │   ├── java
│   │   │   │   └── com.zeronetcontrol
│   │   │   │       ├── MainActivity.java
│   │   │   │       ├── smsreceiver.java
│   │   │   │       ├── bootreceiver.java
│   │   │   │       └── CommandExecutionService.java
│   │   │   ├── res
│   │   │   └── AndroidManifest.xml
│
├── gradle
├── build.gradle
└── README.md
```

---

## ⚙️ Installation

1. Clone the repository

```bash
git clone https://github.com/aymanzaara-tech/ZeroNet-Control.git
```

2. Open the project in Android Studio.

3. Allow Gradle to sync.

4. Build and run the application on an Android device or emulator.

---

## 📱 How It Works

1. Install the application on the target Android device.
2. Configure the authorized mobile number.
3. Send predefined SMS commands from the authorized number.
4. The application receives the SMS through a Broadcast Receiver.
5. Commands are validated and executed by the background service.
6. The device performs the requested action and responds when applicable.

---

## 💡 Use Cases

- Lost phone recovery
- Offline remote device management
- Emergency device access
- Device security
- Educational demonstration of Android Broadcast Receivers and Background Services

---

## 👥 Team Project

This project was developed collaboratively as part of an academic team project.

### My Contribution

- Participated in application development and project implementation.
- Contributed to development, testing, debugging, and documentation.
- Collaborated using Git and GitHub for version control.

---

## 🔮 Future Enhancements

- Device location using GPS
- Secure encryption for SMS commands
- Biometric authentication
- Remote file management
- Device locking and unlocking
- Remote camera capture
- Improved command customization

---

## 📄 License

This project is intended for educational purposes.

---

## 👤 Author

**Ayman Zaara A**

GitHub: https://github.com/aymanzaara-tech

LinkedIn: https://linkedin.com/in/ayman-zaara-a-a8980230