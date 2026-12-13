

<img width="2000" height="500" alt="SecurePass Vault Digital Fortress" src="https://github.com/user-attachments/assets/a8e81483-a583-4130-a062-1e5d410994d4" />

<p align="center">
  <a href="https://github.com/KevinRoshan8/SecurePass-Vault/releases/latest">
    <img src="https://img.shields.io/badge/Download_for_Windows-E91E63?style=for-the-badge&logo=windows&logoColor=white" alt="Download for Windows">
  </a>
</p>

## 🛡️ About

SecurePass Vault is a privacy-focused desktop password manager 
designed not only to securely store your passwords but also to 
help you develop better password habits.

Your credentials belong to you. With no cloud storage, no cloud 
synchronization and no centralized password database, SecurePass 
Vault puts you in control of your sensitive information.

**Stay secure, develop better password habits and take ownership 
of your digital privacy.**

## ✨ Key Features

- 🔐 Secure and encrypted credential storage.
- Password strength and entropy analysis.
- Detection of reused and similar passwords.
- Password exposure detection using Have I Been Pwned.
- Cryptographically secure password generation.
- 📊 Security dashboard with personalized recommendations.
- Encrypted backup and restoration.
- Automatic vault locking and clipboard clearing.
- Modern desktop interface with dark and light themes.

## Security

SecurePass Vault is built using established cryptographic standards.

| Mechanism | Purpose |
|---|---|
| AES-256-GCM | Authenticated credential encryption |
| PBKDF2-SHA256 | Master password verification and key derivation |
| 600,000 iterations | Increased resistance to password guessing for new accounts |
| Independent salts | Authentication and encryption key separation |
| SecureRandom | Secure salt, IV and password generation |
| Atomic file operations | Protection against incomplete writes |
| Session management | Restricted access after vault locking |

Passwords are encrypted locally before being stored on disk.

Optional breach checks use the HIBP k-anonymity protocol, which 
transmits only a five-character SHA-1 hash prefix rather than 
your password or complete hash.

## System Architecture

```mermaid
flowchart TD
    A[JavaFX User Interface] --> B[Service Layer]
    B --> C[Authentication and Session Management]
    B --> D[Vault Management]
    B --> E[Password Security Analysis]
    C --> F[Cryptographic Layer]
    D --> F
    F --> G[Local Encrypted Vault]
    E --> H[Strength and Similarity Analysis]
    E --> I[Optional HIBP API]
    H --> J[Security Dashboard]
    I --> J
```

The application follows a layered architecture, separating the 
user interface, business logic, authentication, cryptographic 
operations and local storage.

## Technologies Used

| Technology | Application |
|---|---|
| Java 21 | Core application development |
| JavaFX | Desktop user interface |
| CSS | Interface styling and themes |
| Java Cryptography Architecture | Encryption and authentication |
| HIBP API | Password exposure detection |
| JUnit | Automated regression testing |
| JPackage and WiX | Windows application packaging |

## Installation

1. Download the Windows installer using the button above.
2. Run the installer.
3. Launch SecurePass Vault.
4. Create an account with a strong master password.

## Privacy First

- No cloud storage.
- No cloud synchronization.
- No mandatory online account.
- No centralized credential database.

Your passwords remain under your control, reducing exposure 
to centralized database breaches.

## ⚠️ Security Disclaimer

**Your Data. Your Responsibility.**

SecurePass Vault stores your encrypted credentials locally at:

```text
%APPDATA%\SecurePassVault\vault.dat
```

While encryption protects your credentials against unauthorized 
reading, it does not prevent the vault file from being deleted, 
damaged or replaced.

To protect your data:

- Never delete or manually modify `vault.dat`.
- Create regular encrypted backups.
- Store backups in a separate, protected location.
- Use a strong and unique master password.
- Never share your master password.
- Avoid storing plaintext credential exports.
- Keep your operating system secure and updated.

SecurePass Vault has no cloud recovery service or master password 
reset mechanism capable of recovering encrypted credentials.

**Losing your vault and its backups, or forgetting the required 
password, may result in permanent loss of access to your credentials.**

The Windows installer is currently unsigned and may trigger 
a Windows security warning.

Although SecurePass Vault has undergone automated regression 
testing and application-level verification, it has not undergone 
an independent professional security audit.

No password manager can guarantee absolute security. Users are 
responsible for protecting their devices, master passwords and backups.

---

<p align="center">
  <b>Protect your passwords. Improve your habits. Own your data.</b>
</p>

<p align="center">
  Developed by <a href="https://github.com/KevinRoshan8">Kevin Roshan P</a>
</p>
