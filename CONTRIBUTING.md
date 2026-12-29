# Contributing to FireGlass

Thank you for contributing to FireGlass! Follow these repository standards so changes stay secure, clean, and reviewable.

## Local Setup

Enable the version-controlled Git hooks immediately after cloning:

```bash
git config core.hooksPath .githooks
```

Optional local tools for full pre-commit parity with CI:

- [`gitleaks`](https://github.com/gitleaks/gitleaks) — secret scanning
- [`shellcheck`](https://www.shellcheck.net/) — shell script linting
- `xmllint` — XML well-formedness validation (pre-installed on macOS)

## Branching & Pull Requests

- Never commit or push directly to `main`.
- Branch from the latest `main` using a lowercase prefix and kebab-case slug:
  - `feat/<short-topic>` — new features
  - `fix/<short-topic>` — bug fixes
  - `refactor/<short-topic>` — structural changes without behavior changes
  - `perf/<short-topic>` — performance improvements
  - `test/<short-topic>` — test additions or updates
  - `docs/<short-topic>` — documentation only
  - `chore/<short-topic>` — tooling, CI, config, dependencies
- Keep Pull Requests focused on a single logical change and fill out the PR template.

## Commit Messages

Commits must follow [Conventional Commits](https://www.conventionalcommits.org/):

```text
<type>(<optional-scope>): <imperative summary>
```

- Allowed types: `feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `style`, `chore`, `ci`, `build`, `revert`
- Subject line must be 72 characters or fewer, with no trailing period.

## Quality & Security Checks

The following checks run automatically on every PR:

- **Secret scanning**: Gitleaks scans commits and diffs for exposed credentials.
- **Static analysis**: CodeQL analyzes Java and GitHub Actions workflows.
- **Shell & XML validation**: Syntax checks, ShellCheck, and XML well-formedness.
- **Build verification**: `aapt2` resource compile/link and `javac` compilation against API 28.
- **Hook enforcement**: Local hooks block credential files, oversized binaries, invalid commit messages, and direct pushes to protected branches.

To report a security vulnerability, see [SECURITY.md](SECURITY.md).
