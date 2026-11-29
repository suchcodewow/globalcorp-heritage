# Harness setup

The repo stays host-neutral. Nothing depends on GitHub Actions, so the same repo works whether
Harness reads it from GitHub through a connector or it is imported or mirrored into Harness Code.

## What's here

| File | Purpose |
|---|---|
| `.harness/pipelines/heritage-ci.yaml` | CI: Test Intelligence then build and push the image |
| `.ticonfig.yaml` | Paths Test Intelligence ignores (docs, chart, pipeline YAML) |
| `Dockerfile` | Self-contained multi-stage build |
| `chart/heritage` | Helm chart for a Harness CD Kubernetes/Helm service |

## One-time setup

1. **Harness location:** org `globalcorp`, project `default` (account HarnessEvents). The pipeline
   uses the org-level connectors `org.github_suchcodewow` (Git), `org.ghcr_suchcodewow` (image push)
   and `org.dockerhub` (anonymous pulls), which share the org secret `github_pat` (needs `repo` and
   `write:packages`).
2. **Another project?** Change the org, project and connector references at the top of the YAML.
3. **Import the pipeline:** *Pipelines → Import from Git* → `.harness/pipelines/heritage-ci.yaml`.
4. **Triggers:** add GitHub webhook triggers for *Push* to `main` and for *Pull Request*
   (opened, synchronized, and closed/merged). Test Intelligence needs both PR opened and PR merged
   events to build its call graph for the base branch.

## Test Intelligence expectations

- The first run on a branch runs every test and builds the baseline. Later runs select only the
  affected tests.
- Test classes are split by area (`finance`, `insurance`, `retail`, `theme`, `auth`, `web`), so a
  change to one area visibly selects a subset.
- The pipeline uses `MAVEN_OPTS` and never overrides `JAVA_TOOL_OPTIONS`, which the TI agent needs.
- JaCoCo is opt-in (`-Pcoverage`), so it never competes with the TI agent.

## CD (next step)

Create a Kubernetes service that uses the Helm chart from this repo (`chart/heritage`), with
the artifact source pointing at `ghcr.io/suchcodewow/globalcorp-heritage`. Override:

```yaml
image:
  repository: <+artifacts.primary.image>   # or repository + tag separately
  tag: <+artifacts.primary.tag>
```

Resource requests are small by default (50m CPU / 256Mi), so the whole Globalcorp estate
fits in one small namespace.
