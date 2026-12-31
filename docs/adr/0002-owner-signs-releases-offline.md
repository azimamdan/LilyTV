# The owner signs each release on their own computer

GitHub Actions builds and tests each release without a signature. The owner then checks the GitHub attestation and signs the APK on their own computer. The signing key never goes to GitHub, to the devbox or to an agent. Android accepts an update only from the same key, so this key is the real lock on what a TV installs. The repository is public, and the agents use the GitHub login of the owner, so a key in GitHub would depend on the safety of that one account.

## Considered options

- **Key in a GitHub environment with approval by the owner.** Less work for each release. Not selected: with the GitHub login, an agent or a thief could approve a release.

## Consequences

- Each release needs the owner and their computer, also for an urgent correction.
- If the key and all its copies are lost, no installed LilyTV can update again. The rule is two offline copies in different places, and the password in a password manager.
- GitHub cannot test the signed file. The checks on the TV use the signed file before it is published.
