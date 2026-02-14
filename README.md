Zeronet Control - SMS Remote Device Management

Zeronet Control is an Android application that allows you to remotely manage and control your device using SMS commands. It's designed to be a personal security tool, helping you locate, lock, or wipe your phone if it's lost or stolen, all without needing an internet connection.

Core Features

•Remote Control via SMS: Send commands to your phone from any other phone.

•No Internet Required: All commands are processed via the cellular network.

•Secure Authentication: Commands are protected by a unique prefix and a user-defined secret code.

•Stealth Operation: Command SMS messages are intercepted and hidden from the default messaging app.

•Confirmation Responses: The device sends a confirmation SMS back to a pre-configured emergency number upon command execution.

•Device Admin Privileges: Utilizes Device Administrator permissions to perform sensitive tasks like locking the screen and wiping data.

All commands must be prefixed with your secret code. The format is SECRET_CODE#COMMAND.     

How to Use

1.From a different phone, send an SMS to the device running Zeronet Control.

2.Use the format SECRET_CODE#COMMAND. For example, if your code is 1234, send 1234#LOCK.

3.The device will execute the command and send a confirmation to your emergency number.

⚠️ Important Considerations

•SIM Swap Detection: On modern Android versions (Android 10+), apps can no longer access the SIM serial number for security reasons. Therefore, the SIM swap detection feature will not work on these devices, but all other features will remain functional.

•WIPE Command: The factory reset command is irreversible. Use it with extreme caution.

•Permissions: If you deny any permissions during setup, the corresponding features will fail to work. You can grant them later from your phone's settings menu.

Contributions are welcome! If you have ideas for new features or improvements, feel free to fork the repository and submit a pull request
