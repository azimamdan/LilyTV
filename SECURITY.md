# Security

Please report vulnerabilities privately through **Security > Report a vulnerability** on this repository. Do not open a public issue.

## Rules for contributors and agents

This repository is public. Never commit:

- API keys, tokens, passwords or `.env` files
- Android signing keys or their passwords
- ADB keys or pairing codes
- Device serials, home IP addresses, account details, or raw logs and dumps from a TV
- Private streaming addon URLs, which can contain access tokens

Keep local device data in `private/`, which Git ignores. If a secret is ever pushed, revoke it first. Deleting it from Git is not enough.
