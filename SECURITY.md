# Security Policy

## Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | :white_check_mark: |

## Reporting a Vulnerability

If you discover a security vulnerability in FireGlass, please report it responsibly **without** opening a public issue:

1. Use [GitHub Private Vulnerability Reporting](https://github.com/shtompa/FireGlass/security/advisories/new) (preferred).
2. Include a clear description of the issue, affected files/versions, reproduction steps, and potential impact.

### Response Expectations

- **Acknowledgement**: within 72 hours.
- **Triage & fix plan**: within 7 days for confirmed vulnerabilities.
- **Disclosure**: coordinated after a fix is released.

## Security Practices

- Never commit keystores (`*.keystore`, `*.jks`), certificates (`*.pem`, `*.key`), `.env` files, tokens, or private credentials.
- Enable the repository Git hooks (`git config core.hooksPath .githooks`) to catch secrets and syntax issues before committing.
- Release signing keys should be stored outside the repository and injected via environment variables or secure secret storage in production builds.
