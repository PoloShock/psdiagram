# Contributing to PS Diagram

Thanks for your interest! PS Diagram uses trunk-based development:

1. Fork the repository and create a branch from `master`.
2. Make your change. The build must pass: `./mvnw -B clean package` (`mvnw.cmd` on Windows). It needs only a JDK 11;
   the Maven Wrapper downloads the right Maven (3.9.16). On Linux/macOS it also needs `unzip`: without it, `mvnw`
   fetches the `.tar.gz` instead, which fails the pinned SHA-256 check ("Maven distribution might be compromised").
3. Open a pull request into `master`. CI builds and tests it automatically.

Please prefer one change per commit, and start the commit message with one of these verbs, as the first word of a
sentence: `ADDED`, `CHANGED`, `FIXED`, `ENHANCED`, `REMOVED` or `UPDATED` (for example `FIXED the zoom slider position
in a maximized window`). When a commit groups several related changes, write one line per change, each starting with
its own verb. The code and comments are in English; the UI texts are in Czech.
Releases are made by the maintainer and tagged `vX.Y.Z`.
