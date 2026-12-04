# Harness setup

The repo stays host-neutral. Nothing depends on GitHub Actions, so the same repo works whether
Harness reads it from GitHub through a connector or it is imported or mirrored into Harness Code.

## Build and deploy pipeline

`.harness/pipelines/heritage.yaml` is a v1 (Harness 3.0) pipeline, `globalcorp-heritage`, with two stages:

| Stage | Runs on | What it does |
|---|---|---|
| Build | Harness Cloud | Secret scan (Gitleaks) and code scan (Semgrep); Test Intelligence (JUnit 5 with Maven); builds and pushes the image to registry `<project>-globalcorp`; scans it (Trivy, criticals with a fix fail the build); adds SLSA provenance, a keyless Cosign signature and an attested SBOM; packages `chart/heritage` with that image written into `values.yaml` (`image.ref`) and pushes it to `<project>-globalcorp-charts` as version `1.0.<run number>` |
| Deploy | a pod in the delegate's namespace | Verifies the image signature and waits for a manual approval, then a rolling deploy of the org service `heritage` to environment `Dev`, infrastructure `Globalcorp cluster`, namespace `<project>-heritage`, and a smoke test from inside the cluster. Rolls back on failure |

`<project>` is the project identifier in lower case with `_` turned into `-`, so the attendee project
`jauntybadger` builds into `jauntybadger-globalcorp` and deploys into `jauntybadger-heritage`. The pipeline
has no hard-coded org or project, so the same file works in every workshop project.

The Build stage also writes the three backend URLs into the chart, in `http` mode:
`http://globalcorp-<service>.<project>-<service>.svc.cluster.local:8080`. Deploy the backends first,
or the UI shows their pages as unavailable.

It relies on org-level pieces (cluster connector, chart connector, environment, infrastructure, service)
and on the project's two registries, which `globalcorp-platform/scripts/harness-bootstrap.sh` creates.
`globalcorp-platform/docs/harness.md` lists them all.

Other Harness files: `.ticonfig.yaml` (paths Test Intelligence ignores) and the `Dockerfile`.

Add Push and Pull Request webhook triggers. Test Intelligence needs the PR opened and PR merged events.

## Test Intelligence expectations

- The first run on a branch runs every test and builds the baseline. Later runs select only the
  affected tests.
- Test classes are split by area (`finance`, `insurance`, `retail`, `theme`, `auth`, `web`), so a
  change to one area visibly selects a subset.
- The pipeline uses `MAVEN_OPTS` and never overrides `JAVA_TOOL_OPTIONS`, which the TI agent needs.
- JaCoCo is opt-in (`-Pcoverage`), so it never competes with the TI agent.

## Deploy

The chart the Deploy stage installs already names the exact image, so the stage takes no values from
the pipeline. Plain `helm install` still works: `image.ref` is empty by default and the chart falls back
to `image.repository:image.tag`.

Resource requests are small by default (50m CPU / 256Mi), so the whole Globalcorp estate
fits in small namespaces.
